package com.shoucaimiao.app.ui.vault

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shoucaimiao.app.R
import com.shoucaimiao.app.data.vault.VaultAuthMode
import com.shoucaimiao.app.ui.i18n.LocalAppStrings

@Composable
fun VaultSetupScreen(
    isBusy: Boolean,
    onEnableWithSystemLock: () -> Unit,
    onEnableWithAppPin: (pin: String, onError: (String) -> Unit) -> Unit,
    onSuppressAutoLock: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var deviceSecure by remember { mutableStateOf(VaultAuthenticator.isDeviceSecure(context)) }
    var showPinDialog by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                deviceSecure = VaultAuthenticator.isDeviceSecure(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val legacyAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            onEnableWithSystemLock()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_cat_vault_lock),
            contentDescription = strings.vaultTitle,
            modifier = Modifier.size(168.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.vaultSetupTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.vaultSetupSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))

        VaultStyleCard {
            Text(
                text = if (deviceSecure) strings.vaultSetupSystemReadyDesc else strings.vaultSetupNoSystemLockDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (deviceSecure) {
                Button(
                    onClick = {
                        val activity = VaultAuthenticator.findActivity(context)
                        if (activity != null) {
                            onSuppressAutoLock()
                            VaultAuthenticator.authenticateSystemCredential(
                                activity = activity,
                                title = strings.vaultSetupTitle,
                                subtitle = strings.vaultLockedSubtitleSystem,
                                legacyLauncher = { intent -> legacyAuthLauncher.launch(intent) },
                                onSuccess = onEnableWithSystemLock,
                                onError = { err ->
                                    if (!err.isNullOrBlank()) {
                                        onShowMessage(err)
                                    }
                                }
                            )
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.vaultSetupEnableSystemBtn, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = { showPinDialog = true },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.vaultSetupUseAppPinBtn)
                }
            } else {
                Button(
                    onClick = { VaultAuthenticator.openSystemSecuritySettings(context) },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(strings.vaultSetupOpenSystemSettingsBtn, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.vaultSetupUseAppPinBtn)
                }
            }
        }
    }

    if (showPinDialog) {
        SetAppPinDialog(
            onDismiss = { showPinDialog = false },
            onConfirmPin = { pin, setErr ->
                onEnableWithAppPin(pin) { errMsg ->
                    setErr(errMsg)
                }
            }
        )
    }
}

@Composable
fun VaultLockScreen(
    authMode: VaultAuthMode,
    isBusy: Boolean,
    suppressInitialAutoPrompt: Boolean = false,
    onConsumeAutoPromptSuppression: () -> Unit = {},
    onSystemAuthenticated: () -> Unit,
    onUnlockWithPin: (pin: String, onError: (String) -> Unit) -> Unit,
    onRecoverWithCode: (code: String, useSystemLock: Boolean, newPin: String?, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onWipeVault: () -> Unit,
    onSuppressAutoLock: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var pinInput by rememberSaveable { mutableStateOf("") }
    var pinError by rememberSaveable { mutableStateOf<String?>(null) }
    var showRecoveryDialog by rememberSaveable { mutableStateOf(false) }
    var showWipeDialog by rememberSaveable { mutableStateOf(false) }
    var autoPromptedOnce by rememberSaveable { mutableStateOf(false) }

    val legacyAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            onSystemAuthenticated()
        }
    }

    fun triggerSystemUnlock() {
        val activity = VaultAuthenticator.findActivity(context) ?: return
        if (!VaultAuthenticator.isDeviceSecure(activity)) {
            onShowMessage(strings.vaultSetupNoSystemLockDesc)
            return
        }
        onSuppressAutoLock()
        VaultAuthenticator.authenticateSystemCredential(
            activity = activity,
            title = strings.vaultTitle,
            subtitle = strings.vaultLockedSubtitleSystem,
            legacyLauncher = { intent -> legacyAuthLauncher.launch(intent) },
            onSuccess = onSystemAuthenticated,
            onError = { err ->
                if (!err.isNullOrBlank()) {
                    onShowMessage(err)
                }
            }
        )
    }

    LaunchedEffect(authMode, suppressInitialAutoPrompt) {
        if (suppressInitialAutoPrompt) {
            autoPromptedOnce = true
            onConsumeAutoPromptSuppression()
        } else if (authMode == VaultAuthMode.SYSTEM_CREDENTIAL && !autoPromptedOnce) {
            autoPromptedOnce = true
            triggerSystemUnlock()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_cat_vault_lock),
            contentDescription = strings.vaultLockedTitle,
            modifier = Modifier.size(164.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = strings.vaultLockedTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (authMode == VaultAuthMode.SYSTEM_CREDENTIAL) {
                strings.vaultLockedSubtitleSystem
            } else {
                strings.vaultLockedSubtitlePin
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))

        VaultStyleCard {
            if (authMode == VaultAuthMode.SYSTEM_CREDENTIAL) {
                Button(
                    onClick = { triggerSystemUnlock() },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.vaultUnlockSystemBtn, fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { next ->
                        if (next.length <= 6 && next.all { it.isDigit() }) {
                            pinInput = next
                            pinError = null
                        }
                    },
                    label = { Text(strings.vaultPinInputLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = pinError != null,
                    supportingText = pinError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUnlockWithPin(pinInput) { err ->
                            pinError = err
                        }
                    },
                    enabled = !isBusy && pinInput.length == 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(strings.vaultUnlockPinBtn, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { showRecoveryDialog = true },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.vaultUseRecoveryBtn)
            }
        }
    }

    if (showRecoveryDialog) {
        RecoveryCodeVerifyDialog(
            onDismiss = { showRecoveryDialog = false },
            onRequestWipe = {
                showRecoveryDialog = false
                showWipeDialog = true
            },
            onSubmitRecovery = onRecoverWithCode
        )
    }

    if (showWipeDialog) {
        DestructiveWipeVaultDialog(
            onDismiss = { showWipeDialog = false },
            onConfirmWipe = {
                showWipeDialog = false
                onWipeVault()
            }
        )
    }
}

@Composable
fun VaultOneTimeRecoveryDialog(
    recoveryCode: String,
    onCopyCode: (String) -> Unit,
    onConfirmedSaved: () -> Unit
) {
    val strings = LocalAppStrings.current
    var checked by rememberSaveable(recoveryCode) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(strings.vaultRecoveryTitle, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(
                    text = strings.vaultRecoveryWarning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = recoveryCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = { onCopyCode(recoveryCode) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.vaultRecoveryCopyBtn)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it }
                    )
                    Text(
                        text = strings.vaultRecoverySavedCheckbox,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmedSaved,
                enabled = checked
            ) {
                Text(strings.vaultRecoveryFinishBtn)
            }
        }
    )
}

@Composable
private fun SetAppPinDialog(
    onDismiss: () -> Unit,
    onConfirmPin: (pin: String, setError: (String) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var pin1 by rememberSaveable { mutableStateOf("") }
    var pin2 by rememberSaveable { mutableStateOf("") }
    var errText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.vaultPinDialogTitle) },
        text = {
            Column {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pin1 = it; errText = null } },
                    label = { Text(strings.vaultPinInputLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pin2 = it; errText = null } },
                    label = { Text(strings.vaultPinConfirmLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = errText != null,
                    supportingText = errText?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (pin1.length != 6) {
                        errText = strings.vaultPinErrFormat
                    } else if (pin1 != pin2) {
                        errText = strings.vaultPinErrMismatch
                    } else {
                        onConfirmPin(pin1) { e -> errText = e }
                    }
                }
            ) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun RecoveryCodeVerifyDialog(
    onDismiss: () -> Unit,
    onRequestWipe: () -> Unit,
    onSubmitRecovery: (code: String, useSystemLock: Boolean, newPin: String?, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val deviceSecure = remember(context) { VaultAuthenticator.isDeviceSecure(context) }

    var codeText by rememberSaveable { mutableStateOf("") }
    var newPinText by rememberSaveable { mutableStateOf("") }
    var errText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.vaultRecoverySheetTitle) },
        text = {
            Column {
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it; errText = null },
                    label = { Text(strings.vaultRecoveryInputLabel) },
                    placeholder = { Text(strings.vaultRecoveryInputPlaceholder) },
                    singleLine = true,
                    isError = errText != null,
                    supportingText = errText?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!deviceSecure) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newPinText,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPinText = it; errText = null } },
                        label = { Text(strings.vaultPinInputLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onRequestWipe,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.vaultWipeEntryBtn, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmitRecovery(
                        codeText,
                        deviceSecure,
                        if (deviceSecure) null else newPinText,
                        onDismiss,
                        { err -> errText = err }
                    )
                }
            ) { Text(strings.vaultRecoverySubmitBtn) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun DestructiveWipeVaultDialog(
    onDismiss: () -> Unit,
    onConfirmWipe: () -> Unit
) {
    val strings = LocalAppStrings.current
    var typedWord by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.vaultWipeDialogTitle, color = MaterialTheme.colorScheme.error) },
        text = {
            Column {
                Text(
                    text = strings.vaultWipeDialogBody,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = typedWord,
                    onValueChange = { typedWord = it.trim() },
                    label = { Text(strings.vaultWipeInputLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmWipe,
                enabled = typedWord == strings.vaultWipeConfirmWord,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(strings.vaultWipeConfirmBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
