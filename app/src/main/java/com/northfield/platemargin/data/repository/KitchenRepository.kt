package com.northfield.platemargin.data.repository

import com.northfield.platemargin.data.ai.ParsedInvoiceLine
import com.northfield.platemargin.data.local.IngredientEntity
import com.northfield.platemargin.data.local.KitchenDao
import com.northfield.platemargin.data.local.MenuDishEntity
import com.northfield.platemargin.data.local.PriceHistoryEntity
import com.northfield.platemargin.data.local.SeedKitchenCatalog
import com.northfield.platemargin.data.local.SubRecipeEntity
import com.northfield.platemargin.data.preferences.PreferencesRepository
import com.northfield.platemargin.domain.codec.VendorPriceImportRow
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.PriceHistoryEntry
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToLong

class KitchenRepository(
    private val dao: KitchenDao,
    private val preferencesRepository: PreferencesRepository,
) {
    val ingredientsFlow: Flow<List<VendorIngredient>> =
        dao.observeIngredients().map { rows -> rows.map { it.toDomain() } }

    val subRecipesFlow: Flow<List<SubRecipe>> =
        dao.observeSubRecipes().map { rows -> rows.map { it.toDomain() } }

    val dishesFlow: Flow<List<MenuDish>> =
        dao.observeDishes().map { rows -> rows.map { it.toDomain() } }

    val priceHistoryFlow: Flow<List<PriceHistoryEntry>> =
        dao.observePriceHistory().map { rows -> rows.map { it.toDomain() } }

    suspend fun ensureSeededIfFirstLaunch() = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.getSnapshot()
        if (!prefs.hasSeededCatalog && dao.getAllDishes().isEmpty() && dao.getAllIngredients().isEmpty()) {
            seedSampleCatalog()
            preferencesRepository.markCatalogSeeded(true)
        }
    }

    suspend fun resetToSampleCatalog() = withContext(Dispatchers.IO) {
        dao.clearDishes()
        dao.clearSubRecipes()
        dao.clearIngredients()
        dao.clearPriceHistory()
        seedSampleCatalog()
        preferencesRepository.markCatalogSeeded(true)
    }

    private suspend fun seedSampleCatalog() {
        dao.upsertIngredients(SeedKitchenCatalog.ingredients.map { IngredientEntity.fromDomain(it) })
        dao.upsertSubRecipes(SeedKitchenCatalog.subRecipes.map { SubRecipeEntity.fromDomain(it) })
        dao.upsertDishes(SeedKitchenCatalog.dishes.map { MenuDishEntity.fromDomain(it) })
        SeedKitchenCatalog.priceHistory.forEach {
            dao.insertPriceHistory(PriceHistoryEntity.fromDomain(it))
        }
    }

    suspend fun saveIngredient(ingredient: VendorIngredient) = withContext(Dispatchers.IO) {
        val existing = dao.getAllIngredients().firstOrNull { it.id == ingredient.id }
        val now = System.currentTimeMillis()
        val updated = ingredient.copy(
            lastPackPriceCents = existing?.packPriceCents ?: ingredient.lastPackPriceCents,
            updatedAtEpochMs = now,
        )
        dao.upsertIngredient(IngredientEntity.fromDomain(updated))
        if (existing != null && existing.packPriceCents != ingredient.packPriceCents) {
            dao.insertPriceHistory(
                PriceHistoryEntity.fromDomain(
                    PriceHistoryEntry(
                        id = "ph_${UUID.randomUUID()}",
                        ingredientId = ingredient.id,
                        ingredientName = ingredient.name,
                        vendorName = ingredient.vendorName,
                        oldPriceCents = existing.packPriceCents,
                        newPriceCents = ingredient.packPriceCents,
                        recordedAtEpochMs = now,
                        source = "Manual Edit",
                    ),
                ),
            )
        }
    }

    suspend fun deleteIngredient(id: String) = withContext(Dispatchers.IO) {
        dao.deleteIngredientById(id)
    }

    suspend fun saveSubRecipe(subRecipe: SubRecipe) = withContext(Dispatchers.IO) {
        dao.upsertSubRecipe(SubRecipeEntity.fromDomain(subRecipe))
    }

    suspend fun deleteSubRecipe(id: String) = withContext(Dispatchers.IO) {
        dao.deleteSubRecipeById(id)
    }

    suspend fun saveDish(dish: MenuDish) = withContext(Dispatchers.IO) {
        dao.upsertDish(MenuDishEntity.fromDomain(dish))
    }

    suspend fun deleteDish(id: String) = withContext(Dispatchers.IO) {
        dao.deleteDishById(id)
    }

    suspend fun applyCsvVendorImport(rows: List<VendorPriceImportRow>): Int = withContext(Dispatchers.IO) {
        val existing = dao.getAllIngredients()
        val now = System.currentTimeMillis()
        var updatedCount = 0

        for (row in rows) {
            val match = existing.firstOrNull { it.name.equals(row.ingredientName, ignoreCase = true) }
            if (match != null) {
                val updated = match.copy(
                    vendorName = row.vendorName,
                    packSize = row.packSize,
                    purchaseUnit = row.unit,
                    packPriceCents = row.packPriceCents,
                    yieldPercent = row.yieldPercent ?: match.yieldPercent,
                    lastPackPriceCents = match.packPriceCents,
                    updatedAtEpochMs = now,
                )
                dao.upsertIngredient(updated)
                if (match.packPriceCents != row.packPriceCents) {
                    dao.insertPriceHistory(
                        PriceHistoryEntity.fromDomain(
                            PriceHistoryEntry(
                                id = "ph_${UUID.randomUUID()}",
                                ingredientId = match.id,
                                ingredientName = match.name,
                                vendorName = row.vendorName,
                                oldPriceCents = match.packPriceCents,
                                newPriceCents = row.packPriceCents,
                                recordedAtEpochMs = now,
                                source = "CSV Import",
                            ),
                        ),
                    )
                }
            } else {
                val newEntity = IngredientEntity(
                    id = "ing_${UUID.randomUUID().toString().take(8)}",
                    name = row.ingredientName,
                    category = "Imported",
                    vendorName = row.vendorName,
                    packSize = row.packSize,
                    purchaseUnit = row.unit,
                    packPriceCents = row.packPriceCents,
                    yieldPercent = row.yieldPercent ?: 90.0,
                    lastPackPriceCents = null,
                    updatedAtEpochMs = now,
                )
                dao.upsertIngredient(newEntity)
            }
            updatedCount++
        }
        updatedCount
    }

    suspend fun applyInvoiceLines(
        lines: List<ParsedInvoiceLine>,
        sourceLabel: String,
    ): Int = withContext(Dispatchers.IO) {
        val existing = dao.getAllIngredients()
        val now = System.currentTimeMillis()
        var applied = 0
        for (line in lines) {
            val newCents = (line.newPackPriceDollars * 100.0).roundToLong().coerceAtLeast(0L)
            val match = existing.firstOrNull {
                it.id == line.matchedIngredientId || it.name.equals(line.ingredientName, ignoreCase = true)
            }
            if (match != null) {
                dao.upsertIngredient(
                    match.copy(
                        packPriceCents = newCents,
                        lastPackPriceCents = match.packPriceCents,
                        updatedAtEpochMs = now,
                    ),
                )
                if (match.packPriceCents != newCents) {
                    dao.insertPriceHistory(
                        PriceHistoryEntity.fromDomain(
                            PriceHistoryEntry(
                                id = "ph_${UUID.randomUUID()}",
                                ingredientId = match.id,
                                ingredientName = match.name,
                                vendorName = line.vendorName,
                                oldPriceCents = match.packPriceCents,
                                newPriceCents = newCents,
                                recordedAtEpochMs = now,
                                source = sourceLabel,
                            ),
                        ),
                    )
                }
            } else {
                val unit = PurchaseUnit.entries.firstOrNull {
                    it.label.equals(line.unit, ignoreCase = true)
                } ?: PurchaseUnit.KG
                dao.upsertIngredient(
                    IngredientEntity(
                        id = "ing_${UUID.randomUUID().toString().take(8)}",
                        name = line.ingredientName,
                        category = "Invoice",
                        vendorName = line.vendorName,
                        packSize = line.packSize.coerceAtLeast(0.1),
                        purchaseUnit = unit,
                        packPriceCents = newCents,
                        yieldPercent = 90.0,
                        lastPackPriceCents = null,
                        updatedAtEpochMs = now,
                    ),
                )
            }
            applied++
        }
        applied
    }
}
