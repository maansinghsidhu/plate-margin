package com.northfield.platemargin.domain.engine

import com.northfield.platemargin.domain.model.ComponentTargetType
import com.northfield.platemargin.domain.model.CostTreeNode
import com.northfield.platemargin.domain.model.CostTreeNodeType
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.MenuMatrixAnalysis
import com.northfield.platemargin.domain.model.QuadrantClass
import com.northfield.platemargin.domain.model.RecipeComponent
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import kotlin.math.max
import kotlin.math.roundToLong

object CostingEngine {
    private const val MIN_YIELD_PERCENT = 1.0
    private const val MAX_YIELD_PERCENT = 100.0
    private const val KASAVANA_SMITH_POPULARITY_FACTOR = 0.70

    fun analyzeMenu(
        dishes: List<MenuDish>,
        subRecipes: List<SubRecipe>,
        ingredients: List<VendorIngredient>,
    ): MenuMatrixAnalysis {
        if (dishes.isEmpty()) {
            return MenuMatrixAnalysis(
                summaries = emptyList(),
                popularityThresholdPercent = 0.0,
                contributionThresholdCents = 0L,
                averageFoodCostPercent = 0.0,
                totalWeeklyRevenueCents = 0L,
                totalWeeklyProfitCents = 0L,
            )
        }

        val ingredientMap = ingredients.associateBy { it.id }
        val subRecipeMap = subRecipes.associateBy { it.id }
        val totalSold = dishes.sumOf { max(0, it.weeklyUnitsSold) }
        val popularityThresholdPct = if (dishes.size <= 1) {
            50.0
        } else {
            KASAVANA_SMITH_POPULARITY_FACTOR * (100.0 / dishes.size)
        }

        val rawBuilds = dishes.map { dish ->
            CostTreeEvaluator.buildRawDishCost(dish, subRecipeMap, ingredientMap)
        }

        val weightedMarginSum = rawBuilds.sumOf { raw ->
            raw.contributionMarginCents.toDouble() * max(0, raw.dish.weeklyUnitsSold).toDouble()
        }
        val contributionThresholdCents = if (totalSold > 0) {
            (weightedMarginSum / totalSold.toDouble()).roundToLong()
        } else {
            rawBuilds.map { it.contributionMarginCents }.average().roundToLong()
        }

        val summaries = rawBuilds.map { raw ->
            val popSharePct = if (totalSold > 0) {
                (max(0, raw.dish.weeklyUnitsSold).toDouble() / totalSold.toDouble()) * 100.0
            } else {
                100.0 / dishes.size
            }
            DishCostSummary(
                dish = raw.dish,
                ingredientCostCents = raw.ingredientCostCents,
                qFactorCostCents = raw.qFactorCostCents,
                laborCostCents = raw.laborCostCents,
                overheadCostCents = raw.overheadCostCents,
                totalPlateCostCents = raw.totalPlateCostCents,
                contributionMarginCents = raw.contributionMarginCents,
                actualFoodCostPercent = raw.actualFoodCostPercent,
                suggestedMenuPriceCents = raw.suggestedMenuPriceCents,
                weeklyRevenueCents = raw.dish.menuPriceCents * max(0, raw.dish.weeklyUnitsSold),
                weeklyProfitCents = raw.contributionMarginCents * max(0, raw.dish.weeklyUnitsSold),
                popularitySharePercent = popSharePct,
                quadrant = classifyQuadrant(
                    popularitySharePercent = popSharePct,
                    popularityThresholdPercent = popularityThresholdPct,
                    contributionMarginCents = raw.contributionMarginCents,
                    contributionThresholdCents = contributionThresholdCents,
                ),
                hasCycleWarning = raw.hasCycleWarning,
                rootTree = raw.rootTree,
            )
        }

        return MenuMatrixAnalysis(
            summaries = summaries,
            popularityThresholdPercent = popularityThresholdPct,
            contributionThresholdCents = contributionThresholdCents,
            averageFoodCostPercent = summaries.map { it.actualFoodCostPercent }.average(),
            totalWeeklyRevenueCents = summaries.sumOf { it.weeklyRevenueCents },
            totalWeeklyProfitCents = summaries.sumOf { it.weeklyProfitCents },
        )
    }

    fun analyzeSingleDish(
        dish: MenuDish,
        subRecipes: List<SubRecipe>,
        ingredients: List<VendorIngredient>,
    ): DishCostSummary = analyzeMenu(listOf(dish), subRecipes, ingredients).summaries.first()

    fun computeSuggestedPriceCents(
        totalPlateCostCents: Long,
        targetFoodCostPercent: Double,
    ): Long {
        val clampedTarget = targetFoodCostPercent.coerceIn(5.0, 95.0)
        return ((totalPlateCostCents.toDouble() / clampedTarget) * 100.0).roundToLong()
    }

    fun computeEdiblePortionCostPerBaseUnitCents(ingredient: VendorIngredient): Double {
        val safePackSize = max(0.0001, ingredient.packSize)
        val packBaseUnits = safePackSize * ingredient.purchaseUnit.factorToBase
        val apCostPerBaseUnit = ingredient.packPriceCents.toDouble() / packBaseUnits
        val safeYieldFraction = ingredient.yieldPercent.coerceIn(MIN_YIELD_PERCENT, MAX_YIELD_PERCENT) / 100.0
        return apCostPerBaseUnit / safeYieldFraction
    }

    fun computeSubRecipeBatchCostCents(
        subRecipe: SubRecipe,
        subRecipeMap: Map<String, SubRecipe>,
        ingredientMap: Map<String, VendorIngredient>,
        visitedSubRecipeIds: Set<String> = emptySet(),
    ): SubRecipeEvaluation = CostTreeEvaluator.computeSubRecipeBatch(
        subRecipe = subRecipe,
        subRecipeMap = subRecipeMap,
        ingredientMap = ingredientMap,
        visitedSubRecipeIds = visitedSubRecipeIds,
    )

    private fun classifyQuadrant(
        popularitySharePercent: Double,
        popularityThresholdPercent: Double,
        contributionMarginCents: Long,
        contributionThresholdCents: Long,
    ): QuadrantClass {
        val highPopularity = popularitySharePercent >= popularityThresholdPercent
        val highMargin = contributionMarginCents >= contributionThresholdCents
        return when {
            highPopularity && highMargin -> QuadrantClass.STAR
            highPopularity && !highMargin -> QuadrantClass.PLOWHORSE
            !highPopularity && highMargin -> QuadrantClass.PUZZLE
            else -> QuadrantClass.DOG
        }
    }

    data class SubRecipeEvaluation(
        val batchCostCents: Long,
        val grossCostCents: Long,
        val children: List<CostTreeNode>,
        val cycleDetected: Boolean,
    )
}

internal data class RawDishBuild(
    val dish: MenuDish,
    val ingredientCostCents: Long,
    val qFactorCostCents: Long,
    val laborCostCents: Long,
    val overheadCostCents: Long,
    val totalPlateCostCents: Long,
    val contributionMarginCents: Long,
    val actualFoodCostPercent: Double,
    val suggestedMenuPriceCents: Long,
    val hasCycleWarning: Boolean,
    val rootTree: CostTreeNode,
)

private object CostTreeEvaluator {
    private const val MIN_YIELD_PERCENT = 1.0
    private const val MAX_YIELD_PERCENT = 100.0

    private data class ComponentEvaluation(
        val node: CostTreeNode,
        val grossCents: Double,
        val yieldAdjustedCents: Double,
        val cycleDetected: Boolean,
    )

    fun buildRawDishCost(
        dish: MenuDish,
        subRecipeMap: Map<String, SubRecipe>,
        ingredientMap: Map<String, VendorIngredient>,
    ): RawDishBuild {
        val childEvals = dish.components.map { component ->
            evaluateComponent(component, subRecipeMap, ingredientMap, emptySet())
        }
        val ingredientSubtotal = childEvals.sumOf { it.yieldAdjustedCents }
        val grossSubtotal = childEvals.sumOf { it.grossCents }.roundToLong()
        val hasCycle = childEvals.any { it.cycleDetected }

        val qFactorCents = (ingredientSubtotal * (dish.qFactorPercent.coerceAtLeast(0.0) / 100.0)).roundToLong()
        val laborCents = ((max(0, dish.laborMinutes) / 60.0) * max(0L, dish.hourlyLaborRateCents)).roundToLong()
        val overheadCents =
            ((ingredientSubtotal + qFactorCents) * (dish.overheadPercent.coerceAtLeast(0.0) / 100.0)).roundToLong()
        val totalPlateCents = ingredientSubtotal.roundToLong() + qFactorCents + laborCents + overheadCents
        val contributionMargin = dish.menuPriceCents - totalPlateCents
        val actualFoodCostPct = if (dish.menuPriceCents > 0L) {
            (totalPlateCents.toDouble() / dish.menuPriceCents.toDouble()) * 100.0
        } else {
            0.0
        }
        val childNodes = childEvals.map { eval ->
            val share = if (totalPlateCents > 0L) {
                (eval.yieldAdjustedCents / totalPlateCents.toDouble()) * 100.0
            } else {
                0.0
            }
            eval.node.copy(shareOfPlatePercent = share)
        }
        val rootTree = CostTreeNode(
            id = dish.id,
            name = dish.name,
            nodeType = CostTreeNodeType.DISH,
            apQuantity = 1.0,
            epQuantity = 1.0,
            unitLabel = "plate",
            yieldPercent = 100.0,
            grossCostCents = grossSubtotal,
            yieldAdjustedCostCents = totalPlateCents,
            shareOfPlatePercent = 100.0,
            cycleDetected = hasCycle,
            children = childNodes,
        )
        return RawDishBuild(
            dish = dish,
            ingredientCostCents = ingredientSubtotal.roundToLong(),
            qFactorCostCents = qFactorCents,
            laborCostCents = laborCents,
            overheadCostCents = overheadCents,
            totalPlateCostCents = totalPlateCents,
            contributionMarginCents = contributionMargin,
            actualFoodCostPercent = actualFoodCostPct,
            suggestedMenuPriceCents = CostingEngine.computeSuggestedPriceCents(
                totalPlateCents,
                dish.targetFoodCostPercent,
            ),
            hasCycleWarning = hasCycle,
            rootTree = rootTree,
        )
    }

    fun computeSubRecipeBatch(
        subRecipe: SubRecipe,
        subRecipeMap: Map<String, SubRecipe>,
        ingredientMap: Map<String, VendorIngredient>,
        visitedSubRecipeIds: Set<String>,
    ): CostingEngine.SubRecipeEvaluation {
        if (subRecipe.id in visitedSubRecipeIds) {
            return CostingEngine.SubRecipeEvaluation(
                batchCostCents = 0L,
                grossCostCents = 0L,
                children = emptyList(),
                cycleDetected = true,
            )
        }
        val nextVisited = visitedSubRecipeIds + subRecipe.id
        val childEvaluations = subRecipe.components.map { component ->
            evaluateComponent(component, subRecipeMap, ingredientMap, nextVisited)
        }
        val rawIngredientSum = childEvaluations.sumOf { it.yieldAdjustedCents }
        val grossSum = childEvaluations.sumOf { it.grossCents }
        val qCost = rawIngredientSum * (subRecipe.qFactorPercent.coerceAtLeast(0.0) / 100.0)
        val laborCost = (max(0, subRecipe.laborMinutes) / 60.0) * max(0L, subRecipe.hourlyLaborRateCents)
        val overheadCost = (rawIngredientSum + qCost) * (subRecipe.overheadPercent.coerceAtLeast(0.0) / 100.0)
        val nodes = childEvaluations.map { eval ->
            val share = if (rawIngredientSum > 0.0) {
                (eval.yieldAdjustedCents / rawIngredientSum) * 100.0
            } else {
                0.0
            }
            eval.node.copy(shareOfPlatePercent = share)
        }
        return CostingEngine.SubRecipeEvaluation(
            batchCostCents = (rawIngredientSum + qCost + laborCost + overheadCost).roundToLong(),
            grossCostCents = grossSum.roundToLong(),
            children = nodes,
            cycleDetected = childEvaluations.any { it.cycleDetected },
        )
    }

    private fun evaluateComponent(
        component: RecipeComponent,
        subRecipeMap: Map<String, SubRecipe>,
        ingredientMap: Map<String, VendorIngredient>,
        visitedSubRecipeIds: Set<String>,
    ): ComponentEvaluation {
        return when (component.targetType) {
            ComponentTargetType.INGREDIENT -> {
                val ingredient = ingredientMap[component.targetId]
                if (ingredient == null) {
                    missingNode(component, CostTreeNodeType.INGREDIENT, "Missing ingredient")
                } else {
                    evaluateIngredient(component, ingredient)
                }
            }
            ComponentTargetType.SUB_RECIPE -> {
                val subRecipe = subRecipeMap[component.targetId]
                if (subRecipe == null) {
                    missingNode(component, CostTreeNodeType.SUB_RECIPE, "Missing sub-recipe")
                } else {
                    evaluateSubRecipe(component, subRecipe, subRecipeMap, ingredientMap, visitedSubRecipeIds)
                }
            }
        }
    }

    private fun evaluateIngredient(
        component: RecipeComponent,
        ingredient: VendorIngredient,
    ): ComponentEvaluation {
        val safeQty = max(0.0, component.quantity)
        val unitMismatch = component.unit.family != ingredient.purchaseUnit.family
        val epBaseQty = if (unitMismatch) safeQty else safeQty * component.unit.factorToBase
        val yieldFraction = ingredient.yieldPercent.coerceIn(MIN_YIELD_PERCENT, MAX_YIELD_PERCENT) / 100.0
        val packBaseUnits = max(0.0001, ingredient.packSize) * ingredient.purchaseUnit.factorToBase
        val apCostPerBase = ingredient.packPriceCents.toDouble() / packBaseUnits
        val grossCents = epBaseQty * apCostPerBase
        val yieldAdjustedCents = grossCents / yieldFraction

        return ComponentEvaluation(
            node = CostTreeNode(
                id = "${component.id}_${ingredient.id}",
                name = ingredient.name,
                nodeType = CostTreeNodeType.INGREDIENT,
                apQuantity = safeQty / yieldFraction,
                epQuantity = safeQty,
                unitLabel = component.unit.label,
                yieldPercent = ingredient.yieldPercent,
                grossCostCents = grossCents.roundToLong(),
                yieldAdjustedCostCents = yieldAdjustedCents.roundToLong(),
                shareOfPlatePercent = 0.0,
                unitMismatch = unitMismatch,
            ),
            grossCents = grossCents,
            yieldAdjustedCents = yieldAdjustedCents,
            cycleDetected = false,
        )
    }

    private fun evaluateSubRecipe(
        component: RecipeComponent,
        subRecipe: SubRecipe,
        subRecipeMap: Map<String, SubRecipe>,
        ingredientMap: Map<String, VendorIngredient>,
        visitedSubRecipeIds: Set<String>,
    ): ComponentEvaluation {
        val batchEval = computeSubRecipeBatch(subRecipe, subRecipeMap, ingredientMap, visitedSubRecipeIds)
        val safeQty = max(0.0, component.quantity)
        val unitMismatch = component.unit.family != subRecipe.yieldUnit.family
        val batchBaseQty = max(0.0001, subRecipe.yieldQuantity) * subRecipe.yieldUnit.factorToBase
        val requestedBaseQty = if (unitMismatch) {
            safeQty * subRecipe.yieldUnit.factorToBase
        } else {
            safeQty * component.unit.factorToBase
        }
        val portionRatio = requestedBaseQty / batchBaseQty
        val portionCost = batchEval.batchCostCents.toDouble() * portionRatio
        val portionGross = batchEval.grossCostCents.toDouble() * portionRatio

        val scaledChildren = batchEval.children.map { child ->
            child.copy(
                apQuantity = child.apQuantity * portionRatio,
                epQuantity = child.epQuantity * portionRatio,
                grossCostCents = (child.grossCostCents * portionRatio).roundToLong(),
                yieldAdjustedCostCents = (child.yieldAdjustedCostCents * portionRatio).roundToLong(),
            )
        }
        return ComponentEvaluation(
            node = CostTreeNode(
                id = "${component.id}_${subRecipe.id}",
                name = subRecipe.name,
                nodeType = CostTreeNodeType.SUB_RECIPE,
                apQuantity = safeQty,
                epQuantity = safeQty,
                unitLabel = component.unit.label,
                yieldPercent = 100.0,
                grossCostCents = portionGross.roundToLong(),
                yieldAdjustedCostCents = portionCost.roundToLong(),
                shareOfPlatePercent = 0.0,
                unitMismatch = unitMismatch,
                cycleDetected = batchEval.cycleDetected,
                children = scaledChildren,
            ),
            grossCents = portionGross,
            yieldAdjustedCents = portionCost,
            cycleDetected = batchEval.cycleDetected,
        )
    }

    private fun missingNode(
        component: RecipeComponent,
        nodeType: CostTreeNodeType,
        label: String,
    ): ComponentEvaluation = ComponentEvaluation(
        node = CostTreeNode(
            id = component.id,
            name = label,
            nodeType = nodeType,
            apQuantity = component.quantity,
            epQuantity = component.quantity,
            unitLabel = component.unit.label,
            yieldPercent = 100.0,
            grossCostCents = 0L,
            yieldAdjustedCostCents = 0L,
            shareOfPlatePercent = 0.0,
        ),
        grossCents = 0.0,
        yieldAdjustedCents = 0.0,
        cycleDetected = false,
    )
}
