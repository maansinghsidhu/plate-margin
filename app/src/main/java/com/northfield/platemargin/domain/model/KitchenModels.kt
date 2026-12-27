package com.northfield.platemargin.domain.model

import kotlinx.serialization.Serializable

enum class UnitFamily {
    MASS,
    VOLUME,
    COUNT,
}

@Serializable
enum class PurchaseUnit(
    val label: String,
    val family: UnitFamily,
    val factorToBase: Double,
) {
    KG("kg", UnitFamily.MASS, 1000.0),
    G("g", UnitFamily.MASS, 1.0),
    LB("lb", UnitFamily.MASS, 453.59237),
    OZ("oz", UnitFamily.MASS, 28.349523),
    L("L", UnitFamily.VOLUME, 1000.0),
    ML("mL", UnitFamily.VOLUME, 1.0),
    FL_OZ("fl oz", UnitFamily.VOLUME, 29.5735),
    EACH("ea", UnitFamily.COUNT, 1.0),
    CASE("case", UnitFamily.COUNT, 1.0),
}

@Serializable
enum class ComponentTargetType {
    INGREDIENT,
    SUB_RECIPE,
}

@Serializable
enum class QuadrantClass(
    val displayName: String,
    val chefAdvice: String,
) {
    STAR(
        displayName = "Star",
        chefAdvice = "High popularity & high margin. Feature prominently on menu; protect portion consistency.",
    ),
    PLOWHORSE(
        displayName = "Plowhorse",
        chefAdvice = "Popular crowd-pleaser with thin margin. Test modest price lift or trim high-cost garnish.",
    ),
    PUZZLE(
        displayName = "Puzzle",
        chefAdvice = "Strong margin per plate but low volume. Train servers to upsell or reposition on menu.",
    ),
    DOG(
        displayName = "Dog",
        chefAdvice = "Low volume & low margin. Re-engineer sub-recipe cost, bundle as special, or rotate off.",
    ),
}

@Serializable
data class VendorIngredient(
    val id: String,
    val name: String,
    val category: String,
    val vendorName: String,
    val packSize: Double,
    val purchaseUnit: PurchaseUnit,
    val packPriceCents: Long,
    val yieldPercent: Double,
    val lastPackPriceCents: Long? = null,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class RecipeComponent(
    val id: String,
    val targetType: ComponentTargetType,
    val targetId: String,
    val quantity: Double,
    val unit: PurchaseUnit,
)

@Serializable
data class SubRecipe(
    val id: String,
    val name: String,
    val prepCategory: String,
    val yieldQuantity: Double,
    val yieldUnit: PurchaseUnit,
    val qFactorPercent: Double = 3.0,
    val laborMinutes: Int = 15,
    val hourlyLaborRateCents: Long = 2200L,
    val overheadPercent: Double = 4.0,
    val components: List<RecipeComponent>,
)

@Serializable
data class MenuDish(
    val id: String,
    val name: String,
    val menuCategory: String,
    val menuPriceCents: Long,
    val targetFoodCostPercent: Double = 28.0,
    val weeklyUnitsSold: Int = 40,
    val qFactorPercent: Double = 4.0,
    val laborMinutes: Int = 8,
    val hourlyLaborRateCents: Long = 2200L,
    val overheadPercent: Double = 5.0,
    val components: List<RecipeComponent>,
)

@Serializable
data class PriceHistoryEntry(
    val id: String,
    val ingredientId: String,
    val ingredientName: String,
    val vendorName: String,
    val oldPriceCents: Long,
    val newPriceCents: Long,
    val recordedAtEpochMs: Long,
    val source: String,
)

enum class CostTreeNodeType {
    DISH,
    SUB_RECIPE,
    INGREDIENT,
}

data class CostTreeNode(
    val id: String,
    val name: String,
    val nodeType: CostTreeNodeType,
    val apQuantity: Double,
    val epQuantity: Double,
    val unitLabel: String,
    val yieldPercent: Double,
    val grossCostCents: Long,
    val yieldAdjustedCostCents: Long,
    val shareOfPlatePercent: Double,
    val unitMismatch: Boolean = false,
    val cycleDetected: Boolean = false,
    val children: List<CostTreeNode> = emptyList(),
)

data class DishCostSummary(
    val dish: MenuDish,
    val ingredientCostCents: Long,
    val qFactorCostCents: Long,
    val laborCostCents: Long,
    val overheadCostCents: Long,
    val totalPlateCostCents: Long,
    val contributionMarginCents: Long,
    val actualFoodCostPercent: Double,
    val suggestedMenuPriceCents: Long,
    val weeklyRevenueCents: Long,
    val weeklyProfitCents: Long,
    val popularitySharePercent: Double,
    val quadrant: QuadrantClass,
    val hasCycleWarning: Boolean,
    val rootTree: CostTreeNode,
)

data class MenuMatrixAnalysis(
    val summaries: List<DishCostSummary>,
    val popularityThresholdPercent: Double,
    val contributionThresholdCents: Long,
    val averageFoodCostPercent: Double,
    val totalWeeklyRevenueCents: Long,
    val totalWeeklyProfitCents: Long,
)
