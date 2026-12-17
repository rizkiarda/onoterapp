package com.example.ourdraft.presentation.home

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
 * ViewModel layar Home: pencarian, filter folder/terjadwal, grup kustom, multi-select, & backup Google Drive.
 */
class HomeViewModel(
    private val repository: NoteRepository,
    private val preferences: AppPreferences
) : ViewModel() {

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

    fun getSavedGoogleToken(): String = preferences.getGoogleToken()

    fun backupToGoogleDrive(token: String) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            _cloudStatus.value = "Masukkan OAuth Access Token Google Drive terlebih dahulu."
            return
        }
        preferences.saveGoogleToken(cleanToken)
        viewModelScope.launch {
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
            val json = Json { encodeDefaults = true }.encodeToString(payload)
            GoogleDriveBackupManager.uploadBackup(cleanToken, json)
                .onSuccess {
                    _cloudStatus.value = "✅ Berhasil dicadangkan ke Google Drive (${all.size} catatan)."
                }
                .onFailure { err ->
                    _cloudStatus.value = "Gagal upload ke Google Drive: ${err.message}"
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
