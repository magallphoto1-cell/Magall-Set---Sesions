package com.example.ui.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class LegalPolicyTab(
    val label: String,
    val title: String,
    val icon: ImageVector,
) {
    SECURITY(
        label = "Seguridad",
        title = "Política de seguridad",
        icon = Icons.Outlined.Shield,
    ),
    COOKIES(
        label = "Cookies",
        title = "Política de cookies",
        icon = Icons.Outlined.Cookie,
    ),
    TERMS(
        label = "Términos",
        title = "Términos y condiciones",
        icon = Icons.Outlined.Description,
    ),
}

@Composable
fun LegalPoliciesScreen(
    initialTab: LegalPolicyTab = LegalPolicyTab.SECURITY,
    studioName: String = "MagallSet",
    contactEmail: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val scrollState = rememberScrollState()

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("legal_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedTab.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${studioName.ifBlank { "MagallSet" }} · Actualizado: 1 de enero de 2027",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Editorial underline tabs matching the gallery experience
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LegalPolicyTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { selectedTab = tab }
                                .padding(top = 8.dp)
                                .testTag("legal_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = tab.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (active) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (active) 2.dp else 1.dp)
                                    .background(
                                        if (active) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                when (selectedTab) {
                    LegalPolicyTab.SECURITY -> SecurityPolicyContent(
                        studioName = studioName.ifBlank { "MagallSet" },
                        contactEmail = contactEmail,
                    )
                    LegalPolicyTab.COOKIES -> CookiePolicyContent(
                        studioName = studioName.ifBlank { "MagallSet" },
                    )
                    LegalPolicyTab.TERMS -> TermsAndConditionsContent(
                        studioName = studioName.ifBlank { "MagallSet" },
                        contactEmail = contactEmail,
                    )
                }

                Spacer(Modifier.height(20.dp))
                LegalDisclaimerCard()
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun SecurityPolicyContent(
    studioName: String,
    contactEmail: String?,
) {
    StatusBannerCard(
        icon = Icons.Outlined.GppGood,
        title = "Tus fotos permanecen en tu propio Google Drive",
        body = "$studioName aplica el principio de mínimo privilegio: solicita únicamente los permisos necesarios para autenticar tu cuenta de Google y administrar las carpetas que la propia aplicación crea.",
    )

    Spacer(Modifier.height(18.dp))

    PolicySectionCard(
        number = "01",
        title = "Responsable y alcance",
        body = "Esta política de seguridad y privacidad describe cómo $studioName protege la información de los fotógrafos que gestionan sesiones y de los clientes que visualizan los catálogos compartidos.",
    )
    PolicySectionCard(
        number = "02",
        title = "Datos que tratamos",
        bullets = listOf(
            "Perfil de Google: nombre visible, correo electrónico y foto de perfil proporcionados al iniciar sesión con Google.",
            "Identidad del estudio: nombre comercial, lema, correo de contacto, Instagram y sitio web que decidas guardar.",
            "Metadatos de sesiones: título, cliente, categoría, fecha, estilo visual, sets, enlaces y conteo de favoritas.",
            "Fotografías y catálogos HTML: se almacenan directamente en tu cuenta de Google Drive dentro de Mi unidad / MagallSet.",
        ),
    )
    PolicySectionCard(
        number = "03",
        title = "Autenticación y permisos de Google",
        bullets = listOf(
            "Inicio de sesión mediante Google Identity / Credential Manager vinculado a Firebase Authentication.",
            "Permiso restringido de Google Drive (drive.file): la app solo accede a los archivos y carpetas que ella misma crea; no puede leer el resto de tu unidad.",
            "El token temporal de acceso a Google Drive se conserva únicamente en memoria RAM mientras usas la app: nunca se guarda en disco, preferencias locales ni en la base de datos.",
            "Si activas el PIN opcional de 4 dígitos, nunca se almacena en texto plano: se guarda únicamente un hash cifrado con sal aleatoria (PBKDF2-HMAC-SHA256) y bloqueo temporal tras varios intentos fallidos.",
            "Al cerrar sesión o cuando Google devuelve un error de autorización (HTTP 401), el token se elimina de inmediato.",
        ),
    )
    PolicySectionCard(
        number = "04",
        title = "Aislamiento de base de datos y cifrado",
        bullets = listOf(
            "Toda comunicación con Firebase y Google Drive se realiza mediante canales cifrados HTTPS/TLS.",
            "Las reglas de seguridad de Cloud Firestore niegan cualquier acceso por defecto y permiten leer o modificar registros únicamente a la cuenta propietaria autenticada.",
            "Cada documento valida tipos, longitudes máximas e inmutabilidad de su identificador de usuario y fecha de creación.",
        ),
    )
    PolicySectionCard(
        number = "05",
        title = "Permisos de Android",
        bullets = listOf(
            "Solo declara permisos de red (INTERNET y ACCESS_NETWORK_STATE).",
            "No solicita permisos amplios de galería ni almacenamiento: las imágenes se eligen mediante el selector oficial de fotos de Android sin acceso al resto del dispositivo.",
        ),
    )
    PolicySectionCard(
        number = "06",
        title = "Enlaces compartidos con clientes",
        body = "Al subir un catálogo o una sesión a Google Drive para entregarla a tus clientes, los archivos creados en la carpeta de esa sesión pueden configurarse como accesibles mediante enlace para lectura. Cualquier persona con ese enlace podrá ver las fotografías publicadas. Puedes revocar o eliminar la carpeta en cualquier momento desde la app o desde tu Google Drive.",
    )
    PolicySectionCard(
        number = "07",
        title = "Control, revocación y eliminación de datos",
        bullets = listOf(
            "Al eliminar una sesión o fotografía desde la app, se envía el archivo o carpeta correspondiente a la papelera de tu Google Drive.",
            "Puedes revocar el acceso de MagallSet en cualquier momento desde tu Cuenta de Google → Seguridad → Conexiones con apps de terceros.",
            "Para consultas de seguridad o privacidad, contacta al administrador del estudio${if (!contactEmail.isNullOrBlank()) " en $contactEmail" else " desde el correo configurado en Ajustes"}.",
        ),
    )
}

@Composable
private fun CookiePolicyContent(
    studioName: String,
) {
    StatusBannerCard(
        icon = Icons.Outlined.CheckCircle,
        title = "No se requiere banner de cookies actualmente",
        body = "La auditoría técnica de $studioName confirma que la app Android y el catálogo HTML5 exportado no utilizan cookies propias, identificadores publicitarios, analítica de terceros ni almacenamiento de seguimiento.",
    )

    Spacer(Modifier.height(18.dp))

    PolicySectionCard(
        number = "01",
        title = "¿Usamos cookies en la app Android?",
        body = "No. La aplicación nativa no incluye WebView, Firebase Analytics, Crashlytics, AdMob ni píxeles de marketing. Por tanto, bajo normativas como RGPD/ePrivacy y LSSI-CE, no es necesario mostrar un aviso de consentimiento de cookies dentro de la app mientras se mantenga esta arquitectura.",
    )
    PolicySectionCard(
        number = "02",
        title = "Almacenamiento técnico estrictamente necesario",
        body = "Solo se emplean los siguientes mecanismos locales e indispensables para que la aplicación funcione (exentos de consentimiento previo):",
    )

    TechStorageCard(
        name = "magallset_prefs (DataStore)",
        purpose = "Guarda únicamente tus preferencias visuales en el dispositivo (tema claro/oscuro/sistema, estilo predeterminado), si ya viste la bienvenida, los datos visibles de tu último correo (para continuar en un toque) y, si lo activas, el hash cifrado de tu PIN opcional de 4 dígitos.",
        duration = "Persistente en el dispositivo hasta desinstalar o borrar datos.",
    )
    TechStorageCard(
        name = "Sesión de Firebase Auth / Google",
        purpose = "Mantiene iniciada tu cuenta de Google para proteger el acceso privado a tus colecciones.",
        duration = "Hasta cerrar sesión.",
    )
    TechStorageCard(
        name = "Token OAuth de Google Drive",
        purpose = "Permite subir y organizar tus fotografías en Mi unidad / MagallSet durante la sesión activa.",
        duration = "Solo en memoria RAM; se borra al cerrar la app o la sesión.",
    )

    Spacer(Modifier.height(12.dp))

    PolicySectionCard(
        number = "03",
        title = "Catálogo web HTML5 exportado",
        body = "El archivo HTML5 interactivo que generas para tus clientes no escribe cookies (document.cookie), no usa localStorage ni sessionStorage, y no carga rastreadores. El marcado de favoritas dentro del catálogo web vive únicamente en la memoria de la pestaña mientras permanece abierta.",
    )
    PolicySectionCard(
        number = "04",
        title = "Servicios y enlaces de terceros (Google Drive)",
        body = "Cuando las fotografías o el catálogo se abren en Google Drive, o cuando añades enlaces externos HTTPS (por ejemplo, portafolios o redes sociales), esos servicios pueden aplicar sus propias cookies técnicas o de cuenta conforme a las políticas de Google o de cada proveedor externo.",
    )
    PolicySectionCard(
        number = "05",
        title = "¿Cuándo deberás pedir permiso expreso?",
        bullets = listOf(
            "Si en el futuro agregas herramientas de medición o analítica (como Google Analytics o Firebase Analytics).",
            "Si integras publicidad, remarketing, píxeles sociales (Meta/TikTok) o contenido incrustado de terceros (YouTube, Vimeo, mapas).",
            "Si publicas un sitio web propio con formularios o almacenamiento local para recordar preferencias no esenciales.",
        ),
    )
}

@Composable
private fun TermsAndConditionsContent(
    studioName: String,
    contactEmail: String?,
) {
    StatusBannerCard(
        icon = Icons.Outlined.Lock,
        title = "Condiciones claras para el uso de $studioName",
        body = "Al iniciar sesión o utilizar las galerías y catálogos creados con $studioName, aceptas los siguientes términos de uso.",
    )

    Spacer(Modifier.height(18.dp))

    PolicySectionCard(
        number = "01",
        title = "Objeto del servicio",
        body = "$studioName es una herramienta de organización, presentación y entrega de colecciones fotográficas que permite gestionar sesiones, aplicar estilos visuales, almacenar imágenes en tu propio Google Drive y exportar catálogos web HTML5 para tus clientes.",
    )
    PolicySectionCard(
        number = "02",
        title = "Cuentas y almacenamiento en Google Drive",
        bullets = listOf(
            "El acceso se realiza exclusivamente mediante tu cuenta de Google.",
            "Eres responsable de la seguridad de tu cuenta, del espacio disponible en tu Google Drive y de las tarifas que Google pueda aplicar a tu plan de almacenamiento.",
            "El uso de los servicios de Google también está sujeto a los Términos de Servicio y la Política de Privacidad de Google.",
        ),
    )
    PolicySectionCard(
        number = "03",
        title = "Propiedad intelectual y derechos de imagen",
        bullets = listOf(
            "El fotógrafo o titular de la cuenta conserva el 100% de los derechos de autor sobre las fotografías, textos y marcas que suba o presente.",
            "Declaras contar con las licencias, autorizaciones y consentimientos de imagen necesarios de las personas retratadas antes de subir o compartir una sesión.",
            "Los clientes que reciban un catálogo únicamente obtienen acceso de visualización salvo que exista un acuerdo escrito distinto con el estudio.",
        ),
    )
    PolicySectionCard(
        number = "04",
        title = "Uso aceptable",
        bullets = listOf(
            "No utilizar la app para almacenar o compartir contenido ilegal, difamatorio, que infrinja derechos de autor o sin consentimiento de terceros.",
            "No intentar vulnerar las reglas de seguridad de la base de datos ni acceder a sesiones pertenecientes a otras cuentas.",
            "Cuidar los enlaces compartidos con clientes, ya que cualquier persona con un enlace público de Drive puede visualizar la galería publicada.",
        ),
    )
    PolicySectionCard(
        number = "05",
        title = "Favoritas y disponibilidad del catálogo web",
        body = "El archivo HTML5 exportado funciona sin necesidad de instalar la app, pero las marcas de favoritas realizadas por el cliente dentro de ese archivo local no se sincronizan automáticamente con el servidor; sirven como vista interactiva o referencia para que el cliente comparta su selección.",
    )
    PolicySectionCard(
        number = "06",
        title = "Limitación de responsabilidad y respaldo",
        body = "Aunque aplicamos buenas prácticas de seguridad y almacenamiento en Google Drive, $studioName se ofrece \"tal cual\". Recomendamos conservar siempre copias de seguridad originales de tus sesiones fotográficas en soportes independientes y verificar el enlace antes de enviarlo a cada cliente.",
    )
    PolicySectionCard(
        number = "07",
        title = "Cambios y contacto",
        body = "Estos términos pueden actualizarse para reflejar nuevas funciones o cambios normativos. La fecha de última actualización siempre se mostrará en la parte superior. Para dudas, licencias o solicitudes relacionadas con tus datos, contacta al estudio${if (!contactEmail.isNullOrBlank()) " en $contactEmail" else " mediante el correo registrado en Ajustes"}.",
    )
}

@Composable
private fun StatusBannerCard(
    icon: ImageVector,
    title: String,
    body: String,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(16.dp),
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    number: String,
    title: String,
    body: String? = null,
    bullets: List<String> = emptyList(),
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Spacer(Modifier.height(8.dp))
        if (!body.isNullOrBlank()) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (bullets.isNotEmpty()) {
            if (!body.isNullOrBlank()) Spacer(Modifier.height(6.dp))
            bullets.forEach { bullet ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(vertical = 3.dp),
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun TechStorageCard(
    name: String,
    purpose: String,
    duration: String,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = purpose,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Conservación: $duration",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun LegalDisclaimerCard() {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Aviso informativo: estos apartados reflejan con exactitud la configuración técnica actual de la app y no constituyen asesoría legal formal. Si publicas la app en tiendas o trabajas bajo normativas locales específicas (RGPD, LSSI-CE, CCPA o contratos de imagen), revisa el texto final con un profesional legal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
