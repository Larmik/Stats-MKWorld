package fr.harmoniamk.statsmkworld.extension

import androidx.navigation.NavController
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails

/** Clé typée d'un objet transmis entre deux écrans via `savedStateHandle`. */
class NavPayload<T>(val key: String)

val WarDetailsPayload = NavPayload<WarDetails>("war")
val TabDetailsPayload = NavPayload<WarDetails>("details")
val TrackPayload = NavPayload<WarTrackDetails>("track")
val CourseNumberPayload = NavPayload<Int>("courseNumber")

/** Dépose [value] sur l'entrée courante, à lire par l'écran suivant via [previousPayload]. */
fun <T> NavController.pushPayload(payload: NavPayload<T>, value: T) {
    currentBackStackEntry?.savedStateHandle?.set(payload.key, value)
}

/** Lit le [payload] déposé par l'écran précédent. */
fun <T> NavController.previousPayload(payload: NavPayload<T>): T? =
    previousBackStackEntry?.savedStateHandle?.get<T>(payload.key)
