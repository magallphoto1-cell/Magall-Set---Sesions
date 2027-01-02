package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DriveAboutInfo
import com.example.data.PhotographerProfile
import com.example.data.PinVerifyResult
import com.example.data.PresentationStyle
import com.example.data.ThemePreference
import com.example.ui.auth.PinDialogAction
import com.example.ui.auth.PinSetupDialog
import com.example.ui.components.MagallSetLogo
import com.example.ui.components.ThemeSegmentedControl
import java.util.Locale

@Composable
fun StudioSettingsScreen(
    profile: PhotographerProfile?,
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    driveConnected: Boolean,
    driveAbout: DriveAboutInfo?,
    currentTheme: ThemePreference,
    currentStyle: PresentationStyle,
    isBusy: Boolean,
    onConnectDrive: () -> Unit,
    onRefreshDriveQuota: () -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSaveProfile: (
        studioName: String,
        tagline: String?,
        contactEmail: String?,
        instagramHandle: String?,
        websiteUrl: String?,
        defaultStyle: PresentationStyle,
        themePreference: ThemePreference,
        isExisting: Boolean,
    ) -> Unit,
    pinEnabled: Boolean,
    onVerifyPin: suspend (String) -> PinVerifyResult,
    onSavePin: suspend (String) -> Unit,
    onDisablePin: suspend () -> Unit,
    onLockNow: () -> Unit,
    onPinFeedback: (String) -> Unit,
    onOpenLegal: (LegalPolicyTab) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activePinDialog by remember { mutableStateOf<PinDialogAction?>(null) }
    var studioName by remember { mutableStateOf(profile?.studioName ?: userDisplayName?.ifBlank { "MagallSet" } ?: "MagallSet") }
    var tagline by remember { mutableStateOf(profile?.tagline ?: "Fotografía Editorial & Colecciones Digitales") }
    var contactEmail by remember { mutableStateOf(profile?.contactEmail ?: userEmail ?: "") }
    var instagram by remember { mutableStateOf(profile?.instagramHandle ?: "") }
    var website by remember { mutableStateOf(profile?.websiteUrl ?: "") }

    LaunchedEffect(profile?.id, profile?.updatedAt) {
        if (profile != null) {
            studioName = profile.studioName
            tagline = profile.tagline ?: ""
            contactEmail = profile.contactEmail ?: userEmail ?: ""
            instagram = profile.instagramHandle ?: ""
            website = profile.websiteUrl ?: ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            // Google Profile header
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!userPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userPhotoUrl,
                        contentDescription = "Foto de perfil de Google",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MagallSetLogo(
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userDisplayName?.takeIf { it.isNotBlank() } ?: "AJUSTES DEL ESTUDIO",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = userEmail ?: "Cuenta Google vinculada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Personal Google Drive Storage Card
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (driveConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drive_settings_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (driveConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = if (driveConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (driveConnected) "Google Drive conectado" else "Tu espacio en Google Drive",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (driveConnected) "Carpeta: Mi unidad / MagallSet"
                                else "Guarda todas tus fotos directamente en tu cuenta de Google.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (driveConnected && driveAbout != null) {
                        Spacer(Modifier.height(12.dp))
                        val usedText = String.format(Locale.US, "%.2f GB", driveAbout.usageGb)
                        val limitText = driveAbout.limitGb?.let { String.format(Locale.US, " de %.1f GB", it) } ?: ""
                        LinearProgressIndicator(
                            progress = { driveAbout.usageFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Espacio usado: $usedText$limitText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    if (driveConnected) {
                        OutlinedButton(
                            onClick = onRefreshDriveQuota,
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("drive_refresh_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ACTUALIZAR ESPACIO EN DRIVE")
                        }
                    } else {
                        Button(
                            onClick = onConnectDrive,
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("drive_connect_button"),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("CONECTAR MI GOOGLE DRIVE")
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "APARIENCIA (CLARO / OSCURO)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            ThemeSegmentedControl(
                selected = currentTheme,
                onSelect = onSelectTheme,
            )

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(20.dp))

            Text(
                text = "IDENTIDAD DEL ESTUDIO",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = studioName,
                onValueChange = { studioName = it.take(60) },
                label = { Text("Nombre del estudio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("settings_studio_name"),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it.take(120) },
                label = { Text("Lema o subtítulo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = contactEmail,
                onValueChange = { contactEmail = it.take(120) },
                label = { Text("Correo de contacto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = instagram,
                onValueChange = { instagram = it.take(60) },
                label = { Text("Instagram (ej. @magallset)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = website,
                onValueChange = { website = it.take(250) },
                label = { Text("Sitio web o portafolio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSaveProfile(
                        studioName.ifBlank { "MagallSet" },
                        tagline,
                        contactEmail,
                        instagram,
                        website,
                        currentStyle,
                        currentTheme,
                        profile != null,
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("settings_save_button"),
            ) {
                Text("GUARDAR EN MI CUENTA DE GOOGLE")
            }

            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Todo bajo tu propia cuenta de Google",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "MagallSet únicamente accede a la carpeta que crea en tu Google Drive para organizar tus sesiones, subir tus fotografías y compartir catálogos con tus clientes sin necesidad de instalar la app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "ACCESO RÁPIDO CON PIN",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (pinEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_pin_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (pinEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = if (pinEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pinEnabled) "PIN de 4 dígitos activo" else "Abrir con PIN en vez de tu correo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (pinEnabled) {
                                    "Al reabrir la app ingresarás solo tu PIN. Tu sesión de Google se mantiene vinculada."
                                } else {
                                    "No necesitas volver a elegir tu correo cada vez. Activa un PIN para entrar rápido y seguro."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (pinEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onLockNow,
                                shape = RoundedCornerShape(2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_pin_lock_now_button"),
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("BLOQUEAR AHORA CON PIN")
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = { activePinDialog = PinDialogAction.CHANGE },
                                    shape = RoundedCornerShape(2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_pin_change_button"),
                                ) {
                                    Text("CAMBIAR PIN")
                                }
                                OutlinedButton(
                                    onClick = { activePinDialog = PinDialogAction.DISABLE },
                                    shape = RoundedCornerShape(2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_pin_disable_button"),
                                ) {
                                    Text("DESACTIVAR")
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { activePinDialog = PinDialogAction.ENABLE },
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_pin_enable_button"),
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ACTIVAR PIN DE 4 DÍGITOS")
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "LEGAL Y SEGURIDAD",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    LegalMenuRow(
                        icon = Icons.Outlined.Shield,
                        title = "Política de seguridad",
                        subtitle = "Permisos de Google Drive, cifrado y privacidad",
                        testTag = "settings_legal_security",
                        onClick = { onOpenLegal(LegalPolicyTab.SECURITY) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LegalMenuRow(
                        icon = Icons.Outlined.Cookie,
                        title = "Política de cookies",
                        subtitle = "Sin cookies de seguimiento; banner no requerido",
                        testTag = "settings_legal_cookies",
                        onClick = { onOpenLegal(LegalPolicyTab.COOKIES) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LegalMenuRow(
                        icon = Icons.Outlined.Description,
                        title = "Términos y condiciones",
                        subtitle = "Propiedad intelectual, enlaces y uso aceptable",
                        testTag = "settings_legal_terms",
                        onClick = { onOpenLegal(LegalPolicyTab.TERMS) },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("CERRAR SESIÓN")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    val dialogAction = activePinDialog
    if (dialogAction != null) {
        PinSetupDialog(
            action = dialogAction,
            onVerifyCurrent = onVerifyPin,
            onSaveNewPin = onSavePin,
            onDisablePin = onDisablePin,
            onDismiss = { activePinDialog = null },
            onCompleted = { msg ->
                activePinDialog = null
                onPinFeedback(msg)
            },
        )
    }
}

@Composable
private fun LegalMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = "Abrir $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
