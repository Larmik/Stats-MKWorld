package fr.harmoniamk.statsmkworld.api

import androidx.core.net.toUri
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.model.network.NetworkResponse
import fr.harmoniamk.statsmkworld.model.network.discord.DiscordUser
import retrofit2.http.GET
import retrofit2.http.Header

interface DiscordApi {
    companion object {
        const val BASE_URL: String = "https://discord.com/"
        const val REDIRECT_URI = "https://statsmkworld.com"
        // Seul le scope identify est utilisé (id Discord)
        // `state` : valeur à usage unique, renvoyée par Discord au retour (anti-CSRF)
        // `codeChallenge` (PKCE) : un code intercepté est inutilisable sans le `code_verifier`.
        fun authorizeUrl(state: String, codeChallenge: String): String = "${BASE_URL}oauth2/authorize".toUri().buildUpon()
            .appendQueryParameter("client_id", BuildConfig.DISCORD_API_CLIENT)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", "identify")
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build().toString()
    }

    @GET("api/users/@me")
    suspend fun getCurrentUser(@Header("Authorization") authorization: String): NetworkResponse<DiscordUser>

}