package fr.harmoniamk.statsmkworld.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException

/** Lecture réseau incomplète : retentée, et seulement tracée (l'absence de réseau n'est pas une erreur). */
class NetworkReadException(message: String) : Exception(message)

abstract class MKCoroutineWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(appContext = context, params = workerParams) {

    companion object {
        // Distingue l'exécution immédiate du passage périodique d'un même worker.
        const val ONE_TIME_TAG = "one_time"
    }

    abstract suspend fun task()

    // Appelé quand le passage est terminé (succès ou abandon), jamais avant une nouvelle tentative.
    protected open suspend fun onRunEnd() = Unit

    override suspend fun doWork(): Result {
        val result = try {
            task()
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 3) return Result.retry()
            when (e) {
                is NetworkReadException -> FirebaseCrashlytics.getInstance().log(e.message.orEmpty())
                else -> FirebaseCrashlytics.getInstance().recordException(e)
            }
            Result.failure()
        }
        onRunEnd()
        return result
    }
}
