package com.northfield.platemargin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        IngredientEntity::class,
        SubRecipeEntity::class,
        MenuDishEntity::class,
        PriceHistoryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(RoomConverters::class)
abstract class PlateMarginDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun recipeDao(): RecipeDao

    companion object {
        fun build(context: Context): PlateMarginDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PlateMarginDatabase::class.java,
                "plate_margin.db",
            ).build()
        }
    }
}
