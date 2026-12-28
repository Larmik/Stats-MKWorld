package fr.harmoniamk.statsmkworld.api

import android.net.Uri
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
        fun authorizeUrl(state: String): String = Uri.parse("${BASE_URL}oauth2/authorize").buildUpon()
            .appendQueryParameter("client_id", BuildConfig.DISCORD_API_CLIENT)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", "identify")
            .appendQueryParameter("state", state)
            .build().toString()
    }

    @GET("api/users/@me")
    suspend fun getCurrentUser(@Header("Authorization") authorization: String): NetworkResponse<DiscordUser>

}