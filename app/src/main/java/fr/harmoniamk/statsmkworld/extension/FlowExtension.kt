package fr.harmoniamk.statsmkworld.extension

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch

/**
 * Expose [mutableState] en `StateFlow`, alimenté par ce flow dérivé des sources : chaque émission
 * de la source est écrite dans [mutableState], seule source de vérité (rien de périmé n'est rejoué
 * à la reprise de collecte). Une source qui relance doit repartir de `mutableState.value` pour ne
 * pas écraser la saisie ; `_state` doit être déclaré avant l'appel.
 */
fun <T> Flow<T>.mergedStateIn(
    scope: CoroutineScope,
    mutableState: MutableStateFlow<T>
): StateFlow<T> = merge(transform<T, Nothing> { mutableState.value = it }, mutableState)
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), mutableState.value)

/**
 * Émet une valeur dans ce `MutableSharedFlow` depuis un scope donné (helper pour émettre un
 * événement one-shot hors d'une coroutine suspendante, ex. depuis un callback UI).
 *
 * @param element Valeur à émettre.
 * @param lifecycleScope Scope dans lequel lancer l'émission.
 * @return Le [Job] de la coroutine d'émission.
 */
fun <T> MutableSharedFlow<T>.emit(element: T, lifecycleScope: CoroutineScope): Job =
    lifecycleScope.launch {
        this@emit.emit(element)
    }