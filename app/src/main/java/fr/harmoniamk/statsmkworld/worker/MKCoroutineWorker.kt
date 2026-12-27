package fr.harmoniamk.statsmkworld.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.Operation
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit
import kotlin.reflect.jvm.jvmName

object MKWorkerBuilder {

    // Distingue l'exécution immédiate du passage périodique d'un même worker.
    const val ONE_TIME_TAG = "one_time"

    // Exécution immédiate, hors planning périodique (debug / recette).
    inline fun <reified W : ListenableWorker> enqueueOneTime(context: Context) {
        // KEEP : les taps répétés n'enfilent pas de worker concurrent.
        WorkManager.getInstance(context = context).enqueueUniqueWork(
            "debug_${W::class.jvmName}",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<W>().addTag(ONE_TIME_TAG).build()
        )
    }

    // KEEP par défaut : reposer l'heure à l'ouverture de l'app repousserait au lendemain un passage
    // en retard ou en reprise. UPDATE est réservé au worker, à la fin d'un passage.
    inline fun <reified W : ListenableWorker> enqueueUniquePeriodicWork(
        context: Context,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP
    ): Operation {

        val constraint = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresCharging(false)
            .setRequiresBatteryNotLow(true)
            .build()

        // Heure absolue du prochain 4h : avec UPDATE, un délai initial serait compté depuis le
        // dernier enfilage déjà enregistré et l'heure dériverait.
        val next = Calendar.getInstance().apply {
            if (get(Calendar.HOUR_OF_DAY) >= 4) add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 4)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
        val request = PeriodicWorkRequestBuilder<W>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setConstraints(constraint)
            .setNextScheduleTimeOverride(next)
            .build()

        val uniqueWorkName = W::class.simpleName ?: W::class.qualifiedName ?: W::class.jvmName

        return WorkManager.getInstance(context = context).enqueueUniquePeriodicWork(
            uniqueWorkName = uniqueWorkName,
            existingPeriodicWorkPolicy = policy,
            request = request
        )
    }
}

abstract class MKCoroutineWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(appContext = context, params = workerParams) {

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
            Log.w(this::class.java.simpleName, "Échec de la tâche (tentative $runAttemptCount)", e)
            if (runAttemptCount < 3) return Result.retry()
            Result.failure()
        }
        onRunEnd()
        return result
    }
}
