package com.example.data

import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import java.text.Normalizer

data class ProduceSuggestionPreset(
    val code: String,
    val name: String,
    val category: ProductCategory,
    val unit: SaleUnit,
    val imageKey: String
)

data class ProduceImageOption(
    val key: String,
    val label: String,
    val category: ProductCategory
)

data class QuickProductTemplate(
    val id: String,
    val name: String,
    val category: ProductCategory,
    val unit: SaleUnit,
    val suggestedImageKey: String,
    val defaultStock: Double = 10.0,
    val defaultMinStock: Double = 2.0,
    val defaultSalePrice: Double = 0.0,
    val defaultCostPrice: Double = 0.0,
    val isCustom: Boolean = false,
    val defaultPresentations: List<ProductPresentation> = emptyList()
)

object ProduceCatalogSuggester {

    val allImageOptions: List<ProduceImageOption> = listOf(
        ProduceImageOption("manzana", "Manzana", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("platano", "Plátano", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("naranja", "Naranja", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("limon", "Limón", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("fresa", "Fresa", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("uva", "Uva", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("sandia", "Sandía", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("pina", "Piña", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("mango", "Mango", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("pera", "Pera", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("kiwi", "Kiwi", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("papaya", "Papaya", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("melon", "Melón", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("tomate", "Tomate", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("aguacate", "Aguacate", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("zanahoria", "Zanahoria", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("papa", "Papa", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("cebolla", "Cebolla", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("lechuga", "Lechuga", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("pimiento", "Pimiento", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("pepino", "Pepino", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("brocoli", "Brócoli", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("ajo", "Ajo", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("maiz", "Elote / Maíz", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("calabaza", "Calabaza", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("chile", "Chile / Ají", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("cilantro", "Cilantro / Hierbas", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("huevo", "Huevos", ProductCategory.ALMACEN),
        ProduceImageOption("bebida_fria", "Bebida fría", ProductCategory.COSAS_FRIAS),
        ProduceImageOption("cocina", "Cocina", ProductCategory.COCINA),
        ProduceImageOption("limpieza", "Limpieza", ProductCategory.LIMPIEZA),
        ProduceImageOption("lacteo", "Lácteo / Pan", ProductCategory.COSAS_FRIAS),
        ProduceImageOption("cat_frutas", "Frutas", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("cat_verduras", "Verduras", ProductCategory.FRUTAS_VERDURAS),
        ProduceImageOption("cat_almacen", "Almacén", ProductCategory.ALMACEN)
    )

    fun defaultEggPresentations(): List<ProductPresentation> = listOf(
        ProductPresentation(
            id = "pres_huevo_cubeta",
            name = "Una cubeta (30 unidades)",
            unitsEquivalent = 30.0,
            salePrice = 0.0,
            isDefault = true
        ),
        ProductPresentation(
            id = "pres_huevo_media_cubeta",
            name = "Media cubeta (15 unidades)",
            unitsEquivalent = 15.0,
            salePrice = 0.0
        ),
        ProductPresentation(
            id = "pres_huevo_docena",
            name = "Una docena (12 unidades)",
            unitsEquivalent = 12.0,
            salePrice = 0.0
        ),
        ProductPresentation(
            id = "pres_huevo_media_docena",
            name = "Media docena (6 unidades)",
            unitsEquivalent = 6.0,
            salePrice = 0.0
        ),
        ProductPresentation(
            id = "pres_huevo_unidad",
            name = "Por unidad",
            unitsEquivalent = 1.0,
            salePrice = 0.0
        )
    )

    val quickProductTemplates: List<QuickProductTemplate> = listOf(
        // BOTÓN PRINCIPAL: HUEVO (stock base en unidades + 5 presentaciones compartidas)
        QuickProductTemplate(
            id = "q_huevo",
            name = "Huevo",
            category = ProductCategory.ALMACEN,
            unit = SaleUnit.UNID,
            suggestedImageKey = "huevo",
            defaultStock = 300.0,
            defaultMinStock = 30.0,
            defaultPresentations = defaultEggPresentations()
        ),

        // BEBIDAS / COSAS FRÍAS
        QuickProductTemplate("q_coca_2l", "Coca-Cola 2L", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 12.0, 4.0),
        QuickProductTemplate("q_coca_500", "Coca-Cola 500 ml", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 24.0, 6.0),
        QuickProductTemplate("q_pepsi_2l", "Pepsi 2L", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 12.0, 4.0),
        QuickProductTemplate("q_pepsi_500", "Pepsi 500 ml", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 24.0, 6.0),
        QuickProductTemplate("q_agua_500", "Agua fría 500 ml", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 24.0, 6.0),
        QuickProductTemplate("q_agua_2l", "Agua fría 2L", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 12.0, 4.0),
        QuickProductTemplate("q_jugo_1l", "Jugo 1L", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 12.0, 3.0),
        QuickProductTemplate("q_gaseosa_15l", "Gaseosa 1.5L", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 12.0, 4.0),
        QuickProductTemplate("q_gaseosa_lata", "Gaseosa lata 355 ml", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "bebida_fria", 24.0, 6.0),
        QuickProductTemplate("q_leche_fria", "Leche fría 1L", ProductCategory.COSAS_FRIAS, SaleUnit.LITER, "lacteo", 12.0, 4.0),
        QuickProductTemplate("q_yogurt", "Yogurt frío", ProductCategory.COSAS_FRIAS, SaleUnit.UNID, "lacteo", 10.0, 3.0),

        // ALMACÉN
        QuickProductTemplate("q_arroz", "Arroz 1 kg", ProductCategory.ALMACEN, SaleUnit.PACK, "cat_almacen", 20.0, 5.0),
        QuickProductTemplate("q_fideos", "Fideos 500 g", ProductCategory.ALMACEN, SaleUnit.PACK, "cat_almacen", 20.0, 5.0),
        QuickProductTemplate("q_aceite", "Aceite 900 ml", ProductCategory.ALMACEN, SaleUnit.UNID, "cocina", 12.0, 3.0),
        QuickProductTemplate("q_azucar", "Azúcar 1 kg", ProductCategory.ALMACEN, SaleUnit.PACK, "cat_almacen", 15.0, 4.0),
        QuickProductTemplate("q_sal", "Sal 500 g", ProductCategory.ALMACEN, SaleUnit.PACK, "cat_almacen", 15.0, 3.0),
        QuickProductTemplate("q_harina", "Harina 1 kg", ProductCategory.ALMACEN, SaleUnit.PACK, "cat_almacen", 15.0, 4.0),
        QuickProductTemplate("q_leche_larga", "Leche 1L", ProductCategory.ALMACEN, SaleUnit.LITER, "lacteo", 12.0, 4.0),
        QuickProductTemplate("q_yerba", "Yerba 500 g", ProductCategory.ALMACEN, SaleUnit.PACK, "cat_almacen", 15.0, 4.0),

        // FRUTAS Y VERDURAS
        QuickProductTemplate("q_tomate", "Tomate", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "tomate", 15.0, 3.0),
        QuickProductTemplate("q_cebolla", "Cebolla", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "cebolla", 20.0, 4.0),
        QuickProductTemplate("q_papa", "Papa", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "papa", 25.0, 5.0),
        QuickProductTemplate("q_zanahoria", "Zanahoria", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "zanahoria", 15.0, 3.0),
        QuickProductTemplate("q_banana", "Banana", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "platano", 15.0, 3.0),
        QuickProductTemplate("q_manzana", "Manzana", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "manzana", 12.0, 3.0),
        QuickProductTemplate("q_naranja", "Naranja", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "naranja", 15.0, 3.0),
        QuickProductTemplate("q_lechuga", "Lechuga", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "lechuga", 12.0, 3.0),

        // PRODUCTOS DE LIMPIEZA
        QuickProductTemplate("q_detergente", "Detergente", ProductCategory.LIMPIEZA, SaleUnit.UNID, "limpieza", 12.0, 3.0),
        QuickProductTemplate("q_lavandina", "Lavandina 1L", ProductCategory.LIMPIEZA, SaleUnit.LITER, "limpieza", 12.0, 3.0),
        QuickProductTemplate("q_jabon", "Jabón", ProductCategory.LIMPIEZA, SaleUnit.PACK, "limpieza", 12.0, 3.0),
        QuickProductTemplate("q_suavizante", "Suavizante", ProductCategory.LIMPIEZA, SaleUnit.UNID, "limpieza", 10.0, 2.0),
        QuickProductTemplate("q_desinfectante", "Desinfectante", ProductCategory.LIMPIEZA, SaleUnit.UNID, "limpieza", 10.0, 3.0),

        // PRODUCTOS DE COCINA
        QuickProductTemplate("q_condimentos", "Condimentos", ProductCategory.COCINA, SaleUnit.PACK, "cocina", 15.0, 3.0),
        QuickProductTemplate("q_especias", "Especias", ProductCategory.COCINA, SaleUnit.PACK, "cocina", 15.0, 3.0),
        QuickProductTemplate("q_uso_diario", "Caldo / Uso diario", ProductCategory.COCINA, SaleUnit.UNID, "cocina", 15.0, 3.0)
    )

    private val pluPresets: Map<String, ProduceSuggestionPreset> = listOf(
        ProduceSuggestionPreset("4011", "Plátano Cavendish", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "platano"),
        ProduceSuggestionPreset("4012", "Naranja Valencia", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "naranja"),
        ProduceSuggestionPreset("4016", "Manzana Red Delicious", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "manzana"),
        ProduceSuggestionPreset("4017", "Manzana Verde Granny Smith", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "manzana"),
        ProduceSuggestionPreset("4020", "Manzana Golden", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "manzana"),
        ProduceSuggestionPreset("4022", "Uva Verde sin Semilla", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "uva"),
        ProduceSuggestionPreset("4023", "Uva Roja sin Semilla", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "uva"),
        ProduceSuggestionPreset("4029", "Piña Miel", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "pina"),
        ProduceSuggestionPreset("4030", "Kiwi Fresco", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "kiwi"),
        ProduceSuggestionPreset("4032", "Sandía Roja", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "sandia"),
        ProduceSuggestionPreset("4038", "Fresa Fresca", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "fresa"),
        ProduceSuggestionPreset("4044", "Durazno Amarillo", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "mango"),
        ProduceSuggestionPreset("4046", "Aguacate Hass", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "aguacate"),
        ProduceSuggestionPreset("4048", "Limón Verde", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "limon"),
        ProduceSuggestionPreset("4050", "Melón Cantalupo", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "melon"),
        ProduceSuggestionPreset("4053", "Limón Amarillo", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "limon"),
        ProduceSuggestionPreset("4061", "Lechuga Romana", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "lechuga"),
        ProduceSuggestionPreset("4062", "Pepino Verde", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "pepino"),
        ProduceSuggestionPreset("4065", "Pimiento Verde", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "pimiento"),
        ProduceSuggestionPreset("4067", "Calabacita Italiana", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "calabaza"),
        ProduceSuggestionPreset("4072", "Papa Blanca", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "papa"),
        ProduceSuggestionPreset("4078", "Elote Dulce", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "maiz"),
        ProduceSuggestionPreset("4082", "Cebolla Morada", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "cebolla"),
        ProduceSuggestionPreset("4087", "Tomate Saladette / Roma", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "tomate"),
        ProduceSuggestionPreset("4093", "Cebolla Blanca", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "cebolla"),
        ProduceSuggestionPreset("4131", "Manzana Fuji", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "manzana"),
        ProduceSuggestionPreset("4135", "Manzana Gala", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "manzana"),
        ProduceSuggestionPreset("4225", "Aguacate Hass Grande", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "aguacate"),
        ProduceSuggestionPreset("4394", "Papaya Maradol", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "papaya"),
        ProduceSuggestionPreset("4409", "Pera Anjou", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "pera"),
        ProduceSuggestionPreset("4562", "Zanahoria Fresca", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "zanahoria"),
        ProduceSuggestionPreset("4608", "Ajo Blanco", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "ajo"),
        ProduceSuggestionPreset("4664", "Tomate Bola", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "tomate"),
        ProduceSuggestionPreset("4688", "Pimiento Rojo", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "pimiento"),
        ProduceSuggestionPreset("4693", "Chile Jalapeño", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "chile"),
        ProduceSuggestionPreset("4889", "Cilantro Fresco", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "cilantro"),
        ProduceSuggestionPreset("4901", "Perejil Fresco", ProductCategory.FRUTAS_VERDURAS, SaleUnit.UNID, "cilantro"),
        ProduceSuggestionPreset("4959", "Mango Ataulfo", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "mango"),
        ProduceSuggestionPreset("3082", "Brócoli Fresco", ProductCategory.FRUTAS_VERDURAS, SaleUnit.KG, "brocoli")
    ).associateBy { it.code }

    val quickSamplePluCodes: List<ProduceSuggestionPreset> = listOf(
        pluPresets.getValue("4011"),
        pluPresets.getValue("4046"),
        pluPresets.getValue("4087"),
        pluPresets.getValue("4131"),
        pluPresets.getValue("4562"),
        pluPresets.getValue("4048")
    )

    fun findPluPreset(barcode: String): ProduceSuggestionPreset? {
        val cleaned = barcode.trim()
        if (cleaned in pluPresets) return pluPresets[cleaned]
        if (cleaned.length == 5 && cleaned.startsWith("9")) {
            val base = cleaned.drop(1)
            pluPresets[base]?.let {
                return it.copy(code = cleaned, name = "${it.name} Orgánico")
            }
        }
        return null
    }

    private val keywordMap: List<Pair<List<String>, Pair<String, ProductCategory>>> = listOf(
        listOf("manzana", "apple", "fuji", "gala", "granny") to ("manzana" to ProductCategory.FRUTAS_VERDURAS),
        listOf("platano", "banana", "banano", "guineo", "macho") to ("platano" to ProductCategory.FRUTAS_VERDURAS),
        listOf("naranja", "orange", "mandarina", "toronja") to ("naranja" to ProductCategory.FRUTAS_VERDURAS),
        listOf("limon", "lima", "lemon", "lime") to ("limon" to ProductCategory.FRUTAS_VERDURAS),
        listOf("fresa", "strawberry", "frambuesa", "mora", "berry", "arandano") to ("fresa" to ProductCategory.FRUTAS_VERDURAS),
        listOf("uva", "grape") to ("uva" to ProductCategory.FRUTAS_VERDURAS),
        listOf("sandia", "watermelon") to ("sandia" to ProductCategory.FRUTAS_VERDURAS),
        listOf("pina", "pineapple", "ananas") to ("pina" to ProductCategory.FRUTAS_VERDURAS),
        listOf("mango", "durazno", "melocoton", "peach") to ("mango" to ProductCategory.FRUTAS_VERDURAS),
        listOf("pera", "pear") to ("pera" to ProductCategory.FRUTAS_VERDURAS),
        listOf("kiwi") to ("kiwi" to ProductCategory.FRUTAS_VERDURAS),
        listOf("papaya") to ("papaya" to ProductCategory.FRUTAS_VERDURAS),
        listOf("melon") to ("melon" to ProductCategory.FRUTAS_VERDURAS),
        listOf("tomate", "jitomate", "tomato") to ("tomate" to ProductCategory.FRUTAS_VERDURAS),
        listOf("aguacate", "palta", "avocado") to ("aguacate" to ProductCategory.FRUTAS_VERDURAS),
        listOf("zanahoria", "carrot") to ("zanahoria" to ProductCategory.FRUTAS_VERDURAS),
        listOf("papa", "patata", "potato", "camote") to ("papa" to ProductCategory.FRUTAS_VERDURAS),
        listOf("cebolla", "cebollin", "onion") to ("cebolla" to ProductCategory.FRUTAS_VERDURAS),
        listOf("lechuga", "espinaca", "acelga", "col", "repollo", "lettuce", "kale") to ("lechuga" to ProductCategory.FRUTAS_VERDURAS),
        listOf("pimiento", "morron", "pepper", "bell") to ("pimiento" to ProductCategory.FRUTAS_VERDURAS),
        listOf("pepino", "cucumber") to ("pepino" to ProductCategory.FRUTAS_VERDURAS),
        listOf("brocoli", "broccoli", "coliflor") to ("brocoli" to ProductCategory.FRUTAS_VERDURAS),
        listOf("ajo", "garlic") to ("ajo" to ProductCategory.FRUTAS_VERDURAS),
        listOf("elote", "maiz", "choclo", "corn") to ("maiz" to ProductCategory.FRUTAS_VERDURAS),
        listOf("calabaza", "calabacin", "calabacita", "zucchini", "zapallo") to ("calabaza" to ProductCategory.FRUTAS_VERDURAS),
        listOf("chile", "aji", "jalapeno", "serrano", "habanero", "chili") to ("chile" to ProductCategory.FRUTAS_VERDURAS),
        listOf("cilantro", "perejil", "epazote", "albahaca", "hierbabuena", "menta", "romero", "hierba") to ("cilantro" to ProductCategory.FRUTAS_VERDURAS),
        listOf("huevo", "huevos", "cubeta", "docena") to ("huevo" to ProductCategory.ALMACEN),
        listOf("coca", "pepsi", "sprite", "fanta", "gaseosa", "refresco", "soda", "jugo", "agua", "cerveza", "helado", "hielo") to ("bebida_fria" to ProductCategory.COSAS_FRIAS),
        listOf("yogurt", "queso", "manteca", "mantequilla") to ("lacteo" to ProductCategory.COSAS_FRIAS),
        listOf("condimento", "especia", "oregano", "pimienta", "comino", "caldo", "salsa", "vinagre", "sarten", "olla") to ("cocina" to ProductCategory.COCINA),
        listOf("detergente", "lavandina", "cloro", "jabon", "limpiador", "esponja", "suavizante", "desinfectante", "escoba", "trapo") to ("limpieza" to ProductCategory.LIMPIEZA),
        listOf("aceite", "arroz", "fideo", "pasta", "sal", "harina", "azucar", "yerba", "cafe", "galletita", "pan", "leche", "te") to ("cat_almacen" to ProductCategory.ALMACEN)
    )

    fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    private fun matchesKeyword(normalizedText: String, keyword: String): Boolean {
        return if (keyword.length <= 4) {
            Regex("\\b${Regex.escape(keyword)}(s|es)?\\b").containsMatchIn(normalizedText)
        } else {
            normalizedText.contains(keyword)
        }
    }

    fun suggestImageKey(name: String, category: ProductCategory): String {
        val normalized = normalizeText(name)
        for ((keywords, pair) in keywordMap) {
            if (keywords.any { matchesKeyword(normalized, it) }) {
                return pair.first
            }
        }
        return defaultKeyForCategory(category)
    }

    fun suggestCategory(name: String, categoryTags: List<String>? = null): ProductCategory {
        val normalized = normalizeText(name)
        for ((keywords, pair) in keywordMap) {
            if (keywords.any { matchesKeyword(normalized, it) }) {
                return pair.second
            }
        }
        val tagsText = categoryTags?.joinToString(" ")?.lowercase().orEmpty()
        return when {
            tagsText.contains("fruit") || tagsText.contains("fruta") ||
                tagsText.contains("vegetable") || tagsText.contains("verdura") ||
                tagsText.contains("herb") || tagsText.contains("hierba") -> ProductCategory.FRUTAS_VERDURAS
            tagsText.contains("beverage") || tagsText.contains("soda") ||
                tagsText.contains("drink") || tagsText.contains("dairy") ||
                tagsText.contains("bebida") -> ProductCategory.COSAS_FRIAS
            tagsText.contains("clean") || tagsText.contains("limpieza") -> ProductCategory.LIMPIEZA
            tagsText.contains("spice") || tagsText.contains("condiment") ||
                tagsText.contains("sauce") -> ProductCategory.COCINA
            else -> ProductCategory.ALMACEN
        }
    }

    fun suggestUnit(name: String, category: ProductCategory): SaleUnit {
        val normalized = normalizeText(name)
        return when {
            normalized.contains("docena") -> if (normalized.contains("media")) SaleUnit.MEDIA_DOCENA else SaleUnit.DOCENA
            normalized.contains("cilantro") || normalized.contains("perejil") ||
                normalized.contains("lechuga") || normalized.contains("pina") ||
                normalized.contains("melon") || normalized.contains("elote") ||
                normalized.contains("huevo") || normalized.contains("cubeta") ||
                category != ProductCategory.FRUTAS_VERDURAS -> SaleUnit.UNID
            else -> SaleUnit.KG
        }
    }

    fun defaultKeyForCategory(category: ProductCategory): String = when (category) {
        ProductCategory.FRUTAS_VERDURAS -> "cat_frutas"
        ProductCategory.ALMACEN -> "cat_almacen"
        ProductCategory.COCINA -> "cocina"
        ProductCategory.LIMPIEZA -> "limpieza"
        ProductCategory.COSAS_FRIAS -> "bebida_fria"
    }
}
