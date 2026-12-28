package fr.harmoniamk.statsmkworld.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface NotificationRepositoryInterface {
    val notificationsEnabled: Boolean
    val notifAlreadyRequested: Flow<Boolean>
    suspend fun setNotifAlreadyRequested()
}

@Module
@InstallIn(SingletonComponent::class)
interface NotificationRepositoryModule {
    @Binds
    @Singleton
    fun bind(impl: NotificationRepository): NotificationRepositoryInterface
}


class NotificationRepository @Inject constructor(@ApplicationContext private val context: Context, private val dataStoreRepository: DataStoreRepositoryInterface) : NotificationRepositoryInterface {

    override val notificationsEnabled: Boolean
        get() {
            val areNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            val isPermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            return areNotificationsEnabled && isPermissionGranted
        }

    override val notifAlreadyRequested: Flow<Boolean>
        get() = dataStoreRepository.notifAlreadyRequested

    override suspend fun setNotifAlreadyRequested() = dataStoreRepository.setNotifAlreadyRequested()
}
