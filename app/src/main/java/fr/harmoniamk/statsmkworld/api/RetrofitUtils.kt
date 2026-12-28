package fr.harmoniamk.statsmkworld.api

import okhttp3.OkHttpClient
import retrofit2.Converter
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object RetrofitUtils {

    // Réutilisés entre tous les appels (pool de connexions / DNS / threads partagés).
    private val baseClient: OkHttpClient by lazy { OkHttpClient.Builder().build() }
    private val converterFactory: Converter.Factory by lazy { MoshiConverterFactory.create() }
    private val callAdapterFactory by lazy { NetworkResponseCallAdapterFactory() }

    // Une instance Retrofit (et son client) par couple (url, timeout).
    private val retrofitCache = ConcurrentHashMap<String, Retrofit>()

    fun <T> createRetrofit(
        apiClass: Class<T>,
        url: String,
        timeout: Long
    ): T {
        val retrofit = retrofitCache.getOrPut("$url|$timeout") {
            // newBuilder() partage le pool de connexions / dispatcher du client de base.
            val client = baseClient.newBuilder()
                .callTimeout(timeout, TimeUnit.SECONDS)
                .connectTimeout(timeout, TimeUnit.SECONDS)
                .writeTimeout(timeout, TimeUnit.SECONDS)
                .readTimeout(timeout, TimeUnit.SECONDS)
                .build()

            Retrofit.Builder()
                .baseUrl(url)
                .addCallAdapterFactory(callAdapterFactory)
                .addConverterFactory(converterFactory)
                .client(client)
                .build()
        }
        return retrofit.create(apiClass)
    }

}