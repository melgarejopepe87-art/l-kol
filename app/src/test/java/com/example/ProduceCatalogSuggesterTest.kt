package com.example

import com.example.data.ProduceCatalogSuggester
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProduceCatalogSuggesterTest {

    @Test
    fun pluLookupDetectsProduceWithSuggestedImage() {
        val banana = ProduceCatalogSuggester.findPluPreset("4011")
        assertNotNull(banana)
        assertEquals("platano", banana?.imageKey)
        assertEquals(ProductCategory.FRUTAS_VERDURAS, banana?.category)
        assertEquals(SaleUnit.KG, banana?.unit)

        val organicBanana = ProduceCatalogSuggester.findPluPreset("94011")
        assertNotNull(organicBanana)
        assertEquals("platano", organicBanana?.imageKey)
    }

    @Test
    fun keywordMatcherSuggestsProduceAndStoreImagesAccurately() {
        assertEquals("tomate", ProduceCatalogSuggester.suggestImageKey("Tomate Saladette", ProductCategory.FRUTAS_VERDURAS))
        assertEquals("aguacate", ProduceCatalogSuggester.suggestImageKey("Aguacate Hass", ProductCategory.FRUTAS_VERDURAS))
        assertEquals("manzana", ProduceCatalogSuggester.suggestImageKey("Manzana Roja", ProductCategory.FRUTAS_VERDURAS))
        assertEquals("limon", ProduceCatalogSuggester.suggestImageKey("Limón con Semilla", ProductCategory.FRUTAS_VERDURAS))
        assertEquals("pina", ProduceCatalogSuggester.suggestImageKey("Piña Miel", ProductCategory.FRUTAS_VERDURAS))
        assertEquals("cilantro", ProduceCatalogSuggester.suggestImageKey("Manojo de Cilantro", ProductCategory.FRUTAS_VERDURAS))
        assertEquals("huevo", ProduceCatalogSuggester.suggestImageKey("Cubeta de huevo", ProductCategory.ALMACEN))
        assertEquals("bebida_fria", ProduceCatalogSuggester.suggestImageKey("Coca-Cola 2L", ProductCategory.COSAS_FRIAS))
        assertEquals("limpieza", ProduceCatalogSuggester.suggestImageKey("Lavandina", ProductCategory.LIMPIEZA))
    }

    @Test
    fun quickProductTemplatesIncludeMainEggWithFivePresentationsAndColdDrinks() {
        val huevo = ProduceCatalogSuggester.quickProductTemplates.firstOrNull { it.id == "q_huevo" }
        assertNotNull(huevo)
        assertEquals("Huevo", huevo?.name)
        assertEquals(SaleUnit.UNID, huevo?.unit)
        assertEquals(300.0, huevo?.defaultStock ?: 0.0, 0.001)
        assertEquals(5, huevo?.defaultPresentations?.size)
        val equivalents = huevo?.defaultPresentations?.map { it.unitsEquivalent }
        assertEquals(listOf(30.0, 15.0, 12.0, 6.0, 1.0), equivalents)

        val names = ProduceCatalogSuggester.quickProductTemplates.map { it.name }
        assertTrue(names.any { it.contains("Coca-Cola") })
        assertTrue(names.any { it.contains("Pepsi") })
    }
}
