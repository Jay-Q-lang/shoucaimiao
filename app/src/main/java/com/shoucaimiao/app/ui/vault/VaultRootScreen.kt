package com.shoucaimiao.app.ui.vault

import androidx.compose.runtime.Composable
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.Subscription

@Composable
fun VaultRootScreen(
    vaultViewModel: VaultViewModel,
    vaultState: VaultUiState,
    subscriptions: List<Subscription>,
    graceTimeoutSeconds: Int,
    onUpdateGraceTimeout: (Int) -> Unit,
    onCreateMemo: (MemoTemplate, Long?) -> Unit,
    onOpenMemoDetail: (Long) -> Unit,
    onOpenSubscription: (Long) -> Unit
) {
    when {
        !vaultState.isInitialized -> {
            VaultSetupScreen(
                isBusy = vaultState.isBusy,
                onEnableWithSystemLock = vaultViewModel::initializeWithSystemCredential,
                onEnableWithAppPin = vaultViewModel::initializeWithAppPin,
                onSuppressAutoLock = vaultViewModel::suppressAutoLockForSystemUi,
                onShowMessage = vaultViewModel::showMessage
            )
        }

        !vaultState.isUnlocked -> {
            VaultLockScreen(
                authMode = vaultState.authMode,
                isBusy = vaultState.isBusy,
                suppressInitialAutoPrompt = vaultState.suppressAutoPrompt,
                onConsumeAutoPromptSuppression = vaultViewModel::consumeAutoPromptSuppression,
                onSystemAuthenticated = vaultViewModel::onSystemCredentialAuthenticated,
                onUnlockWithPin = vaultViewModel::unlockWithAppPin,
                onRecoverWithCode = vaultViewModel::recoverWithEmergencyCode,
                onWipeVault = { vaultViewModel.wipeAndResetVault() },
                onSuppressAutoLock = vaultViewModel::suppressAutoLockForSystemUi,
                onShowMessage = vaultViewModel::showMessage
            )
        }

        else -> {
            VaultListScreen(
                vaultState = vaultState,
                subscriptions = subscriptions,
                graceTimeoutSeconds = graceTimeoutSeconds,
                onSelectCategory = vaultViewModel::setCategoryFilter,
                onToggleOnlyLinked = vaultViewModel::setOnlyLinkedFilter,
                onClearFocusedSubscription = { vaultViewModel.focusSubscriptionMemos(null) },
                onSearchQueryChange = vaultViewModel::setSearchQuery,
                onToggleSortOrder = vaultViewModel::toggleSortOrder,
                onLockNow = { vaultViewModel.lockVaultNow(showToast = true) },
                onUpdateGraceTimeout = onUpdateGraceTimeout,
                onRegenerateRecoveryCode = vaultViewModel::regenerateRecoveryCode,
                onSwitchToSystemLock = vaultViewModel::switchToSystemLock,
                onCreateWithTemplate = onCreateMemo,
                onOpenMemoDetail = onOpenMemoDetail,
                onOpenSubscription = onOpenSubscription
            )
        }
    }

    val pendingRecoveryCode = vaultState.pendingRecoveryCodeToConfirm
    if (pendingRecoveryCode != null) {
        VaultOneTimeRecoveryDialog(
            recoveryCode = pendingRecoveryCode,
            onCopyCode = { code -> vaultViewModel.copySensitive("Recovery Code", code) },
            onConfirmedSaved = vaultViewModel::acknowledgeRecoveryCodeSaved
        )
    }
}
