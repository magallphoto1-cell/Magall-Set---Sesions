package com.example.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.PinVerifyResult
import com.example.ui.components.MagallSetLogo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PinDialogAction {
    ENABLE,
    CHANGE,
    DISABLE,
}

@Composable
fun PinLockScreen(
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String? = null,
    onVerifyPin: suspend (String) -> PinVerifyResult,
    onUnlocked: () -> Unit,
    onUseOtherAccount: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds -= 1
            if (lockoutSeconds == 0) {
                errorMsg = null
            }
        }
    }

    val submitPin: (String) -> Unit = { candidate ->
        if (candidate.length == 4 && !isVerifying && lockoutSeconds == 0) {
            isVerifying = true
            errorMsg = null
            scope.launch {
                when (val result = onVerifyPin(candidate)) {
                    PinVerifyResult.Success -> {
                        isVerifying = false
                        onUnlocked()
                    }
                    is PinVerifyResult.Wrong -> {
                        isVerifying = false
                        enteredPin = ""
                        errorMsg = "PIN incorrecto. Te quedan ${result.remainingAttempts} intento(s)."
                    }
                    is PinVerifyResult.LockedOut -> {
                        isVerifying = false
                        enteredPin = ""
                        lockoutSeconds = result.remainingSeconds
                        errorMsg = "Demasiados intentos. Espera ${result.remainingSeconds} s."
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 420.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 20.dp),
            ) {
                MagallSetLogo(
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "INGRESA TU PIN",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                if (!userDisplayName.isNullOrBlank() || !userEmail.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            if (!userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userPhotoUrl,
                                    contentDescription = "Foto de perfil de Google",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = userEmail?.takeIf { it.isNotBlank() } ?: userDisplayName.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
                PinDotsRow(
                    filledCount = enteredPin.length,
                    isError = errorMsg != null,
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(36.dp),
                ) {
                    when {
                        isVerifying -> CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        lockoutSeconds > 0 -> Text(
                            text = "Demasiados intentos. Espera $lockoutSeconds s.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        errorMsg != null -> Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        else -> Text(
                            text = "Tu cuenta de Google ya está vinculada.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            PinKeypad(
                enabled = !isVerifying && lockoutSeconds == 0,
                onDigit = { digit ->
                    if (enteredPin.length < 4) {
                        errorMsg = null
                        val updated = enteredPin + digit
                        enteredPin = updated
                        if (updated.length == 4) submitPin(updated)
                    }
                },
                onBackspace = {
                    if (enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                        errorMsg = null
                    }
                },
            )

            TextButton(
                onClick = onUseOtherAccount,
                modifier = Modifier.testTag("pin_use_other_account"),
            ) {
                Text(
                    text = "¿Olvidaste tu PIN? Entrar con otra cuenta de Google",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private enum class PinSetupStep {
    VERIFY_CURRENT,
    CREATE_NEW,
    CONFIRM_NEW,
}

@Composable
fun PinSetupDialog(
    action: PinDialogAction,
    onVerifyCurrent: suspend (String) -> PinVerifyResult,
    onSaveNewPin: suspend (String) -> Unit,
    onDisablePin: suspend () -> Unit,
    onDismiss: () -> Unit,
    onCompleted: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var step by remember(action) {
        mutableStateOf(
            when (action) {
                PinDialogAction.ENABLE -> PinSetupStep.CREATE_NEW
                PinDialogAction.CHANGE, PinDialogAction.DISABLE -> PinSetupStep.VERIFY_CURRENT
            }
        )
    }
    var firstPin by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds -= 1
            if (lockoutSeconds == 0) errorMsg = null
        }
    }

    val title = when (step) {
        PinSetupStep.VERIFY_CURRENT -> if (action == PinDialogAction.DISABLE) "CONFIRMAR PIN ACTUAL" else "VERIFICAR PIN ACTUAL"
        PinSetupStep.CREATE_NEW -> if (action == PinDialogAction.CHANGE) "NUEVO PIN DE 4 DÍGITOS" else "CREAR PIN DE 4 DÍGITOS"
        PinSetupStep.CONFIRM_NEW -> "CONFIRMA TU PIN"
    }
    val subtitle = when (step) {
        PinSetupStep.VERIFY_CURRENT -> if (action == PinDialogAction.DISABLE) {
            "Ingresa tu PIN actual para desactivarlo."
        } else {
            "Ingresa tu PIN actual para elegir uno nuevo."
        }
        PinSetupStep.CREATE_NEW -> "Úsalo para abrir MagallSet rápido sin volver a elegir tu correo."
        PinSetupStep.CONFIRM_NEW -> "Vuelve a escribir los mismos 4 dígitos."
    }

    val handleCompletePin: (String) -> Unit = { pin ->
        if (!isBusy && lockoutSeconds == 0) {
            when (step) {
                PinSetupStep.VERIFY_CURRENT -> {
                    isBusy = true
                    scope.launch {
                        when (val result = onVerifyCurrent(pin)) {
                            PinVerifyResult.Success -> {
                                if (action == PinDialogAction.DISABLE) {
                                    onDisablePin()
                                    isBusy = false
                                    onCompleted("PIN desactivado.")
                                } else {
                                    isBusy = false
                                    enteredPin = ""
                                    errorMsg = null
                                    step = PinSetupStep.CREATE_NEW
                                }
                            }
                            is PinVerifyResult.Wrong -> {
                                isBusy = false
                                enteredPin = ""
                                errorMsg = "PIN incorrecto. Te quedan ${result.remainingAttempts} intento(s)."
                            }
                            is PinVerifyResult.LockedOut -> {
                                isBusy = false
                                enteredPin = ""
                                lockoutSeconds = result.remainingSeconds
                                errorMsg = "Demasiados intentos. Espera ${result.remainingSeconds} s."
                            }
                        }
                    }
                }
                PinSetupStep.CREATE_NEW -> {
                    firstPin = pin
                    enteredPin = ""
                    errorMsg = null
                    step = PinSetupStep.CONFIRM_NEW
                }
                PinSetupStep.CONFIRM_NEW -> {
                    if (pin == firstPin) {
                        isBusy = true
                        scope.launch {
                            onSaveNewPin(pin)
                            isBusy = false
                            onCompleted(
                                if (action == PinDialogAction.CHANGE) {
                                    "PIN actualizado correctamente."
                                } else {
                                    "PIN activado. La próxima vez abrirás la app con tu PIN."
                                }
                            )
                        }
                    } else {
                        firstPin = ""
                        enteredPin = ""
                        errorMsg = "Los códigos no coinciden. Inténtalo de nuevo."
                        step = PinSetupStep.CREATE_NEW
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Spacer(Modifier.size(48.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pin_dialog_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar",
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(22.dp))
                PinDotsRow(
                    filledCount = enteredPin.length,
                    isError = errorMsg != null,
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(34.dp),
                ) {
                    when {
                        isBusy -> CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        lockoutSeconds > 0 -> Text(
                            text = "Espera $lockoutSeconds s antes de volver a intentar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        errorMsg != null -> Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                PinKeypad(
                    enabled = !isBusy && lockoutSeconds == 0,
                    onDigit = { digit ->
                        if (enteredPin.length < 4) {
                            errorMsg = null
                            val updated = enteredPin + digit
                            enteredPin = updated
                            if (updated.length == 4) handleCompletePin(updated)
                        }
                    },
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                            errorMsg = null
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PinDotsRow(
    filledCount: Int,
    isError: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { index ->
            val filled = index < filledCount
            val size by animateDpAsState(
                targetValue = if (filled) 16.dp else 13.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pinDotSize",
            )
            val color by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                label = "pinDotColor",
            )
            Box(
                modifier = Modifier
                    .size(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun PinKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "DEL"),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(68.dp))
                        "DEL" -> Surface(
                            onClick = onBackspace,
                            enabled = enabled,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("pin_key_backspace"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                    contentDescription = "Borrar dígito",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        else -> Surface(
                            onClick = { onDigit(key) },
                            enabled = enabled,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("pin_key_$key"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
