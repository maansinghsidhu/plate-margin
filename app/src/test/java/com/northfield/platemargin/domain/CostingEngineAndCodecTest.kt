package com.northfield.platemargin.domain

import com.northfield.platemargin.data.local.SeedKitchenCatalog
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.engine.CostingEngine
import com.northfield.platemargin.domain.model.ComponentTargetType
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.QuadrantClass
import com.northfield.platemargin.domain.model.RecipeComponent
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CostingEngineAndCodecTest {

    @Test
    fun `ap to ep yield conversion inflates raw cost accurately`() {
        val chuck = VendorIngredient(
            id = "ing_chuck",
            name = "Beef Chuck",
            category = "Protein",
            vendorName = "Heritage",
            packSize = 5.0,
            purchaseUnit = PurchaseUnit.KG,
            packPriceCents = 5000L,
            yieldPercent = 80.0,
        )
        // AP cost = 5000 / 5000g = 1.0 cent/g; EP cost = 1.0 / 0.80 = 1.25 cents/g
        val epPerGram = CostingEngine.computeEdiblePortionCostPerBaseUnitCents(chuck)
        assertEquals(1.25, epPerGram, 0.0001)

        val dish = MenuDish(
            id = "d1",
            name = "Steak",
            menuCategory = "Mains",
            menuPriceCents = 2000L,
            qFactorPercent = 0.0,
            laborMinutes = 0,
            overheadPercent = 0.0,
            components = listOf(
                RecipeComponent("c1", ComponentTargetType.INGREDIENT, "ing_chuck", 200.0, PurchaseUnit.G),
            ),
        )
        val summary = CostingEngine.analyzeSingleDish(dish, emptyList(), listOf(chuck))
        assertEquals(250L, summary.totalPlateCostCents)
        assertEquals(250.0, summary.rootTree.children.first().apQuantity, 0.01)
    }

    @Test
    fun `nested subrecipe cycle is detected safely without stack overflow`() {
        val subA = SubRecipe(
            id = "sub_a",
            name = "Sauce A",
            prepCategory = "Sauces",
            yieldQuantity = 1.0,
            yieldUnit = PurchaseUnit.L,
            components = listOf(
                RecipeComponent("c1", ComponentTargetType.SUB_RECIPE, "sub_b", 200.0, PurchaseUnit.ML),
            ),
        )
        val subB = SubRecipe(
            id = "sub_b",
            name = "Sauce B",
            prepCategory = "Sauces",
            yieldQuantity = 1.0,
            yieldUnit = PurchaseUnit.L,
            components = listOf(
                RecipeComponent("c2", ComponentTargetType.SUB_RECIPE, "sub_a", 200.0, PurchaseUnit.ML),
            ),
        )
        val dish = MenuDish(
            id = "d_cycle",
            name = "Cycle Dish",
            menuCategory = "Mains",
            menuPriceCents = 1800L,
            components = listOf(
                RecipeComponent("c3", ComponentTargetType.SUB_RECIPE, "sub_a", 100.0, PurchaseUnit.ML),
            ),
        )

        val summary = CostingEngine.analyzeSingleDish(dish, listOf(subA, subB), emptyList())
        assertTrue(summary.hasCycleWarning)
    }

    @Test
    fun `kasavana smith classifies stars plowhorses puzzles and dogs`() {
        val analysis = CostingEngine.analyzeMenu(
            dishes = SeedKitchenCatalog.dishes,
            subRecipes = SeedKitchenCatalog.subRecipes,
            ingredients = SeedKitchenCatalog.ingredients,
        )
        assertEquals(5, analysis.summaries.size)
        assertTrue(analysis.summaries.any { it.quadrant == QuadrantClass.STAR })
        assertTrue(analysis.summaries.any { it.quadrant == QuadrantClass.DOG || it.quadrant == QuadrantClass.PUZZLE })
    }

    @Test
    fun `suggested price calculator matches target food cost percentage`() {
        val suggested = CostingEngine.computeSuggestedPriceCents(
            totalPlateCostCents = 700L,
            targetFoodCostPercent = 28.0,
        )
        assertEquals(2500L, suggested)
    }

    @Test
    fun `csv formula injection cells are neutralized cleanly`() {
        assertEquals("\"'=CMD('calc')\"", CsvAndReportCodec.sanitizeCsvCell("=CMD('calc')"))
        assertEquals("\"'+12.00\"", CsvAndReportCodec.sanitizeCsvCell("+12.00"))
        assertEquals("\"'-4.5\"", CsvAndReportCodec.sanitizeCsvCell("-4.5"))
        assertEquals("\"'@SUM(A1:A2)\"", CsvAndReportCodec.sanitizeCsvCell("@SUM(A1:A2)"))
        assertEquals("\"'\tbad\"", CsvAndReportCodec.sanitizeCsvCell("\tbad"))
        assertEquals("Normal Dish", CsvAndReportCodec.sanitizeCsvCell("Normal Dish"))
    }

    @Test
    fun `csv vendor import rejects oversized payload and parses valid rows`() {
        val huge = "a".repeat(2 * 1024 * 1024 + 50)
        assertTrue(CsvAndReportCodec.parseVendorCsv(huge).isFailure)

        val valid = """
            Ingredient,Category,Vendor,PackSize,Unit,Price,Yield
            Dry-Aged Beef Chuck,Protein,Heritage Meats,5.0,kg,79.50,82
            Cultured Normandy Butter,Dairy,Cremerie,2.5,kg,35.00,96
        """.trimIndent()
        val parsed = CsvAndReportCodec.parseVendorCsv(valid)
        assertTrue(parsed.isSuccess)
        val rows = parsed.getOrThrow()
        assertEquals(2, rows.size)
        assertEquals(7950L, rows[0].packPriceCents)
        assertFalse(rows[0].ingredientName.isBlank())
    }
}
