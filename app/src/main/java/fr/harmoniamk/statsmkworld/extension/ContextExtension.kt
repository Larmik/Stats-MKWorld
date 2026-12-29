package fr.harmoniamk.statsmkworld.extension

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Context.NOTIFICATION_SERVICE
import android.content.ContextWrapper
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.activity.MainActivity
import fr.harmoniamk.statsmkworld.worker.MKCoroutineWorker
import java.util.Calendar
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlin.reflect.jvm.jvmName

/**
 * Remonte la chaîne des [ContextWrapper] jusqu'à trouver l'[Activity] hôte, ou `null` si ce
 * contexte n'est finalement pas rattaché à une activité (utile depuis un composable pour
 * accéder à l'activité).
 */
fun Context.getActivity(): Activity? {
    var currentContext = this
    while (currentContext is ContextWrapper) {
        if (currentContext is Activity) {
            return currentContext
        }
        currentContext = currentContext.baseContext
    }
    return null
}

/**
 * Affiche une notification système portant [label] (fin de synchro, écran Debug) ; un appui
 * ouvre l'app.
 */
fun Context.sendNotification(label: String) {
    // Identifiant conservé : en changer créerait un canal neuf et perdrait les réglages de l'utilisateur.
    val channelId = "CHANNEL_ID"
    val builder = NotificationCompat.Builder(this, channelId)
        .setSmallIcon(R.drawable.ic_bell)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(label)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        // Clic : ouvre l'app, ou la ramène au premier plan sur l'écran courant.
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .setAutoCancel(true)

    val name = getString(R.string.app_name)
    val importance = NotificationManager.IMPORTANCE_DEFAULT
    val channel = NotificationChannel(channelId, name, importance).apply {
        description = getString(R.string.notification_channel_description)
    }
    val notificationManager: NotificationManager = applicationContext.getSystemService(
        NOTIFICATION_SERVICE
    ) as NotificationManager
    notificationManager.createNotificationChannel(channel)

    notificationManager.notify((Date().time / 1000L % Int.MAX_VALUE).toInt(), builder.build())
}

/** Ouvre [intent] ; si aucune application ne répond (navigateur, réglages), message au lieu d'un plantage. */
fun Context.startActivitySafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_available, Toast.LENGTH_LONG).show()
    }
}

// Exécution immédiate, hors planning périodique (debug / recette).
inline fun <reified W : ListenableWorker> Context.enqueueOneTime() {
    // KEEP : les taps répétés n'enfilent pas de worker concurrent.
    WorkManager.getInstance(context = this).enqueueUniqueWork(
        "debug_${W::class.jvmName}",
        ExistingWorkPolicy.KEEP,
        OneTimeWorkRequestBuilder<W>().addTag(MKCoroutineWorker.ONE_TIME_TAG).build()
    )
}

// KEEP par défaut : reposer l'heure à l'ouverture de l'app repousserait au lendemain un passage
// en retard ou en reprise. UPDATE est réservé au worker, à la fin d'un passage.
inline fun <reified W : ListenableWorker> Context.enqueueUniquePeriodicWork(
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

    return WorkManager.getInstance(context = this).enqueueUniquePeriodicWork(
        uniqueWorkName = uniqueWorkName,
        existingPeriodicWorkPolicy = policy,
        request = request
    )
}
