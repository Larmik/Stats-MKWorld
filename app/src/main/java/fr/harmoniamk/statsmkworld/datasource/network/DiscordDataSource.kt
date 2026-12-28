package fr.harmoniamk.statsmkworld.datasource.network

import com.google.firebase.Firebase
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.functions.functions
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.api.DiscordApi
import fr.harmoniamk.statsmkworld.api.RetrofitUtils
import fr.harmoniamk.statsmkworld.extension.awaitResult
import fr.harmoniamk.statsmkworld.model.network.NetworkResponse
import fr.harmoniamk.statsmkworld.model.network.discord.DiscordUser
import fr.harmoniamk.statsmkworld.model.network.discord.TokenResponse
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

interface DiscordDataSourceInterface {
    suspend fun getToken(code: String, codeVerifier: String): NetworkResponse<TokenResponse>
    suspend fun getUser(token: String): NetworkResponse<DiscordUser>
    suspend fun revokeToken(token: String): NetworkResponse<Unit>
}

@Module
@InstallIn(SingletonComponent::class)
interface DiscordDataSourceModule {

    @Binds
    @Singleton
    fun bind(impl: DiscordDataSource): DiscordDataSourceInterface
}

class DiscordDataSource @Inject constructor() : DiscordDataSourceInterface {

    private fun api() =
        RetrofitUtils.createRetrofit(DiscordApi::class.java, DiscordApi.BASE_URL, timeout = 60)

    // Passe par les Cloud Functions (`functions/`), seules détentrices du client secret
    private suspend fun callFunction(name: String, data: Map<String, String>): NetworkResponse<Any?> {
        // 60 s : démarrage à froid compris. Région à garder alignée avec `functions/index.js`
        val result = withTimeoutOrNull(60_000L) {
            Firebase.functions("europe-west1").getHttpsCallable(name).call(data).awaitResult()
        }
        result?.getOrNull()?.let { return NetworkResponse.Success(it.getData()) }
        val message = result?.exceptionOrNull()?.message ?: "Timeout"
        FirebaseCrashlytics.getInstance().log("Function $name failure: $message")
        return NetworkResponse.Error(message)
    }

    override suspend fun getToken(code: String, codeVerifier: String): NetworkResponse<TokenResponse> {
        val data = mapOf("code" to code, "redirectUri" to DiscordApi.REDIRECT_URI) +
                // Vide : autorisation ouverte sans PKCE.
                listOfNotNull(("codeVerifier" to codeVerifier).takeIf { codeVerifier.isNotEmpty() })
        val response = callFunction("exchangeDiscordCode", data)
        // Lecture manuelle de la Map : rien de réflexif à protéger de R8
        val token = (response.successResponse as? Map<*, *>)?.get("access_token") as? String
        return token?.let { NetworkResponse.Success(TokenResponse(it)) }
            ?: NetworkResponse.Error((response as? NetworkResponse.Error)?.message ?: "Unknown")
    }

    override suspend fun getUser(token: String): NetworkResponse<DiscordUser> =
        api().getCurrentUser(authorization = "Bearer $token")

    override suspend fun revokeToken(token: String): NetworkResponse<Unit> =
        when (val response = callFunction("revokeDiscordToken", mapOf("token" to token))) {
            is NetworkResponse.Success -> NetworkResponse.Success(Unit)
            is NetworkResponse.Error -> NetworkResponse.Error(response.message)
        }

}
