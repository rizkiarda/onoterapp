package com.example.ourdraft.presentation.home

import android.accounts.Account
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ourdraft.data.local.AppPreferences
import com.example.ourdraft.data.local.StrokeSerializer
import com.example.ourdraft.domain.model.Note
import com.example.ourdraft.domain.repository.NoteRepository
import com.example.ourdraft.platform.GoogleDriveBackupManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val notes: List<BackupNoteDto> = emptyList(),
    val groups: List<String> = emptyList(),
    val exportedAt: Long = System.currentTimeMillis()
)

@Serializable
data class BackupNoteDto(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val folder: String = "Semua Catatan",
    val isPinned: Boolean = false,
    val bgColorId: String = "glass",
    val bgPatternId: String = "none",
    val checklistJson: String = "[]",
    val strokesJson: String = "[]",
    val linksJson: String = "[]",
    val reminderAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * ViewModel layar Home: pencarian, filter folder/terjadwal, grup kustom, multi-select, & Google Drive Cloud Backup.
 */
class HomeViewModel(
    private val repository: NoteRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val backupJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFolder = MutableStateFlow("Semua")
    val selectedFolder: StateFlow<String> = _selectedFolder.asStateFlow()

    private val _isSelectMode = MutableStateFlow(false)
    val isSelectMode: StateFlow<Boolean> = _isSelectMode.asStateFlow()

    private val _selectedNoteIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedNoteIds: StateFlow<Set<Long>> = _selectedNoteIds.asStateFlow()

    private val _cloudStatus = MutableStateFlow("")
    val cloudStatus: StateFlow<String> = _cloudStatus.asStateFlow()

    private val _signedInEmail = MutableStateFlow<String?>(null)
    val signedInEmail: StateFlow<String?> = _signedInEmail.asStateFlow()

    val customGroups: StateFlow<List<String>> = preferences.customGroups

    val allNotes: StateFlow<List<Note>> = repository.observeNotes("", "Semua")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val folders: StateFlow<List<String>> = combine(
        preferences.customGroups,
        repository.observeFolders()
    ) { savedCustom, fromDb ->
        (listOf("Semua", "Terjadwal") + savedCustom + fromDb).distinct()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = listOf("Semua", "Terjadwal", "Semua Catatan", "Kuliah", "Kerja", "Pribadi")
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val notes: StateFlow<List<Note>> = combine(_searchQuery, _selectedFolder) { query, folder ->
        query to folder
    }.flatMapLatest { (query, folder) ->
        repository.observeNotes(query, folder)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun refreshSignedInAccount(context: Context) {
        _signedInEmail.value = GoogleDriveBackupManager.getSignedInEmail(context)
    }

    fun onGoogleSignInResult(email: String?) {
        _signedInEmail.value = email
        _cloudStatus.value = if (email != null) {
            "Terhubung sebagai $email"
        } else {
            "Login dibatalkan."
        }
    }

    fun signOutGoogle(context: Context) {
        GoogleDriveBackupManager.createSignInClient(context).signOut().addOnCompleteListener {
            _signedInEmail.value = null
            _cloudStatus.value = "Berhasil keluar. Catatan lokal tetap aman di perangkat."
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onFolderSelected(folder: String) {
        _selectedFolder.value = folder
    }

    fun toggleSelectMode() {
        val next = !_isSelectMode.value
        _isSelectMode.value = next
        _selectedNoteIds.value = emptySet()
    }

    fun toggleNoteSelection(noteId: Long) {
        val current = _selectedNoteIds.value.toMutableSet()
        if (!current.add(noteId)) current.remove(noteId)
        _selectedNoteIds.value = current
    }

    fun createGroupAndMove(groupName: String) {
        val trimmed = groupName.trim()
        if (trimmed.isBlank()) return
        preferences.addCustomGroup(trimmed)
        moveSelectedToGroup(trimmed)
    }

    fun moveSelectedToGroup(groupName: String) {
        val ids = _selectedNoteIds.value.toList()
        viewModelScope.launch {
            if (ids.isNotEmpty()) {
                repository.moveNotesToFolder(ids, groupName)
                _isSelectMode.value = false
                _selectedNoteIds.value = emptySet()
            }
            _selectedFolder.value = groupName
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch {
            repository.togglePin(note.id, !note.isPinned)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    fun backupToGoogleDrive(context: Context) {
        val account: Account = GoogleDriveBackupManager.getSignedInAccount(context) ?: run {
            _cloudStatus.value = "Silakan masuk dengan akun Google terlebih dahulu."
            return
        }
        viewModelScope.launch {
            _cloudStatus.value = "Menyiapkan akses Google Drive..."
            val tokenResult = GoogleDriveBackupManager.fetchAccessToken(context, account)
            tokenResult.onFailure { err ->
                _cloudStatus.value = "Gagal mendapatkan izin Drive: ${err.message}"
                return@launch
            }
            val token = tokenResult.getOrNull() ?: return@launch
            _cloudStatus.value = "Mengunggah cadangan ke Google Drive..."
            val all = repository.getAllNotesOnce()
            val payload = BackupPayload(
                notes = all.map { n ->
                    BackupNoteDto(
                        id = n.id,
                        title = n.title,
                        content = n.content,
                        folder = n.folder,
                        isPinned = n.isPinned,
                        bgColorId = n.bgColorId,
                        bgPatternId = n.bgPatternId,
                        checklistJson = StrokeSerializer.encodeChecklist(n.checklist),
                        strokesJson = StrokeSerializer.encodeStrokes(n.strokes),
                        linksJson = StrokeSerializer.encodeLinks(n.links),
                        reminderAt = n.reminderAt,
                        updatedAt = n.updatedAt
                    )
                },
                groups = preferences.customGroups.value
            )
            val json = backupJson.encodeToString(payload)
            GoogleDriveBackupManager.uploadBackup(token, json)
                .onSuccess {
                    _cloudStatus.value = "✅ Berhasil dicadangkan ke Google Drive (${all.size} catatan)."
                }
                .onFailure { err ->
                    _cloudStatus.value = "Gagal upload ke Google Drive: ${err.message}"
                }
        }
    }

    fun restoreFromGoogleDrive(context: Context) {
        val account: Account = GoogleDriveBackupManager.getSignedInAccount(context) ?: run {
            _cloudStatus.value = "Silakan masuk dengan akun Google terlebih dahulu."
            return
        }
        viewModelScope.launch {
            _cloudStatus.value = "Mengambil cadangan dari Google Drive..."
            val tokenResult = GoogleDriveBackupManager.fetchAccessToken(context, account)
            tokenResult.onFailure { err ->
                _cloudStatus.value = "Gagal mendapatkan izin Drive: ${err.message}"
                return@launch
            }
            val token = tokenResult.getOrNull() ?: return@launch
            GoogleDriveBackupManager.downloadBackup(token)
                .onSuccess { rawJson ->
                    if (rawJson.isNullOrBlank()) {
                        _cloudStatus.value = "Belum ada file cadangan di Google Drive Anda."
                        return@launch
                    }
                    runCatching {
                        val payload = backupJson.decodeFromString<BackupPayload>(rawJson)
                        payload.groups.forEach { preferences.addCustomGroup(it) }
                        payload.notes.forEach { dto ->
                            repository.upsertNote(
                                Note(
                                    id = dto.id,
                                    title = dto.title,
                                    content = dto.content,
                                    folder = dto.folder,
                                    isPinned = dto.isPinned,
                                    bgColorId = dto.bgColorId,
                                    bgPatternId = dto.bgPatternId,
                                    checklist = StrokeSerializer.decodeChecklist(dto.checklistJson),
                                    strokes = StrokeSerializer.decodeStrokes(dto.strokesJson),
                                    links = StrokeSerializer.decodeLinks(dto.linksJson),
                                    reminderAt = dto.reminderAt,
                                    updatedAt = dto.updatedAt
                                )
                            )
                        }
                        _cloudStatus.value = "✅ Berhasil memulihkan ${payload.notes.size} catatan dari Google Drive."
                    }.onFailure { err ->
                        _cloudStatus.value = "Format cadangan tidak valid: ${err.message}"
                    }
                }
                .onFailure { err ->
                    _cloudStatus.value = "Gagal mengunduh dari Google Drive: ${err.message}"
                }
        }
    }

    fun clearCloudStatus() {
        _cloudStatus.value = ""
    }

    class Factory(
        private val repository: NoteRepository,
        private val preferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, preferences) as T
        }
    }
}
