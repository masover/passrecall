package net.forkbox.passrecall.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import net.forkbox.passrecall.data.BackupCodec
import net.forkbox.passrecall.data.BackupParseResult
import net.forkbox.passrecall.data.BackupPayload
import net.forkbox.passrecall.data.ImportMode
import net.forkbox.passrecall.data.PasswordRepository
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LocalDialogState(
    val reviewingCard: PasswordCard? = null,
    val isAddEditOpen: Boolean = false,
    val cardToEdit: PasswordCard? = null,
    val cardPendingDelete: PasswordCard? = null,
    val isOnboardingOpen: Boolean = false,
    val isHighContrast: Boolean = false,
    val isBackupDialogOpen: Boolean = false,
    val pendingImportPayload: BackupPayload? = null,
    val importErrorMessage: String? = null,
    val feedbackMessage: String? = null,
    val feedbackOutcome: MemoryEngine.RecallOutcome? = null
)

data class RecallUiState(
    val spotlightCard: PasswordCard? = null,
    val otherCards: List<PasswordCard> = emptyList(),
    val allCards: List<PasswordCard> = emptyList(),
    val recentLogs: List<ReviewLog> = emptyList(),
    val reviewingCard: PasswordCard? = null,
    val isAddEditOpen: Boolean = false,
    val cardToEdit: PasswordCard? = null,
    val cardPendingDelete: PasswordCard? = null,
    val isOnboardingOpen: Boolean = false,
    val isHighContrast: Boolean = false,
    val isBackupDialogOpen: Boolean = false,
    val pendingImportPayload: BackupPayload? = null,
    val importErrorMessage: String? = null,
    val feedbackMessage: String? = null,
    val feedbackOutcome: MemoryEngine.RecallOutcome? = null
)

class PasswordRecallViewModel(
    private val repository: PasswordRepository
) : ViewModel() {

    private val _dialogState = MutableStateFlow(
        LocalDialogState(
            isOnboardingOpen = !repository.hasCompletedOnboarding(),
            isHighContrast = repository.isHighContrastEnabled()
        )
    )

    val uiState: StateFlow<RecallUiState> = combine(
        repository.allCards,
        repository.spotlightCard,
        repository.recentLogs,
        _dialogState
    ) { allCards, spotlight, logs, dialog ->
        val resolvedSpotlight = spotlight ?: allCards.firstOrNull()
        val others = allCards.filter { it.id != resolvedSpotlight?.id }
        RecallUiState(
            spotlightCard = resolvedSpotlight,
            otherCards = others,
            allCards = allCards,
            recentLogs = logs,
            reviewingCard = dialog.reviewingCard,
            isAddEditOpen = dialog.isAddEditOpen,
            cardToEdit = dialog.cardToEdit,
            cardPendingDelete = dialog.cardPendingDelete,
            isOnboardingOpen = dialog.isOnboardingOpen,
            isHighContrast = dialog.isHighContrast,
            isBackupDialogOpen = dialog.isBackupDialogOpen,
            pendingImportPayload = dialog.pendingImportPayload,
            importErrorMessage = dialog.importErrorMessage,
            feedbackMessage = dialog.feedbackMessage,
            feedbackOutcome = dialog.feedbackOutcome
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RecallUiState(
            isOnboardingOpen = !repository.hasCompletedOnboarding(),
            isHighContrast = repository.isHighContrastEnabled()
        )
    )

    fun startReview(card: PasswordCard) {
        val wasAddEditOpen = _dialogState.value.isAddEditOpen
        if (wasAddEditOpen) {
            _dialogState.update {
                it.copy(
                    isAddEditOpen = false,
                    cardToEdit = null
                )
            }
            viewModelScope.launch {
                kotlinx.coroutines.yield()
                _dialogState.update { it.copy(reviewingCard = card) }
                repository.dismissCardNotification(card.id)
            }
        } else {
            _dialogState.update {
                it.copy(
                    reviewingCard = card,
                    isAddEditOpen = false,
                    cardToEdit = null
                )
            }
            viewModelScope.launch {
                repository.dismissCardNotification(card.id)
            }
        }
    }

    fun dismissReview() {
        _dialogState.update { it.copy(reviewingCard = null) }
    }

    fun submitScore(cardId: Long, recalledChars: Int) {
        viewModelScope.launch {
            try {
                val eval = repository.processReview(cardId, recalledChars)
                _dialogState.update {
                    it.copy(
                        reviewingCard = null,
                        feedbackMessage = eval.explanation,
                        feedbackOutcome = eval.outcome
                    )
                }
            } catch (e: Exception) {
                _dialogState.update {
                    it.copy(
                        feedbackMessage = "Error saving review: ${e.message}"
                    )
                }
            }
        }
    }

    fun submitMasteredScore(cardId: Long, remembered: Boolean, newLengthIfForgotten: Int? = null) {
        viewModelScope.launch {
            try {
                val eval = repository.processMasteredReview(cardId, remembered, newLengthIfForgotten)
                _dialogState.update {
                    it.copy(
                        reviewingCard = null,
                        feedbackMessage = eval.explanation,
                        feedbackOutcome = eval.outcome
                    )
                }
            } catch (e: Exception) {
                _dialogState.update {
                    it.copy(
                        feedbackMessage = "Error saving review: ${e.message}"
                    )
                }
            }
        }
    }

    fun snoozeCard(cardId: Long) {
        viewModelScope.launch {
            repository.snoozeCard(cardId)
            _dialogState.update {
                it.copy(
                    reviewingCard = null,
                    feedbackMessage = "Snoozed for 1 hour. No penalty applied.",
                    feedbackOutcome = null
                )
            }
        }
    }

    fun openAddCard() {
        _dialogState.update {
            it.copy(
                isAddEditOpen = true,
                cardToEdit = null
            )
        }
    }

    fun openEditCard(card: PasswordCard) {
        _dialogState.update {
            it.copy(
                isAddEditOpen = true,
                cardToEdit = card
            )
        }
    }

    fun dismissAddEdit() {
        _dialogState.update {
            it.copy(
                isAddEditOpen = false,
                cardToEdit = null
            )
        }
    }

    fun saveCard(id: Long?, label: String, totalChars: Int, hint: String) {
        viewModelScope.launch {
            try {
                if (id == null || id == 0L) {
                    repository.addCard(label, totalChars, hint)
                    _dialogState.update {
                        it.copy(
                            isAddEditOpen = false,
                            cardToEdit = null,
                            feedbackMessage = "Password target added. Memorization started!"
                        )
                    }
                } else {
                    repository.updateCardDetails(id, label, totalChars, hint)
                    _dialogState.update {
                        it.copy(
                            isAddEditOpen = false,
                            cardToEdit = null,
                            feedbackMessage = "Target updated."
                        )
                    }
                }
            } catch (e: Exception) {
                _dialogState.update {
                    it.copy(
                        feedbackMessage = e.message ?: "Could not save target."
                    )
                }
            }
        }
    }

    fun requestDeleteCard(card: PasswordCard) {
        _dialogState.update { it.copy(cardPendingDelete = card) }
    }

    fun dismissDeleteDialog() {
        _dialogState.update { it.copy(cardPendingDelete = null) }
    }

    fun confirmDeleteCard() {
        val target = _dialogState.value.cardPendingDelete ?: return
        viewModelScope.launch {
            repository.deleteCard(target)
            _dialogState.update {
                it.copy(
                    cardPendingDelete = null,
                    isAddEditOpen = if (it.cardToEdit?.id == target.id) false else it.isAddEditOpen,
                    cardToEdit = if (it.cardToEdit?.id == target.id) null else it.cardToEdit,
                    reviewingCard = if (it.reviewingCard?.id == target.id) null else it.reviewingCard,
                    feedbackMessage = "Target removed."
                )
            }
        }
    }

    fun deleteCard(card: PasswordCard) {
        viewModelScope.launch {
            repository.deleteCard(card)
            _dialogState.update {
                it.copy(
                    cardPendingDelete = if (it.cardPendingDelete?.id == card.id) null else it.cardPendingDelete,
                    isAddEditOpen = if (it.cardToEdit?.id == card.id) false else it.isAddEditOpen,
                    cardToEdit = if (it.cardToEdit?.id == card.id) null else it.cardToEdit,
                    reviewingCard = if (it.reviewingCard?.id == card.id) null else it.reviewingCard,
                    feedbackMessage = "Target removed."
                )
            }
        }
    }

    fun setSpotlight(cardId: Long) {
        viewModelScope.launch {
            repository.setSpotlight(cardId)
            _dialogState.update {
                it.copy(feedbackMessage = "Spotlight focus changed.")
            }
        }
    }

    fun openOnboarding() {
        _dialogState.update { it.copy(isOnboardingOpen = true) }
    }

    fun completeOnboarding() {
        repository.setCompletedOnboarding(true)
        _dialogState.update { it.copy(isOnboardingOpen = false) }
    }

    fun dismissOnboarding() {
        _dialogState.update { it.copy(isOnboardingOpen = false) }
    }

    fun setHighContrast(enabled: Boolean) {
        repository.setHighContrastEnabled(enabled)
        _dialogState.update { it.copy(isHighContrast = enabled) }
    }

    fun toggleHighContrast() {
        setHighContrast(!_dialogState.value.isHighContrast)
    }

    fun openBackupDialog() {
        _dialogState.update { it.copy(isBackupDialogOpen = true) }
    }

    fun dismissBackupDialog() {
        _dialogState.update { it.copy(isBackupDialogOpen = false) }
    }

    fun prepareImportFromJson(rawJson: String) {
        when (val parsed = BackupCodec.decode(rawJson)) {
            is BackupParseResult.Success -> {
                _dialogState.update {
                    it.copy(
                        isBackupDialogOpen = false,
                        pendingImportPayload = parsed.payload,
                        importErrorMessage = null
                    )
                }
            }
            is BackupParseResult.Error -> {
                _dialogState.update {
                    it.copy(importErrorMessage = parsed.message)
                }
            }
        }
    }

    fun reportImportError(message: String) {
        _dialogState.update {
            it.copy(importErrorMessage = message)
        }
    }

    fun dismissImportError() {
        _dialogState.update {
            it.copy(importErrorMessage = null)
        }
    }

    fun dismissPendingImport() {
        _dialogState.update { it.copy(pendingImportPayload = null) }
    }

    fun confirmImport(mode: ImportMode) {
        val payload = _dialogState.value.pendingImportPayload ?: return
        viewModelScope.launch {
            try {
                val res = repository.importBackup(payload, mode)
                val summary = when (res.mode) {
                    ImportMode.REPLACE_ALL ->
                        "Restored ${res.addedCards} target(s) and ${res.importedLogs} review log(s)."
                    ImportMode.MERGE_OVERWRITE_MATCHING ->
                        "Merged: ${res.addedCards} added, ${res.replacedCards} replaced, ${res.importedLogs} log(s)."
                    ImportMode.MERGE_KEEP_EXISTING ->
                        "Merged: ${res.addedCards} added, ${res.skippedCards} kept existing, ${res.importedLogs} log(s)."
                }
                _dialogState.update {
                    it.copy(
                        pendingImportPayload = null,
                        feedbackMessage = summary
                    )
                }
            } catch (e: Exception) {
                _dialogState.update {
                    it.copy(
                        pendingImportPayload = null,
                        importErrorMessage = "Import failed: ${e.message ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun showFeedbackMessage(message: String) {
        _dialogState.update { it.copy(feedbackMessage = message) }
    }

    fun clearFeedback() {
        _dialogState.update {
            it.copy(
                feedbackMessage = null,
                feedbackOutcome = null
            )
        }
    }

    class Factory(private val repository: PasswordRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PasswordRecallViewModel(repository) as T
        }
    }
}
