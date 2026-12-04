package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenFoodFactsResponse(
    @Json(name = "status") val status: Int = 0,
    @Json(name = "product") val product: OpenFoodFactsProduct? = null
)

@JsonClass(generateAdapter = true)
data class OpenFoodFactsSearchResponse(
    @Json(name = "count") val count: Int = 0,
    @Json(name = "products") val products: List<OpenFoodFactsProduct>? = null
)

@JsonClass(generateAdapter = true)
data class OpenFoodFactsProduct(
    @Json(name = "code") val code: String? = null,
    @Json(name = "product_name_es") val productNameEs: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "brands") val brands: String? = null,
    @Json(name = "categories_tags") val categoriesTags: List<String>? = null,
    @Json(name = "image_front_url") val imageFrontUrl: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "quantity") val quantity: String? = null
)

interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = DEFAULT_FIELDS
    ): OpenFoodFactsResponse

    @GET("cgi/search.pl")
    suspend fun searchProductsByQuery(
        @Query("search_terms") searchTerms: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 8,
        @Query("fields") fields: String = DEFAULT_FIELDS
    ): OpenFoodFactsSearchResponse

    companion object {
        private const val OFF_BASE_URL = "https://world.openfoodfacts.org/"
        private const val OPF_BASE_URL = "https://world.openproductsfacts.org/"
        private const val DEFAULT_FIELDS =
            "code,product_name,product_name_es,brands,categories_tags,image_front_url,image_url,quantity"

        fun create(baseUrl: String = OFF_BASE_URL): OpenFoodFactsApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "NandeMercaditoPOS/2.0.1 (Android)")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(OpenFoodFactsApi::class.java)
        }

        fun createOpenProductsFacts(): OpenFoodFactsApi = create(OPF_BASE_URL)
    }
}
