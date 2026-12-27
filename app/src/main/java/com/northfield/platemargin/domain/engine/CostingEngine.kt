package com.northfield.platemargin.domain.engine

import com.northfield.platemargin.domain.model.ComponentTargetType
import com.northfield.platemargin.domain.model.CostTreeNode
import com.northfield.platemargin.domain.model.CostTreeNodeType
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.MenuMatrixAnalysis
import com.northfield.platemargin.domain.model.PurchaseUnit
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
            (KASAVANA_SMITH_POPULARITY_FACTOR * (100.0 / dishes.size))
        }

        val rawBuilds = dishes.map { dish ->
            buildRawDishCost(dish, subRecipeMap, ingredientMap)
        }

        val weightedMarginSum = rawBuilds.sumOf { raw ->
            val sold = max(0, raw.dish.weeklyUnitsSold).toDouble()
            raw.contributionMarginCents.toDouble() * sold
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
            val quadrant = classifyQuadrant(
                popularitySharePercent = popSharePct,
                popularityThresholdPercent = popularityThresholdPct,
                contributionMarginCents = raw.contributionMarginCents,
                contributionThresholdCents = contributionThresholdCents,
            )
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
                quadrant = quadrant,
                hasCycleWarning = raw.hasCycleWarning,
                rootTree = raw.rootTree,
            )
        }

        val totalRevenue = summaries.sumOf { it.weeklyRevenueCents }
        val totalProfit = summaries.sumOf { it.weeklyProfitCents }
        val avgFoodCost = if (summaries.isNotEmpty()) {
            summaries.map { it.actualFoodCostPercent }.average()
        } else {
            0.0
        }

        return MenuMatrixAnalysis(
            summaries = summaries,
            popularityThresholdPercent = popularityThresholdPct,
            contributionThresholdCents = contributionThresholdCents,
            averageFoodCostPercent = avgFoodCost,
            totalWeeklyRevenueCents = totalRevenue,
            totalWeeklyProfitCents = totalProfit,
        )
    }

    fun analyzeSingleDish(
        dish: MenuDish,
        subRecipes: List<SubRecipe>,
        ingredients: List<VendorIngredient>,
    ): DishCostSummary {
        return analyzeMenu(listOf(dish), subRecipes, ingredients).summaries.first()
    }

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
    ): SubRecipeEvaluation {
        if (subRecipe.id in visitedSubRecipeIds) {
            return SubRecipeEvaluation(
                batchCostCents = 0L,
                grossCostCents = 0L,
                children = emptyList(),
                cycleDetected = true,
            )
        }

        val nextVisited = visitedSubRecipeIds + subRecipe.id
        var rawIngredientSum = 0.0
        var grossSum = 0.0
        var cycleFound = false
        val childEvaluations = mutableListOf<ComponentEvaluation>()

        for (component in subRecipe.components) {
            val eval = evaluateComponent(component, subRecipeMap, ingredientMap, nextVisited)
            rawIngredientSum += eval.yieldAdjustedCents
            grossSum += eval.grossCents
            if (eval.cycleDetected) cycleFound = true
            childEvaluations += eval
        }

        val qCost = rawIngredientSum * (subRecipe.qFactorPercent.coerceAtLeast(0.0) / 100.0)
        val laborCost = (max(0, subRecipe.laborMinutes) / 60.0) * max(0L, subRecipe.hourlyLaborRateCents)
        val overheadCost = (rawIngredientSum + qCost) * (subRecipe.overheadPercent.coerceAtLeast(0.0) / 100.0)
        val totalBatch = (rawIngredientSum + qCost + laborCost + overheadCost).roundToLong()

        val nodes = childEvaluations.map { eval ->
            val share = if (rawIngredientSum > 0.0) {
                (eval.yieldAdjustedCents / rawIngredientSum) * 100.0
            } else {
                0.0
            }
            eval.node.copy(shareOfPlatePercent = share)
        }

        return SubRecipeEvaluation(
            batchCostCents = totalBatch,
            grossCostCents = grossSum.roundToLong(),
            children = nodes,
            cycleDetected = cycleFound,
        )
    }

    private fun buildRawDishCost(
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
        val overheadCents = (
            (ingredientSubtotal + qFactorCents) *
                (dish.overheadPercent.coerceAtLeast(0.0) / 100.0)
            ).roundToLong()
        val totalPlateCents = ingredientSubtotal.roundToLong() + qFactorCents + laborCents + overheadCents
        val contributionMargin = dish.menuPriceCents - totalPlateCents
        val actualFoodCostPct = if (dish.menuPriceCents > 0L) {
            (totalPlateCents.toDouble() / dish.menuPriceCents.toDouble()) * 100.0
        } else {
            0.0
        }
        val suggestedPrice = computeSuggestedPriceCents(totalPlateCents, dish.targetFoodCostPercent)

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
            suggestedMenuPriceCents = suggestedPrice,
            hasCycleWarning = hasCycle,
            rootTree = rootTree,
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
                    missingNodeEvaluation(component, CostTreeNodeType.INGREDIENT, "Missing ingredient")
                } else {
                    evaluateIngredientComponent(component, ingredient)
                }
            }
            ComponentTargetType.SUB_RECIPE -> {
                val subRecipe = subRecipeMap[component.targetId]
                if (subRecipe == null) {
                    missingNodeEvaluation(component, CostTreeNodeType.SUB_RECIPE, "Missing sub-recipe")
                } else {
                    evaluateSubRecipeComponent(component, subRecipe, subRecipeMap, ingredientMap, visitedSubRecipeIds)
                }
            }
        }
    }

    private fun evaluateIngredientComponent(
        component: RecipeComponent,
        ingredient: VendorIngredient,
    ): ComponentEvaluation {
        val safeQty = max(0.0, component.quantity)
        val unitMismatch = component.unit.family != ingredient.purchaseUnit.family
        val epBaseQty = if (unitMismatch) {
            safeQty
        } else {
            safeQty * component.unit.factorToBase
        }
        val yieldFraction = ingredient.yieldPercent.coerceIn(MIN_YIELD_PERCENT, MAX_YIELD_PERCENT) / 100.0
        val apQtyDisplay = safeQty / yieldFraction

        val safePackSize = max(0.0001, ingredient.packSize)
        val packBaseUnits = safePackSize * ingredient.purchaseUnit.factorToBase
        val apCostPerBase = ingredient.packPriceCents.toDouble() / packBaseUnits
        val grossCents = epBaseQty * apCostPerBase
        val yieldAdjustedCents = grossCents / yieldFraction

        val node = CostTreeNode(
            id = "${component.id}_${ingredient.id}",
            name = ingredient.name,
            nodeType = CostTreeNodeType.INGREDIENT,
            apQuantity = apQtyDisplay,
            epQuantity = safeQty,
            unitLabel = component.unit.label,
            yieldPercent = ingredient.yieldPercent,
            grossCostCents = grossCents.roundToLong(),
            yieldAdjustedCostCents = yieldAdjustedCents.roundToLong(),
            shareOfPlatePercent = 0.0,
            unitMismatch = unitMismatch,
        )
        return ComponentEvaluation(
            node = node,
            grossCents = grossCents,
            yieldAdjustedCents = yieldAdjustedCents,
            cycleDetected = false,
        )
    }

    private fun evaluateSubRecipeComponent(
        component: RecipeComponent,
        subRecipe: SubRecipe,
        subRecipeMap: Map<String, SubRecipe>,
        ingredientMap: Map<String, VendorIngredient>,
        visitedSubRecipeIds: Set<String>,
    ): ComponentEvaluation {
        val batchEval = computeSubRecipeBatchCostCents(subRecipe, subRecipeMap, ingredientMap, visitedSubRecipeIds)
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
                yieldAdjustedCostCents = (child.yieldAdjustedCents * portionRatio).roundToLong(),
            )
        }

        val node = CostTreeNode(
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
        )
        return ComponentEvaluation(
            node = node,
            grossCents = portionGross,
            yieldAdjustedCents = portionCost,
            cycleDetected = batchEval.cycleDetected,
        )
    }

    private fun missingNodeEvaluation(
        component: RecipeComponent,
        nodeType: CostTreeNodeType,
        label: String,
    ): ComponentEvaluation {
        val node = CostTreeNode(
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
        )
        return ComponentEvaluation(node = node, grossCents = 0.0, yieldAdjustedCents = 0.0, cycleDetected = false)
    }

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

    fun convertUnit(
        quantity: Double,
        from: PurchaseUnit,
        to: PurchaseUnit,
    ): Double? {
        if (from.family != to.family) return null
        return (quantity * from.factorToBase) / to.factorToBase
    }

    data class SubRecipeEvaluation(
        val batchCostCents: Long,
        val grossCostCents: Long,
        val children: List<CostTreeNode>,
        val cycleDetected: Boolean,
    )

    private data class ComponentEvaluation(
        val node: CostTreeNode,
        val grossCents: Double,
        val yieldAdjustedCents: Double,
        val cycleDetected: Boolean,
    )

    private data class RawDishBuild(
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
}
