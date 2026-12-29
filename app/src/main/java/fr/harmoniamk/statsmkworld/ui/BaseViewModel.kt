package fr.harmoniamk.statsmkworld.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Initiale et émise identiques ; ordre inversé en build debug.
private val defaultColors = listOf(Colors.blue, Colors.green, Colors.yellow, Colors.red, Colors.purple)
    .let { if (BuildConfig.DEBUG) it.reversed() else it }
    .let { listOf(Colors.black) + it + Colors.black }

@HiltViewModel
class BaseViewModel @Inject constructor(dataStoreRepository: DataStoreRepositoryInterface): ViewModel() {
    val colors = dataStoreRepository.matrixMode
        .map {
            when (it) {
                true -> listOf(
                    Colors.grey90,
                    Colors.grey70,
                    Colors.grey50,
                    Colors.grey30,
                    Colors.grey10,
                    Colors.grey30,
                    Colors.grey50,
                    Colors.grey70,
                    Colors.grey90
                )
                else -> defaultColors
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultColors)
}
