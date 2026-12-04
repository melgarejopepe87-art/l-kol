package com.example.data

import com.example.model.ProductCategory
import com.example.model.SaleUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

class WebProductImageSearchService(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    suspend fun lookupBarcodeMultiSource(barcode: String): Result<ProductCatalogCandidate?> = coroutineScope {
        val clean = barcode.trim()
        if (clean.isEmpty()) return@coroutineScope Result.success(null)

        val upcDeferred = async { runCatching { queryUpcItemDb(clean) } }
        val openBeautyDeferred = async { runCatching { queryOpenBeautyFactsByBarcode(clean) } }
        val mercadoDeferred = async { runCatching { queryMercadoLibre(clean, fallbackBarcode = clean).firstOrNull() } }

        val upcRes = upcDeferred.await()
        val obfRes = openBeautyDeferred.await()
        val mlRes = mercadoDeferred.await()

        upcRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        obfRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        mlRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }

        val bestStructured = listOfNotNull(
            upcRes.getOrNull(),
            obfRes.getOrNull(),
            mlRes.getOrNull()
        ).firstOrNull()

        if (bestStructured != null) {
            if (bestStructured.imageUrl.isNullOrBlank()) {
                val webImg = searchImagesByQuery(bestStructured.name).getOrNull()
                    ?.firstOrNull { !it.imageUrl.isNullOrBlank() }
                    ?.imageUrl
                if (!webImg.isNullOrBlank()) {
                    return@coroutineScope Result.success(bestStructured.copy(imageUrl = webImg))
                }
            }
            return@coroutineScope Result.success(bestStructured)
        }

        // Fallback: general web/Google/Bing/DuckDuckGo image search by barcode digits
        val barcodeImages = searchWebImagesOnly(query = clean, fallbackBarcode = clean)
        val firstWeb = barcodeImages.getOrNull()?.firstOrNull()
        if (firstWeb != null) {
            return@coroutineScope Result.success(firstWeb)
        }

        if (upcRes.isFailure && obfRes.isFailure && mlRes.isFailure && barcodeImages.isFailure) {
            return@coroutineScope Result.failure(
                upcRes.exceptionOrNull()
                    ?: barcodeImages.exceptionOrNull()
                    ?: IllegalStateException("Sin conexión al catálogo web")
            )
        }

        Result.success(null)
    }

    suspend fun searchImagesByQuery(query: String): Result<List<ProductCatalogCandidate>> = coroutineScope {
        val clean = query.trim()
        if (clean.length < 2) return@coroutineScope Result.success(emptyList())

        val mlDeferred = async { runCatching { queryMercadoLibre(clean) } }
        val googleDeferred = async { runCatching { queryGoogleImages(clean) } }
        val bingDeferred = async { runCatching { queryBingImages(clean) } }
        val ddgDeferred = async { runCatching { queryDuckDuckGoImages(clean) } }
        val wikiDeferred = async { runCatching { queryWikipediaImages(clean) } }

        val results = listOf(
            mlDeferred.await(),
            googleDeferred.await(),
            bingDeferred.await(),
            ddgDeferred.await(),
            wikiDeferred.await()
        )
        results.forEach { res ->
            res.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        }

        if (results.all { it.isFailure }) {
            val err = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                ?: IllegalStateException("Error al consultar buscadores web")
            return@coroutineScope Result.failure(err)
        }

        val merged = buildList {
            results.forEach { res -> addAll(res.getOrDefault(emptyList())) }
        }
        Result.success(dedupeAndFilterCandidates(merged))
    }

    private suspend fun searchWebImagesOnly(
        query: String,
        fallbackBarcode: String = ""
    ): Result<List<ProductCatalogCandidate>> = coroutineScope {
        val googleDeferred = async { runCatching { queryGoogleImages(query, fallbackBarcode) } }
        val bingDeferred = async { runCatching { queryBingImages(query, fallbackBarcode) } }
        val ddgDeferred = async { runCatching { queryDuckDuckGoImages(query, fallbackBarcode) } }

        val results = listOf(googleDeferred.await(), bingDeferred.await(), ddgDeferred.await())
        results.forEach { res ->
            res.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        }

        if (results.all { it.isFailure }) {
            return@coroutineScope Result.failure(
                results.firstNotNullOfOrNull { it.exceptionOrNull() } ?: IllegalStateException("Sin conexión")
            )
        }

        val merged = buildList {
            results.forEach { res -> addAll(res.getOrDefault(emptyList())) }
        }
        Result.success(dedupeAndFilterCandidates(merged))
    }

    private suspend fun queryUpcItemDb(barcode: String): ProductCatalogCandidate? {
        val encoded = encode(barcode)
        val body = fetchString("https://api.upcitemdb.com/prod/trial/lookup?upc=$encoded") ?: return null
        return parseUpcItemDbJson(body, barcode)
    }

    private suspend fun queryOpenBeautyFactsByBarcode(barcode: String): ProductCatalogCandidate? {
        val encoded = encode(barcode)
        val url = "https://world.openbeautyfacts.org/api/v2/product/$encoded.json?fields=code,product_name,product_name_es,brands,categories_tags,image_front_url,image_url"
        val body = fetchString(url) ?: return null
        return parseOpenBeautyJson(body, barcode)
    }

    private suspend fun queryMercadoLibre(
        query: String,
        fallbackBarcode: String = ""
    ): List<ProductCatalogCandidate> {
        val encoded = encode(query)
        val body = fetchString("https://api.mercadolibre.com/sites/MLA/search?q=$encoded&limit=6")
            ?: return emptyList()
        return parseMercadoLibreJson(body, fallbackBarcode)
    }

    private suspend fun queryGoogleImages(
        query: String,
        fallbackBarcode: String = ""
    ): List<ProductCatalogCandidate> {
        val encoded = encode(query)
        val url = "https://www.google.com/search?tbm=isch&udm=2&hl=es&safe=active&q=$encoded"
        val html = fetchString(url) ?: return emptyList()
        return parseGoogleImagesHtml(html, query, fallbackBarcode)
    }

    private suspend fun queryBingImages(
        query: String,
        fallbackBarcode: String = ""
    ): List<ProductCatalogCandidate> {
        val encoded = encode(query)
        val url = "https://www.bing.com/images/search?q=$encoded&first=1&safeSearch=Moderate"
        val html = fetchString(url) ?: return emptyList()
        return parseBingImagesHtml(html, query, fallbackBarcode)
    }

    private suspend fun queryDuckDuckGoImages(
        query: String,
        fallbackBarcode: String = ""
    ): List<ProductCatalogCandidate> {
        val encoded = encode(query)
        val landing = fetchString("https://duckduckgo.com/?q=$encoded&iax=images&ia=images") ?: return emptyList()
        val vqd = extractDdgVqd(landing) ?: return emptyList()
        val jsonUrl = "https://duckduckgo.com/i.js?l=es-ar&o=json&q=$encoded&vqd=${encode(vqd)}&f=,,,,,&p=1"
        val body = fetchString(jsonUrl, referer = "https://duckduckgo.com/") ?: return emptyList()
        return parseDuckDuckGoImagesJson(body, query, fallbackBarcode)
    }

    private suspend fun queryWikipediaImages(query: String): List<ProductCatalogCandidate> {
        val encoded = encode(query)
        val url = "https://es.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=4&prop=pageimages&pithumbsize=500&format=json&origin=*"
        val body = fetchString(url) ?: return emptyList()
        return parseWikipediaImagesJson(body)
    }

    private suspend fun fetchString(url: String, referer: String? = null): String? = withContext(Dispatchers.IO) {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_USER_AGENT)
            .header("Accept", "application/json,text/html,application/xhtml+xml,*/*;q=0.8")
            .header("Accept-Language", "es-PY,es-419;q=0.9,es;q=0.8,en;q=0.6")
        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
        }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            resp.body?.string()?.take(500_000)
        }
    }

    companion object {
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        internal fun encode(value: String): String =
            URLEncoder.encode(value.trim(), "UTF-8")

        internal fun sanitizeHttpsImageUrl(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            var cleaned = raw.trim()
                .replace("\\u003d", "=", ignoreCase = true)
                .replace("\\u0026", "&", ignoreCase = true)
                .replace("\\/", "/")
                .replace("&amp;", "&")
            if (cleaned.startsWith("//")) {
                cleaned = "https:$cleaned"
            } else if (cleaned.startsWith("http://", ignoreCase = true)) {
                cleaned = "https://" + cleaned.substring(7)
            }
            if (!cleaned.startsWith("https://", ignoreCase = true)) return null
            if (cleaned.length > 1000) return null

            val lower = cleaned.lowercase(Locale.US)
            val blockedTokens = listOf(
                ".svg", "favicon", "google.com/images/branding", "gstatic.com/images/branding",
                "bing.com/sa/", "bing.com/rp/", "spacer.gif", "blank.gif", "1x1", "/pixel"
            )
            if (blockedTokens.any { it in lower }) return null
            return cleaned
        }

        internal fun buildCandidate(
            title: String,
            barcode: String = "",
            imageUrl: String?,
            sourceLabel: String
        ): ProductCatalogCandidate {
            val cleanTitle = title.trim().ifBlank {
                if (barcode.isNotBlank()) "Producto $barcode" else "Producto"
            }.take(80)
            val category = ProduceCatalogSuggester.suggestCategory(cleanTitle)
            val unit = ProduceCatalogSuggester.suggestUnit(cleanTitle, category)
            val key = ProduceCatalogSuggester.suggestImageKey(cleanTitle, category)
            return ProductCatalogCandidate(
                name = cleanTitle,
                barcode = barcode.trim(),
                category = category,
                unit = unit,
                suggestedImageKey = key,
                imageUrl = imageUrl,
                sourceLabel = sourceLabel
            )
        }

        internal fun parseUpcItemDbJson(jsonBody: String, fallbackBarcode: String): ProductCatalogCandidate? {
            return runCatching {
                val root = JSONObject(jsonBody)
                val items = root.optJSONArray("items") ?: return null
                if (items.length() == 0) return null
                val first = items.optJSONObject(0) ?: return null
                val title = first.optString("title").trim().takeIf { it.isNotBlank() } ?: return null
                val brand = first.optString("brand").trim().takeIf { it.isNotBlank() }
                val fullName = if (brand != null && !title.contains(brand, ignoreCase = true)) {
                    "$title ($brand)"
                } else {
                    title
                }
                val imagesArr = first.optJSONArray("images")
                var imageUrl: String? = null
                if (imagesArr != null) {
                    for (i in 0 until imagesArr.length()) {
                        val candidate = sanitizeHttpsImageUrl(imagesArr.optString(i))
                        if (candidate != null) {
                            imageUrl = candidate
                            break
                        }
                    }
                }
                val code = first.optString("ean").ifBlank {
                    first.optString("upc").ifBlank { fallbackBarcode }
                }
                buildCandidate(
                    title = fullName,
                    barcode = code,
                    imageUrl = imageUrl,
                    sourceLabel = "Catálogo UPCitemdb"
                )
            }.getOrNull()
        }

        internal fun parseOpenBeautyJson(jsonBody: String, fallbackBarcode: String): ProductCatalogCandidate? {
            return runCatching {
                val root = JSONObject(jsonBody)
                if (root.optInt("status", 0) != 1) return null
                val prod = root.optJSONObject("product") ?: return null
                val rawName = prod.optString("product_name_es").takeIf { it.isNotBlank() }
                    ?: prod.optString("product_name").takeIf { it.isNotBlank() }
                    ?: return null
                val brand = prod.optString("brands").substringBefore(",").trim().takeIf { it.isNotBlank() }
                val fullName = if (brand != null && !rawName.contains(brand, ignoreCase = true)) {
                    "$rawName ($brand)"
                } else {
                    rawName
                }
                val img = sanitizeHttpsImageUrl(prod.optString("image_front_url"))
                    ?: sanitizeHttpsImageUrl(prod.optString("image_url"))
                buildCandidate(
                    title = fullName,
                    barcode = prod.optString("code").ifBlank { fallbackBarcode },
                    imageUrl = img,
                    sourceLabel = "Open Beauty Facts"
                )
            }.getOrNull()
        }

        internal fun parseMercadoLibreJson(
            jsonBody: String,
            fallbackBarcode: String = ""
        ): List<ProductCatalogCandidate> {
            return runCatching {
                val root = JSONObject(jsonBody)
                val arr = root.optJSONArray("results") ?: return emptyList()
                buildList {
                    for (i in 0 until minOf(arr.length(), 6)) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title").trim()
                        if (title.isBlank()) continue
                        val rawThumb = obj.optString("thumbnail")
                            .replace("-I.", "-O.")
                            .replace("-S.", "-O.")
                        val img = sanitizeHttpsImageUrl(rawThumb) ?: continue
                        add(
                            buildCandidate(
                                title = title,
                                barcode = fallbackBarcode,
                                imageUrl = img,
                                sourceLabel = "Web MercadoLibre"
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun parseGoogleImagesHtml(
            html: String,
            query: String,
            fallbackBarcode: String = ""
        ): List<ProductCatalogCandidate> {
            val foundUrls = linkedSetOf<String>()

            // 1. High-res embedded JSON image arrays or "ou":"https://..." patterns
            val highResRegex = Regex("""(?:["']ou["']\s*:\s*["']|\[\s*["'])(https?://[^"'\s<>\\]+\.(?:jpg|jpeg|png|webp)(?:\?[^"'\s<>\\]*)?)["']""", RegexOption.IGNORE_CASE)
            highResRegex.findAll(html).forEach { match ->
                sanitizeHttpsImageUrl(match.groupValues.getOrNull(1))?.let { url ->
                    if (!url.contains("gstatic.com/images") && !url.contains("google.com")) {
                        foundUrls += url
                    }
                }
            }

            // 2. Reliable Google encrypted-tbn0 thumbnails
            val thumbRegex = Regex("""https://encrypted-tbn0\.gstatic\.com/images\?q=tbn:[^"'\s<>\\]+""")
            thumbRegex.findAll(html).forEach { match ->
                sanitizeHttpsImageUrl(match.value)?.let { foundUrls += it }
            }

            return foundUrls.take(5).mapIndexed { idx, url ->
                val cleanTitle = if (fallbackBarcode.isNotBlank() && query == fallbackBarcode) {
                    "Resultado Google #${idx + 1} ($fallbackBarcode)"
                } else {
                    query.trim()
                }
                buildCandidate(
                    title = cleanTitle,
                    barcode = fallbackBarcode,
                    imageUrl = url,
                    sourceLabel = "Google Imágenes"
                )
            }
        }

        internal fun parseBingImagesHtml(
            html: String,
            query: String,
            fallbackBarcode: String = ""
        ): List<ProductCatalogCandidate> {
            val list = mutableListOf<ProductCatalogCandidate>()
            // Bing encodes JSON objects inside m="{...murl:...,turl:...}" (HTML entity encoded)
            val murlRegex = Regex("""(?:&quot;|")murl(?:&quot;|")\s*:\s*(?:&quot;|")(https?://[^&"]+)""")
            val turlRegex = Regex("""(?:&quot;|")turl(?:&quot;|")\s*:\s*(?:&quot;|")(https?://[^&"]+)""")

            val murls = murlRegex.findAll(html)
                .mapNotNull { sanitizeHttpsImageUrl(it.groupValues.getOrNull(1)) }
                .distinct()
                .take(4)
                .toList()
            val turls = turlRegex.findAll(html)
                .mapNotNull { sanitizeHttpsImageUrl(it.groupValues.getOrNull(1)) }
                .distinct()
                .take(4)
                .toList()

            val urls = (turls + murls).distinct().take(5)
            urls.forEachIndexed { idx, url ->
                val cleanTitle = if (fallbackBarcode.isNotBlank() && query == fallbackBarcode) {
                    "Resultado Bing #${idx + 1} ($fallbackBarcode)"
                } else {
                    query.trim()
                }
                list += buildCandidate(
                    title = cleanTitle,
                    barcode = fallbackBarcode,
                    imageUrl = url,
                    sourceLabel = "Bing Imágenes"
                )
            }
            return list
        }

        internal fun extractDdgVqd(html: String): String? {
            val regex = Regex("""vqd=['"]?([a-zA-Z0-9\-]+)['"]?""")
            return regex.find(html)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
        }

        internal fun parseDuckDuckGoImagesJson(
            jsonBody: String,
            query: String,
            fallbackBarcode: String = ""
        ): List<ProductCatalogCandidate> {
            return runCatching {
                val root = JSONObject(jsonBody)
                val results = root.optJSONArray("results") ?: return emptyList()
                buildList {
                    for (i in 0 until minOf(results.length(), 5)) {
                        val obj = results.optJSONObject(i) ?: continue
                        val img = sanitizeHttpsImageUrl(obj.optString("thumbnail"))
                            ?: sanitizeHttpsImageUrl(obj.optString("image"))
                            ?: continue
                        val title = obj.optString("title").trim().ifBlank { query }
                        add(
                            buildCandidate(
                                title = title,
                                barcode = fallbackBarcode,
                                imageUrl = img,
                                sourceLabel = "Web DuckDuckGo"
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun parseWikipediaImagesJson(jsonBody: String): List<ProductCatalogCandidate> {
            return runCatching {
                val root = JSONObject(jsonBody)
                val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
                val keys = pages.keys()
                buildList {
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val page = pages.optJSONObject(k) ?: continue
                        val title = page.optString("title").trim()
                        val thumb = sanitizeHttpsImageUrl(page.optJSONObject("thumbnail")?.optString("source"))
                            ?: continue
                        if (title.isBlank()) continue
                        add(
                            buildCandidate(
                                title = title,
                                imageUrl = thumb,
                                sourceLabel = "Wikipedia / Wikimedia"
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun dedupeAndFilterCandidates(
            items: List<ProductCatalogCandidate>
        ): List<ProductCatalogCandidate> {
            val seenImages = mutableSetOf<String>()
            val result = mutableListOf<ProductCatalogCandidate>()
            for (item in items) {
                val safeImg = sanitizeHttpsImageUrl(item.imageUrl) ?: continue
                if (seenImages.add(safeImg)) {
                    result += item.copy(imageUrl = safeImg)
                }
            }
            return result.take(12)
        }
    }
}
