package com.northfield.platemargin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KitchenDao {
    @Query("SELECT * FROM vendor_ingredients ORDER BY name ASC")
    fun observeIngredients(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM vendor_ingredients ORDER BY name ASC")
    suspend fun getAllIngredients(): List<IngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredient(entity: IngredientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredients(entities: List<IngredientEntity>)

    @Query("DELETE FROM vendor_ingredients WHERE id = :id")
    suspend fun deleteIngredientById(id: String)

    @Query("SELECT * FROM sub_recipes ORDER BY name ASC")
    fun observeSubRecipes(): Flow<List<SubRecipeEntity>>

    @Query("SELECT * FROM sub_recipes ORDER BY name ASC")
    suspend fun getAllSubRecipes(): List<SubRecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubRecipe(entity: SubRecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubRecipes(entities: List<SubRecipeEntity>)

    @Query("DELETE FROM sub_recipes WHERE id = :id")
    suspend fun deleteSubRecipeById(id: String)

    @Query("SELECT * FROM menu_dishes ORDER BY name ASC")
    fun observeDishes(): Flow<List<MenuDishEntity>>

    @Query("SELECT * FROM menu_dishes ORDER BY name ASC")
    suspend fun getAllDishes(): List<MenuDishEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDish(entity: MenuDishEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDishes(entities: List<MenuDishEntity>)

    @Query("DELETE FROM menu_dishes WHERE id = :id")
    suspend fun deleteDishById(id: String)

    @Query("SELECT * FROM price_history ORDER BY recordedAtEpochMs DESC LIMIT 100")
    fun observePriceHistory(): Flow<List<PriceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistory(entry: PriceHistoryEntity)

    @Query("DELETE FROM vendor_ingredients")
    suspend fun clearIngredients()

    @Query("DELETE FROM sub_recipes")
    suspend fun clearSubRecipes()

    @Query("DELETE FROM menu_dishes")
    suspend fun clearDishes()

    @Query("DELETE FROM price_history")
    suspend fun clearPriceHistory()
}
