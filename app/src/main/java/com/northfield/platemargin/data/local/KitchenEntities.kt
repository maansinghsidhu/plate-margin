package com.northfield.platemargin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.PriceHistoryEntry
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.RecipeComponent
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "vendor_ingredients")
data class IngredientEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val vendorName: String,
    val packSize: Double,
    val purchaseUnit: PurchaseUnit,
    val packPriceCents: Long,
    val yieldPercent: Double,
    val lastPackPriceCents: Long?,
    val updatedAtEpochMs: Long,
) {
    fun toDomain(): VendorIngredient = VendorIngredient(
        id = id,
        name = name,
        category = category,
        vendorName = vendorName,
        packSize = packSize,
        purchaseUnit = purchaseUnit,
        packPriceCents = packPriceCents,
        yieldPercent = yieldPercent,
        lastPackPriceCents = lastPackPriceCents,
        updatedAtEpochMs = updatedAtEpochMs,
    )

    companion object {
        fun fromDomain(model: VendorIngredient): IngredientEntity = IngredientEntity(
            id = model.id,
            name = model.name,
            category = model.category,
            vendorName = model.vendorName,
            packSize = model.packSize,
            purchaseUnit = model.purchaseUnit,
            packPriceCents = model.packPriceCents,
            yieldPercent = model.yieldPercent,
            lastPackPriceCents = model.lastPackPriceCents,
            updatedAtEpochMs = model.updatedAtEpochMs,
        )
    }
}

@Entity(tableName = "sub_recipes")
data class SubRecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val prepCategory: String,
    val yieldQuantity: Double,
    val yieldUnit: PurchaseUnit,
    val qFactorPercent: Double,
    val laborMinutes: Int,
    val hourlyLaborRateCents: Long,
    val overheadPercent: Double,
    val components: List<RecipeComponent>,
) {
    fun toDomain(): SubRecipe = SubRecipe(
        id = id,
        name = name,
        prepCategory = prepCategory,
        yieldQuantity = yieldQuantity,
        yieldUnit = yieldUnit,
        qFactorPercent = qFactorPercent,
        laborMinutes = laborMinutes,
        hourlyLaborRateCents = hourlyLaborRateCents,
        overheadPercent = overheadPercent,
        components = components,
    )

    companion object {
        fun fromDomain(model: SubRecipe): SubRecipeEntity = SubRecipeEntity(
            id = model.id,
            name = model.name,
            prepCategory = model.prepCategory,
            yieldQuantity = model.yieldQuantity,
            yieldUnit = model.yieldUnit,
            qFactorPercent = model.qFactorPercent,
            laborMinutes = model.laborMinutes,
            hourlyLaborRateCents = model.hourlyLaborRateCents,
            overheadPercent = model.overheadPercent,
            components = model.components,
        )
    }
}

@Entity(tableName = "menu_dishes")
data class MenuDishEntity(
    @PrimaryKey val id: String,
    val name: String,
    val menuCategory: String,
    val menuPriceCents: Long,
    val targetFoodCostPercent: Double,
    val weeklyUnitsSold: Int,
    val qFactorPercent: Double,
    val laborMinutes: Int,
    val hourlyLaborRateCents: Long,
    val overheadPercent: Double,
    val components: List<RecipeComponent>,
) {
    fun toDomain(): MenuDish = MenuDish(
        id = id,
        name = name,
        menuCategory = menuCategory,
        menuPriceCents = menuPriceCents,
        targetFoodCostPercent = targetFoodCostPercent,
        weeklyUnitsSold = weeklyUnitsSold,
        qFactorPercent = qFactorPercent,
        laborMinutes = laborMinutes,
        hourlyLaborRateCents = hourlyLaborRateCents,
        overheadPercent = overheadPercent,
        components = components,
    )

    companion object {
        fun fromDomain(model: MenuDish): MenuDishEntity = MenuDishEntity(
            id = model.id,
            name = model.name,
            menuCategory = model.menuCategory,
            menuPriceCents = model.menuPriceCents,
            targetFoodCostPercent = model.targetFoodCostPercent,
            weeklyUnitsSold = model.weeklyUnitsSold,
            qFactorPercent = model.qFactorPercent,
            laborMinutes = model.laborMinutes,
            hourlyLaborRateCents = model.hourlyLaborRateCents,
            overheadPercent = model.overheadPercent,
            components = model.components,
        )
    }
}

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey val id: String,
    val ingredientId: String,
    val ingredientName: String,
    val vendorName: String,
    val oldPriceCents: Long,
    val newPriceCents: Long,
    val recordedAtEpochMs: Long,
    val source: String,
) {
    fun toDomain(): PriceHistoryEntry = PriceHistoryEntry(
        id = id,
        ingredientId = ingredientId,
        ingredientName = ingredientName,
        vendorName = vendorName,
        oldPriceCents = oldPriceCents,
        newPriceCents = newPriceCents,
        recordedAtEpochMs = recordedAtEpochMs,
        source = source,
    )

    companion object {
        fun fromDomain(model: PriceHistoryEntry): PriceHistoryEntity = PriceHistoryEntity(
            id = model.id,
            ingredientId = model.ingredientId,
            ingredientName = model.ingredientName,
            vendorName = model.vendorName,
            oldPriceCents = model.oldPriceCents,
            newPriceCents = model.newPriceCents,
            recordedAtEpochMs = model.recordedAtEpochMs,
            source = model.source,
        )
    }
}

class RoomConverters {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @TypeConverter
    fun fromUnit(unit: PurchaseUnit): String = unit.name

    @TypeConverter
    fun toUnit(value: String): PurchaseUnit =
        PurchaseUnit.entries.firstOrNull { it.name == value } ?: PurchaseUnit.EACH

    @TypeConverter
    fun fromComponentList(list: List<RecipeComponent>): String = json.encodeToString(list)

    @TypeConverter
    fun toComponentList(raw: String): List<RecipeComponent> =
        runCatching { json.decodeFromString<List<RecipeComponent>>(raw) }.getOrDefault(emptyList())
}
