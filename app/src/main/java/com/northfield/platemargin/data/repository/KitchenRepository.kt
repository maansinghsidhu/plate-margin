package com.northfield.platemargin.data.repository

import com.northfield.platemargin.data.ai.ParsedInvoiceLine
import com.northfield.platemargin.data.local.IngredientDao
import com.northfield.platemargin.data.local.IngredientEntity
import com.northfield.platemargin.data.local.MenuDishEntity
import com.northfield.platemargin.data.local.PriceHistoryEntity
import com.northfield.platemargin.data.local.RecipeDao
import com.northfield.platemargin.data.local.SeedKitchenCatalog
import com.northfield.platemargin.data.local.SubRecipeEntity
import com.northfield.platemargin.data.preferences.PreferencesRepository
import com.northfield.platemargin.domain.codec.VendorPriceImportRow
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.PriceHistoryEntry
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import java.util.UUID
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class KitchenRepository(
    private val ingredientDao: IngredientDao,
    private val recipeDao: RecipeDao,
    private val preferencesRepository: PreferencesRepository,
) {
    val ingredientsFlow: Flow<List<VendorIngredient>> =
        ingredientDao.observeIngredients().map { rows -> rows.map { it.toDomain() } }

    val subRecipesFlow: Flow<List<SubRecipe>> =
        recipeDao.observeSubRecipes().map { rows -> rows.map { it.toDomain() } }

    val dishesFlow: Flow<List<MenuDish>> =
        recipeDao.observeDishes().map { rows -> rows.map { it.toDomain() } }

    val priceHistoryFlow: Flow<List<PriceHistoryEntry>> =
        ingredientDao.observePriceHistory().map { rows -> rows.map { it.toDomain() } }

    suspend fun ensureSeededIfFirstLaunch() {
        withContext(Dispatchers.IO) {
            val prefs = preferencesRepository.getSnapshot()
            val emptyCatalog = recipeDao.getAllDishes().isEmpty() && ingredientDao.getAllIngredients().isEmpty()
            if (!prefs.hasSeededCatalog && emptyCatalog) {
                VendorImportApplier.seedCatalog(ingredientDao, recipeDao, preferencesRepository)
            }
        }
    }

    suspend fun resetToSampleCatalog() {
        withContext(Dispatchers.IO) {
            recipeDao.clearDishes()
            recipeDao.clearSubRecipes()
            ingredientDao.clearIngredients()
            ingredientDao.clearPriceHistory()
            VendorImportApplier.seedCatalog(ingredientDao, recipeDao, preferencesRepository)
        }
    }

    suspend fun saveIngredient(ingredient: VendorIngredient) {
        withContext(Dispatchers.IO) {
            val existing = ingredientDao.getAllIngredients().firstOrNull { it.id == ingredient.id }
            val now = System.currentTimeMillis()
            val updated = ingredient.copy(
                lastPackPriceCents = existing?.packPriceCents ?: ingredient.lastPackPriceCents,
                updatedAtEpochMs = now,
            )
            ingredientDao.upsertIngredients(listOf(IngredientEntity.fromDomain(updated)))
            if (existing != null && existing.packPriceCents != ingredient.packPriceCents) {
                ingredientDao.insertPriceHistory(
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
    }

    suspend fun deleteIngredient(id: String) {
        withContext(Dispatchers.IO) {
            ingredientDao.deleteIngredientById(id)
        }
    }

    suspend fun saveSubRecipe(subRecipe: SubRecipe) {
        withContext(Dispatchers.IO) {
            recipeDao.upsertSubRecipes(listOf(SubRecipeEntity.fromDomain(subRecipe)))
        }
    }

    suspend fun deleteSubRecipe(id: String) {
        withContext(Dispatchers.IO) {
            recipeDao.deleteSubRecipeById(id)
        }
    }

    suspend fun saveDish(dish: MenuDish) {
        withContext(Dispatchers.IO) {
            recipeDao.upsertDishes(listOf(MenuDishEntity.fromDomain(dish)))
        }
    }

    suspend fun deleteDish(id: String) {
        withContext(Dispatchers.IO) {
            recipeDao.deleteDishById(id)
        }
    }

    suspend fun applyCsvVendorImport(rows: List<VendorPriceImportRow>): Int {
        return withContext(Dispatchers.IO) {
            VendorImportApplier.applyCsvRows(ingredientDao, rows)
        }
    }

    suspend fun applyInvoiceLines(
        lines: List<ParsedInvoiceLine>,
        sourceLabel: String,
    ): Int {
        return withContext(Dispatchers.IO) {
            VendorImportApplier.applyInvoiceLines(ingredientDao, lines, sourceLabel)
        }
    }
}

private object VendorImportApplier {
    suspend fun seedCatalog(
        ingredientDao: IngredientDao,
        recipeDao: RecipeDao,
        preferencesRepository: PreferencesRepository,
    ) {
        ingredientDao.upsertIngredients(SeedKitchenCatalog.ingredients.map { IngredientEntity.fromDomain(it) })
        recipeDao.upsertSubRecipes(SeedKitchenCatalog.subRecipes.map { SubRecipeEntity.fromDomain(it) })
        recipeDao.upsertDishes(SeedKitchenCatalog.dishes.map { MenuDishEntity.fromDomain(it) })
        SeedKitchenCatalog.priceHistory.forEach {
            ingredientDao.insertPriceHistory(PriceHistoryEntity.fromDomain(it))
        }
        preferencesRepository.markCatalogSeeded(true)
    }

    suspend fun applyCsvRows(
        ingredientDao: IngredientDao,
        rows: List<VendorPriceImportRow>,
    ): Int {
        val existing = ingredientDao.getAllIngredients()
        val now = System.currentTimeMillis()
        val toUpsert = mutableListOf<IngredientEntity>()
        for (row in rows) {
            val match = existing.firstOrNull { it.name.equals(row.ingredientName, ignoreCase = true) }
            if (match != null) {
                toUpsert += match.copy(
                    vendorName = row.vendorName,
                    packSize = row.packSize,
                    purchaseUnit = row.unit,
                    packPriceCents = row.packPriceCents,
                    yieldPercent = row.yieldPercent ?: match.yieldPercent,
                    lastPackPriceCents = match.packPriceCents,
                    updatedAtEpochMs = now,
                )
                if (match.packPriceCents != row.packPriceCents) {
                    ingredientDao.insertPriceHistory(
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
                toUpsert += IngredientEntity(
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
            }
        }
        ingredientDao.upsertIngredients(toUpsert)
        return toUpsert.size
    }

    suspend fun applyInvoiceLines(
        ingredientDao: IngredientDao,
        lines: List<ParsedInvoiceLine>,
        sourceLabel: String,
    ): Int {
        val existing = ingredientDao.getAllIngredients()
        val now = System.currentTimeMillis()
        val toUpsert = mutableListOf<IngredientEntity>()
        for (line in lines) {
            val newCents = (line.newPackPriceDollars * 100.0).roundToLong().coerceAtLeast(0L)
            val match = existing.firstOrNull {
                it.id == line.matchedIngredientId || it.name.equals(line.ingredientName, ignoreCase = true)
            }
            if (match != null) {
                toUpsert += match.copy(
                    packPriceCents = newCents,
                    lastPackPriceCents = match.packPriceCents,
                    updatedAtEpochMs = now,
                )
                if (match.packPriceCents != newCents) {
                    ingredientDao.insertPriceHistory(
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
                toUpsert += IngredientEntity(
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
                )
            }
        }
        ingredientDao.upsertIngredients(toUpsert)
        return toUpsert.size
    }
}
