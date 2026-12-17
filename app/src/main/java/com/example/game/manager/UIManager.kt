package com.example.game.manager

import com.example.game.model.AppScreen
import com.example.game.model.RewardClaimSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * UIManager: Manages screen routing, modal dialogs/sheets, reward claim popups, and Android back-button state stack.
 */
data class UiNavigationState(
    val currentScreen: AppScreen = AppScreen.MENU,
    val showSettingsDialog: Boolean = false,
    val showDailyRewardsDialog: Boolean = false,
    val showModeSelectSheet: Boolean = false,
    val lastRewardClaim: RewardClaimSummary? = null,
    val toastMessage: String? = null
)

class UIManager {

    private val _uiState = MutableStateFlow(UiNavigationState())
    val uiState: StateFlow<UiNavigationState> = _uiState.asStateFlow()

    fun navigateTo(screen: AppScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                showModeSelectSheet = false
            )
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun openDailyRewards() {
        _uiState.update { it.copy(showDailyRewardsDialog = true) }
    }

    fun closeDailyRewards() {
        _uiState.update { it.copy(showDailyRewardsDialog = false) }
    }

    fun openModeSelect() {
        _uiState.update { it.copy(showModeSelectSheet = true) }
    }

    fun closeModeSelect() {
        _uiState.update { it.copy(showModeSelectSheet = false) }
    }

    fun showRewardClaim(summary: RewardClaimSummary) {
        _uiState.update { it.copy(lastRewardClaim = summary) }
    }

    fun dismissRewardClaim() {
        _uiState.update { it.copy(lastRewardClaim = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    /**
     * Handles Android Back press cleanly across dialogs and sub-screens.
     * Returns true if handled internally.
     */
    fun handleBackPress(): Boolean {
        val state = _uiState.value
        return when {
            state.lastRewardClaim != null -> {
                dismissRewardClaim()
                true
            }
            state.showSettingsDialog -> {
                closeSettings()
                true
            }
            state.showDailyRewardsDialog -> {
                closeDailyRewards()
                true
            }
            state.showModeSelectSheet -> {
                closeModeSelect()
                true
            }
            state.currentScreen != AppScreen.MENU -> {
                navigateTo(AppScreen.MENU)
                true
            }
            else -> false
        }
    }
}
