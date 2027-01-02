package com.example.ui.studio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DriveAboutInfo
import com.example.data.DriveUnauthorizedException
import com.example.data.GoogleDriveService
import com.example.data.PhotoAspect
import com.example.data.PhotoSession
import com.example.data.PhotographerProfile
import com.example.data.PresentationStyle
import com.example.data.SessionCategory
import com.example.data.SessionPhoto
import com.example.data.StudioRepository
import com.example.data.ThemePreference
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.WebCatalogExporter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String,
    private val themePreferences: ThemePreferences,
    private val driveService: GoogleDriveService = GoogleDriveService(),
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _driveAuthRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val driveAuthRequests: SharedFlow<Unit> = _driveAuthRequests.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _uploadProgress = MutableStateFlow<String?>(null)
    val uploadProgress: StateFlow<String?> = _uploadProgress.asStateFlow()

    private val _selectedSessionId = MutableStateFlow<String?>(null)
    val selectedSessionId: StateFlow<String?> = _selectedSessionId.asStateFlow()

    // Short-lived Google Drive OAuth access token kept strictly in memory (never written to disk).
    private val _driveAccessToken = MutableStateFlow<String?>(null)
    val driveConnected: StateFlow<Boolean> = _driveAccessToken
        .map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _driveAbout = MutableStateFlow<DriveAboutInfo?>(null)
    val driveAbout: StateFlow<DriveAboutInfo?> = _driveAbout.asStateFlow()

    private var pendingDriveAction: (() -> Unit)? = null

    val profileState: StateFlow<UiState<PhotographerProfile?>> =
        repository.observeProfile(currentUserId)
            .map<PhotographerProfile?, UiState<PhotographerProfile?>> { profile ->
                if (profile != null) {
                    themePreferences.setThemePreference(profile.themeEnum)
                    themePreferences.setPresentationStyle(profile.styleEnum)
                }
                UiState.Success(profile)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "No se pudo cargar el perfil del estudio."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val sessionsState: StateFlow<UiState<List<PhotoSession>>> =
        repository.observeSessions(currentUserId)
            .map<List<PhotoSession>, UiState<List<PhotoSession>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "No se pudieron cargar las sesiones."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val photosState: StateFlow<UiState<List<SessionPhoto>>> =
        _selectedSessionId.flatMapLatest { sessionId ->
            if (sessionId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observePhotos(currentUserId, sessionId)
                    .map<List<SessionPhoto>, UiState<List<SessionPhoto>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        emit(UiState.Error(root.message ?: "No se pudieron cargar las fotografías."))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    fun selectSession(sessionId: String?) {
        _selectedSessionId.value = sessionId
    }

    fun requestDriveAuthorization(afterAuthorized: (() -> Unit)? = null) {
        if (afterAuthorized != null) {
            pendingDriveAction = afterAuthorized
        }
        _driveAuthRequests.tryEmit(Unit)
    }

    fun onDriveAuthorized(accessToken: String, notifyUser: Boolean = false) {
        _driveAccessToken.value = accessToken
        refreshDriveQuota(notifyUser)
        val pending = pendingDriveAction
        pendingDriveAction = null
        pending?.invoke()
    }

    fun onDriveAuthCancelledOrFailed(message: String? = null) {
        pendingDriveAction = null
        if (!message.isNullOrBlank()) {
            _messages.tryEmit(message)
        }
    }

    fun clearDriveSession() {
        pendingDriveAction = null
        _driveAccessToken.value = null
        _driveAbout.value = null
    }

    fun refreshDriveQuota(notifyOnSuccess: Boolean = false) {
        val token = _driveAccessToken.value ?: return
        viewModelScope.launch {
            driveService.getAboutInfo(token)
                .onSuccess { info ->
                    _driveAbout.value = info
                    if (notifyOnSuccess) {
                        _messages.tryEmit("Google Drive conectado (${info.email}).")
                    }
                }
                .onFailure { err ->
                    if (err is DriveUnauthorizedException) {
                        clearDriveSession()
                        _messages.tryEmit("Tu permiso de Google Drive expiró. Conéctalo de nuevo.")
                    } else if (notifyOnSuccess) {
                        _messages.tryEmit(err.message ?: "No se pudo consultar tu espacio en Google Drive.")
                    }
                }
        }
    }

    fun setThemePreference(theme: ThemePreference, currentProfile: PhotographerProfile?) {
        viewModelScope.launch {
            themePreferences.setThemePreference(theme)
            repository.updateThemeAndStyleQuick(
                hasProfile = currentProfile != null,
                fallbackStudioName = "MagallSet",
                theme = theme,
                currentProfile = currentProfile,
            ).onFailure {
                _messages.tryEmit(it.message ?: "No se pudo guardar el tema en tu cuenta Google.")
            }
        }
    }

    fun setDefaultPresentationStyle(style: PresentationStyle, currentProfile: PhotographerProfile?) {
        viewModelScope.launch {
            themePreferences.setPresentationStyle(style)
            repository.updateThemeAndStyleQuick(
                hasProfile = currentProfile != null,
                fallbackStudioName = "MagallSet",
                style = style,
                currentProfile = currentProfile,
            ).onFailure {
                _messages.tryEmit(it.message ?: "No se pudo actualizar el estilo.")
            }
        }
    }

    fun saveProfile(
        studioName: String,
        tagline: String?,
        contactEmail: String?,
        instagramHandle: String?,
        websiteUrl: String?,
        defaultStyle: PresentationStyle,
        themePreference: ThemePreference,
        isExisting: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            themePreferences.setThemePreference(themePreference)
            themePreferences.setPresentationStyle(defaultStyle)
            repository.saveProfile(
                studioName = studioName,
                tagline = tagline,
                contactEmail = contactEmail,
                instagramHandle = instagramHandle,
                websiteUrl = websiteUrl,
                defaultStyle = defaultStyle,
                themePreference = themePreference,
                isExistingHint = isExisting,
            ).onSuccess {
                _messages.tryEmit("Perfil del estudio guardado en tu cuenta de Google.")
            }.onFailure {
                _messages.tryEmit(it.message ?: "Error al guardar el perfil.")
            }
            _isBusy.value = false
        }
    }

    fun createSession(
        title: String,
        clientName: String,
        category: SessionCategory,
        style: PresentationStyle,
        sessionDate: String,
        description: String?,
        coverImageUrl: String,
        externalCatalogUrl: String?,
        sets: List<String>,
        shareCode: String,
        published: Boolean,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSession(
                title = title,
                clientName = clientName,
                category = category,
                style = style,
                sessionDate = sessionDate,
                description = description,
                coverImageUrl = coverImageUrl,
                externalCatalogUrl = externalCatalogUrl,
                sets = sets,
                shareCodeInput = shareCode,
                published = published,
            ).onSuccess { id ->
                _messages.tryEmit("Sesión \"$title\" creada.")
                onCreated(id)
            }.onFailure {
                _messages.tryEmit(it.message ?: "Error al crear la sesión.")
            }
            _isBusy.value = false
        }
    }

    fun updateSession(
        sessionId: String,
        title: String,
        clientName: String,
        category: SessionCategory,
        style: PresentationStyle,
        sessionDate: String,
        description: String?,
        coverImageUrl: String,
        externalCatalogUrl: String?,
        sets: List<String>,
        shareCode: String,
        published: Boolean,
        onUpdated: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateSession(
                sessionId = sessionId,
                title = title,
                clientName = clientName,
                category = category,
                style = style,
                sessionDate = sessionDate,
                description = description,
                coverImageUrl = coverImageUrl,
                externalCatalogUrl = externalCatalogUrl,
                sets = sets,
                shareCodeInput = shareCode,
                published = published,
            ).onSuccess {
                _messages.tryEmit("Sesión actualizada.")
                onUpdated()
            }.onFailure {
                _messages.tryEmit(it.message ?: "Error al actualizar la sesión.")
            }
            _isBusy.value = false
        }
    }

    fun updateSessionStyle(sessionId: String, style: PresentationStyle) {
        viewModelScope.launch {
            repository.updateSessionStyle(sessionId, style)
                .onSuccess { _messages.tryEmit("Estilo actualizado a ${style.displayName}.") }
                .onFailure { _messages.tryEmit(it.message ?: "No se pudo cambiar el estilo.") }
        }
    }

    fun deleteSession(sessionId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val token = _driveAccessToken.value
            if (!token.isNullOrBlank()) {
                driveService.trashSessionFolder(token, sessionId)
            }
            repository.deleteSession(sessionId)
                .onSuccess {
                    if (_selectedSessionId.value == sessionId) _selectedSessionId.value = null
                    _messages.tryEmit("Sesión eliminada.")
                    onDeleted()
                }
                .onFailure { _messages.tryEmit(it.message ?: "No se pudo eliminar la sesión.") }
            _isBusy.value = false
        }
    }

    fun addPhoto(
        session: PhotoSession,
        title: String,
        setName: String,
        imageUrl: String,
        aspect: PhotoAspect,
        caption: String?,
        cameraMeta: String?,
        currentPhotosSize: Int,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addPhoto(
                sessionId = session.id,
                title = title,
                setName = setName,
                imageUrl = imageUrl,
                aspect = aspect,
                caption = caption,
                cameraMeta = cameraMeta,
                sortOrder = currentPhotosSize.toLong(),
            ).onSuccess {
                _messages.tryEmit("Foto añadida a $setName.")
            }.onFailure {
                _messages.tryEmit(it.message ?: "No se pudo añadir la foto.")
            }
            _isBusy.value = false
        }
    }

    /**
     * Uploads picked images strictly into the photographer's own Google Drive
     * (`Mi unidad / MagallSet / <Sesión>`), shares the folder by link for clients,
     * and stores the Drive image links in the session.
     */
    fun addPickedLocalPhotos(
        context: Context,
        session: PhotoSession,
        uriStrings: List<String>,
        setName: String,
        existingCount: Int,
    ) {
        val appContext = context.applicationContext
        val token = _driveAccessToken.value
        if (token.isNullOrBlank()) {
            _messages.tryEmit("Autoriza tu Google Drive para guardar las fotos en tu propio espacio.")
            requestDriveAuthorization {
                addPickedLocalPhotos(appContext, session, uriStrings, setName, existingCount)
            }
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            _uploadProgress.value = "Preparando carpeta en tu Google Drive..."
            try {
                val folder = driveService.getOrCreateSessionFolder(
                    accessToken = token,
                    sessionId = session.id,
                    sessionTitle = session.title,
                )
                var uploaded = 0
                var firstUploadedUrl: String? = null
                uriStrings.forEachIndexed { idx, uri ->
                    _uploadProgress.value = "Subiendo ${idx + 1} de ${uriStrings.size} a Google Drive..."
                    val fileNum = existingCount + idx + 1
                    val upload = driveService.uploadImageFromUri(
                        context = appContext,
                        accessToken = token,
                        folderId = folder.folderId,
                        uriString = uri,
                        fileName = "${session.shareCode.ifBlank { "foto" }}_$fileNum.jpg",
                        sessionId = session.id,
                    )
                    if (firstUploadedUrl == null) firstUploadedUrl = upload.thumbnailUrl
                    val saved = repository.addPhoto(
                        sessionId = session.id,
                        title = "Foto $fileNum",
                        setName = setName,
                        imageUrl = upload.thumbnailUrl,
                        aspect = PhotoAspect.LANDSCAPE,
                        caption = "Guardada en Google Drive",
                        cameraMeta = "Google Drive",
                        sortOrder = (existingCount + idx).toLong(),
                    )
                    if (saved.isSuccess) uploaded++
                }
                val newCover = if (session.coverImageUrl.startsWith("preset:")) firstUploadedUrl else null
                val linkToSave = if (session.externalCatalogUrl.isNullOrBlank()) folder.webViewLink else session.externalCatalogUrl
                repository.updateSessionDriveLinks(
                    sessionId = session.id,
                    externalCatalogUrl = linkToSave,
                    newCoverImageUrl = newCover,
                )
                refreshDriveQuota(notifyOnSuccess = false)
                _messages.tryEmit("$uploaded ${if (uploaded == 1) "foto guardada" else "fotos guardadas"} en tu Google Drive.")
            } catch (e: DriveUnauthorizedException) {
                clearDriveSession()
                _messages.tryEmit("Tu sesión de Google Drive expiró. Autorízala de nuevo para subir las fotos.")
                requestDriveAuthorization {
                    addPickedLocalPhotos(appContext, session, uriStrings, setName, existingCount)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "No se pudieron subir las fotos a Google Drive.")
            } finally {
                _uploadProgress.value = null
                _isBusy.value = false
            }
        }
    }

    /**
     * Generates the standalone editorial HTML5 catalog and saves it inside the
     * photographer's own Google Drive session folder so clients can view it online.
     */
    fun publishCatalogToDrive(
        context: Context,
        session: PhotoSession,
        photos: List<SessionPhoto>,
        studioName: String,
        style: PresentationStyle,
        isDark: Boolean,
        onPublished: (folderUrl: String) -> Unit = {},
    ) {
        val appContext = context.applicationContext
        val token = _driveAccessToken.value
        if (token.isNullOrBlank()) {
            _messages.tryEmit("Conecta tu Google Drive para guardar el catálogo en tu espacio.")
            requestDriveAuthorization {
                publishCatalogToDrive(appContext, session, photos, studioName, style, isDark, onPublished)
            }
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            _uploadProgress.value = "Guardando catálogo web en tu Google Drive..."
            try {
                val folder = driveService.getOrCreateSessionFolder(
                    accessToken = token,
                    sessionId = session.id,
                    sessionTitle = session.title,
                )
                val html = WebCatalogExporter.buildHtml(
                    context = appContext,
                    session = session.copy(externalCatalogUrl = folder.webViewLink),
                    photos = photos,
                    studioName = studioName,
                    style = style,
                    isDark = isDark,
                )
                val catalogUpload = driveService.uploadHtmlCatalog(
                    accessToken = token,
                    folderId = folder.folderId,
                    fileName = "catalogo_${session.shareCode.ifBlank { "galeria" }}.html",
                    htmlContent = html,
                    sessionId = session.id,
                )
                val directCatalogUrl = catalogUpload.webViewLink
                repository.updateSessionDriveLinks(
                    sessionId = session.id,
                    externalCatalogUrl = directCatalogUrl,
                )
                refreshDriveQuota(notifyOnSuccess = false)
                _messages.tryEmit("Catálogo listo. Enlace directo generado en tu Google Drive.")
                onPublished(directCatalogUrl)
            } catch (e: DriveUnauthorizedException) {
                clearDriveSession()
                _messages.tryEmit("Tu permiso de Google Drive expiró. Conéctalo de nuevo.")
                requestDriveAuthorization {
                    publishCatalogToDrive(appContext, session, photos, studioName, style, isDark, onPublished)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "No se pudo subir el catálogo a Google Drive.")
            } finally {
                _uploadProgress.value = null
                _isBusy.value = false
            }
        }
    }

    fun togglePhotoFavorite(
        sessionId: String,
        photo: SessionPhoto,
    ) {
        val nextFav = !photo.clientFavorite
        viewModelScope.launch {
            repository.togglePhotoFavorite(
                sessionId = sessionId,
                photoId = photo.id,
                requestedFavorite = nextFav,
            ).onFailure {
                _messages.tryEmit(it.message ?: "No se pudo actualizar favorita.")
            }
        }
    }

    fun deletePhoto(
        sessionId: String,
        photo: SessionPhoto,
    ) {
        viewModelScope.launch {
            val token = _driveAccessToken.value
            val driveFileId = GoogleDriveService.extractDriveFileId(photo.imageUrl)
            if (!token.isNullOrBlank() && driveFileId != null) {
                driveService.deleteFile(token, driveFileId)
            }
            repository.deletePhoto(
                sessionId = sessionId,
                photoId = photo.id,
            ).onSuccess {
                _messages.tryEmit("Fotografía eliminada.")
            }.onFailure {
                _messages.tryEmit(it.message ?: "No se pudo eliminar la fotografía.")
            }
        }
    }

    fun loadSampleCollection() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSampleCollection()
                .onSuccess {
                    _messages.tryEmit("Colección de muestra \"Villa Travertino\" creada.")
                }
                .onFailure {
                    _messages.tryEmit(it.message ?: "No se pudo crear la muestra.")
                }
            _isBusy.value = false
        }
    }
}
