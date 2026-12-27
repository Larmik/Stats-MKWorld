package fr.harmoniamk.statsmkworld.extension

import android.app.Activity
import android.content.ActivityNotFoundException
import android.app.NotificationChannel
import android.app.PendingIntent
import android.app.NotificationManager
import android.content.Context
import android.content.Context.NOTIFICATION_SERVICE
import android.content.ContextWrapper
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import fr.harmoniamk.statsmkworld.activity.MainActivity
import fr.harmoniamk.statsmkworld.R
import java.util.Date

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
 * Affiche une notification système de debug (canal « CHANNEL_ID ») portant [label] en contenu.
 * Réservé aux outils de diagnostic (écran Debug).
 *
 * @param label Texte affiché dans la notification.
 */
fun Context.sendDebugNotification(label: String) {
    val builder = NotificationCompat.Builder(this, "DEBUG")
        .setSmallIcon(R.mipmap.appicon_round)
        .setContentTitle("Stats MKWorld")
        .setContentText(label)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        // Clic : ouvre (ou ramène au premier plan) l'app sur l'Accueil.
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .setAutoCancel(true)

    val name = "Stats MKWorld"
    val descriptionText = label
    val importance = NotificationManager.IMPORTANCE_DEFAULT
    val channel = NotificationChannel("CHANNEL_ID", name, importance).apply {
        description = descriptionText
    }
    // Register the channel with the system.
    val notificationManager: NotificationManager = applicationContext.getSystemService(
        NOTIFICATION_SERVICE
    ) as NotificationManager
    notificationManager.createNotificationChannel(channel)
    builder.setChannelId("CHANNEL_ID")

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
