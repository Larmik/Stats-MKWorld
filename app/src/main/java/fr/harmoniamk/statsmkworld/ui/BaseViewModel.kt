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

@HiltViewModel
class BaseViewModel @Inject constructor(dataStoreRepository: DataStoreRepositoryInterface): ViewModel() {
    val colors = dataStoreRepository.matrixMode
        .map {
            when  {
                it -> listOf(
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
                BuildConfig.DEBUG -> listOf(
                    Colors.black,
                    Colors.purple,
                    Colors.red,
                    Colors.yellow,
                    Colors.green,
                    Colors.blue,
                    Colors.black
                )
                else -> listOf(
                    Colors.black,
                    Colors.blue,
                    Colors.green,
                    Colors.yellow,
                    Colors.red,
                    Colors.purple,
                    Colors.black
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),  listOf(
            Colors.black,
            Colors.blue,
            Colors.green,
            Colors.yellow,
            Colors.red,
            Colors.purple,
            Colors.black
        ))
}
