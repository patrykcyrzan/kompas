package dev.cyrzan.skeleton.feature.home.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cyrzan.skeleton.core.data.repository.ItemsRepository
import dev.cyrzan.skeleton.core.model.Item
import dev.cyrzan.skeleton.core.model.Promo
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
internal class HomeViewModel @Inject constructor(
    itemsRepository: ItemsRepository,
    sduiPlacementsFactory: SduiPlacementsController.Factory,
) : ViewModel() {

    /** Every server-driven slot of Home, declared up front: one request for all of them. */
    val sduiPlacements: SduiPlacementsController = sduiPlacementsFactory.create(
        scope = viewModelScope,
        placementIds = listOf(HomeSlots.TOP_BANNER, HomeSlots.BOTTOM_INFO),
    )

    val uiState: StateFlow<HomeUiState> = combine(
        itemsRepository.observeItems(),
        itemsRepository.observePromo(),
    ) { items, promo -> HomeUiState.Success(items, promo) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading,
        )
}

/** Placement ids of Home – a contract with the SDUI backend. */
internal object HomeSlots {
    const val TOP_BANNER = "home_top_banner"
    const val BOTTOM_INFO = "home_bottom_info"
}

internal sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(val items: List<Item>, val promo: Promo?) : HomeUiState
}
