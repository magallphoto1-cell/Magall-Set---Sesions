package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PresetMedia
import com.example.data.ThemePreference
import com.example.ui.components.PhotoImage

@Composable
fun WelcomeScreen(
    themePreference: ThemePreference,
    onToggleTheme: () -> Unit,
    onGetStarted: () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> systemDark
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PhotoImage(
            url = PresetMedia.HERO_EDITORIAL,
            contentDescription = "Bienvenida MagallSet",
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.68f),
                            Color.Black.copy(alpha = 0.92f),
                        )
                    )
                )
        )

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .testTag("welcome_theme_toggle"),
        ) {
            Icon(
                imageVector = if (resolvedDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = "Cambiar modo claro u oscuro",
                tint = Color.White,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Spacer(Modifier.weight(1f, fill = true))

            Icon(
                painter = painterResource(R.drawable.ic_magallset_logo),
                contentDescription = "Logotipo MagallSet",
                tint = Color.White,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "BIENVENIDO A MAGALLSET",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFE6C387),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "De fotógrafos\npara fotógrafos",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Nació para entregar tus sesiones de forma estética y profesional sin pagar una nube costosa cada mes. Todo se guarda en tu propio Google Drive, y tus clientes solo abren un enlace en su navegador.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Black.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(18.dp),
                ) {
                    Text(
                        text = "¿CÓMO FUNCIONA?",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFE6C387),
                    )
                    WelcomeStepRow(
                        number = "1",
                        icon = Icons.Outlined.CloudQueue,
                        title = "Conecta tu Google Drive",
                        description = "Entras una sola vez con tu cuenta y tus fotos se ordenan en tu propia nube.",
                    )
                    WelcomeStepRow(
                        number = "2",
                        icon = Icons.Outlined.Palette,
                        title = "Arma galerías con estilo",
                        description = "Sube sesiones y elige entre 5 estilos editoriales en modo claro u oscuro.",
                    )
                    WelcomeStepRow(
                        number = "3",
                        icon = Icons.Outlined.Share,
                        title = "Entrega en un toque",
                        description = "Comparte el enlace o catálogo web interactivo sin que el cliente instale la app.",
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Tip: tras entrar la primera vez podrás activar un PIN de 4 dígitos en Ajustes para abrir la app al instante sin volver a usar tu correo.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.76f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onGetStarted,
                shape = RoundedCornerShape(2.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF121214),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("welcome_start_button"),
            ) {
                Text(
                    text = "EMPEZAR",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun WelcomeStepRow(
    number: String,
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFE6C387).copy(alpha = 0.18f),
            border = BorderStroke(1.dp, Color(0xFFE6C387).copy(alpha = 0.55f)),
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFE6C387),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )
        }
    }
}
