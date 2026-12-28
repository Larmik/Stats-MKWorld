package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope

/**
 * Ajoute à un `LazyListScope` les lignes de 3 `PodiumCell` pour [items] (grille de classement).
 * [onClick] reçoit l'entrée métier cliquée. Mutualisé entre Classements et fiches
 * Adversaire/Circuit.
 */
fun <T> LazyListScope.podiumRows(
    items: List<Pair<PodiumEntry, T>>,
    // Distingue les clés quand la grille est appelée plusieurs fois dans la même liste.
    keyPrefix: String = "",
    onClick: ((T) -> Unit)? = null
) {
    items.chunked(3).forEachIndexed { rowIndex, rowItems ->
        item(key = "${keyPrefix}row-$rowIndex-${rowItems.firstOrNull()?.first?.name ?: rowItems.firstOrNull()?.first?.labelRes}") {
            Column {
                PodiumRow(
                    entries = rowItems.map { it.first },
                    onClick = onClick?.let { click -> { indexInRow -> click(rowItems[indexInRow].second) } }
                )
            }
        }
    }
}
