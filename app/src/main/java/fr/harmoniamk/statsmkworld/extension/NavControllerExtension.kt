package fr.harmoniamk.statsmkworld.extension

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails

/** Clé typée d'un objet transmis entre deux écrans via `savedStateHandle`. */
class NavPayload<T>(val key: String)

val WarDetailsPayload = NavPayload<WarDetails>("war")
val TabDetailsPayload = NavPayload<WarDetails>("details")
val TrackPayload = NavPayload<WarTrackDetails>("track")
val CourseNumberPayload = NavPayload<Int>("courseNumber")

/** Dépose [value] sur l'entrée courante, à lire par l'écran suivant via [entryPayload]. */
fun <T> NavController.pushPayload(payload: NavPayload<T>, value: T) {
    currentBackStackEntry?.savedStateHandle?.set(payload.key, value)
}

/**
 * Lit le [payload] déposé par l'écran précédent et le mémorise sur [entry] : pendant une transition,
 * l'écran précédent de la pile n'est plus forcément le sien.
 */
@Composable
fun <T> NavController.entryPayload(entry: NavBackStackEntry, payload: NavPayload<T>): T? = remember(entry) {
    // Clé distincte : l'écran peut déposer le même payload pour son enfant.
    val key = "received-${payload.key}"
    entry.savedStateHandle.get<T>(key)
        ?: previousBackStackEntry?.savedStateHandle?.get<T>(payload.key)?.also { entry.savedStateHandle[key] = it }
}

/** Exécute [action] (navigation vers l'avant) seulement si [entry] est encore l'écran courant : un second appui est ignoré. */
fun NavController.ifCurrent(entry: NavBackStackEntry, action: NavController.() -> Unit) {
    if (currentBackStackEntry?.id == entry.id) action()
}

/** Dépile seulement si [entry] est encore l'écran courant : un second appui sur ← est ignoré. */
fun NavController.popBackStackFrom(entry: NavBackStackEntry): Boolean =
    currentBackStackEntry?.id == entry.id && popBackStack()
