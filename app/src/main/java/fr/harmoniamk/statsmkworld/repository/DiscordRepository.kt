package fr.harmoniamk.statsmkworld.repository

import android.util.Base64
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.api.DiscordApi
import fr.harmoniamk.statsmkworld.datasource.network.DiscordDataSourceInterface
import fr.harmoniamk.statsmkworld.model.network.NetworkResponse
import fr.harmoniamk.statsmkworld.model.network.discord.DiscordUser
import fr.harmoniamk.statsmkworld.model.network.discord.TokenResponse
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Point d'accès à l'OAuth2 Discord pour les ViewModels. */
interface DiscordRepositoryInterface {
    fun authorizeUrl(state: String, codeVerifier: String): String
    suspend fun getToken(code: String, codeVerifier: String): NetworkResponse<TokenResponse>
    suspend fun getUser(token: String): NetworkResponse<DiscordUser>
    suspend fun revokeToken(token: String): NetworkResponse<Unit>
}

@Module
@InstallIn(SingletonComponent::class)
interface DiscordRepositoryModule {
    @Binds
    @Singleton
    fun bind(impl: DiscordRepository): DiscordRepositoryInterface
}

class DiscordRepository @Inject constructor(
    private val discordDataSource: DiscordDataSourceInterface,
    private val firebaseRepository: FirebaseRepositoryInterface
) : DiscordRepositoryInterface {

    override fun authorizeUrl(state: String, codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray())
        val challenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        return DiscordApi.authorizeUrl(state, challenge)
    }
    // Les Cloud Functions exigent une session Firebase : attendue avant chaque appel
    override suspend fun getToken(code: String, codeVerifier: String): NetworkResponse<TokenResponse> {
        firebaseRepository.signInAnonymously()
        return discordDataSource.getToken(code, codeVerifier)
    }
    override suspend fun getUser(token: String) = discordDataSource.getUser(token)
    override suspend fun revokeToken(token: String): NetworkResponse<Unit> {
        firebaseRepository.signInAnonymously()
        return discordDataSource.revokeToken(token)
    }
}
