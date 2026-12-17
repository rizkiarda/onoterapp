package com.example.ourdraft.presentation.editor

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ourdraft.data.local.AppPreferences
import com.example.ourdraft.domain.model.BrushType
import com.example.ourdraft.domain.model.ChecklistItem
import com.example.ourdraft.domain.model.Note
import com.example.ourdraft.domain.model.NoteLink
import com.example.ourdraft.domain.model.NoteStroke
import com.example.ourdraft.domain.repository.NoteRepository
import com.example.ourdraft.domain.util.SmartSnippetParser
import com.example.ourdraft.platform.HandwritingRecognizer
import com.example.ourdraft.platform.ImageStorageHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class EditorUiState(
    val noteId: Long = 0L,
    val title: String = "",
    val content: String = "",
    val folder: String = "Semua Catatan",
    val bgColorId: String = "glass",
    val bgPatternId: String = "none",
    val checklist: List<ChecklistItem> = emptyList(),
    val strokes: List<NoteStroke> = emptyList(),
    val images: List<String> = emptyList(),
    val links: List<NoteLink> = emptyList(),
    val redoStack: List<NoteStroke> = emptyList(),
    val isDrawingMode: Boolean = false,
    val activeBrush: BrushType = BrushType.PEN,
    val activeColorArgb: Long = 0xFF3A3340,
    val activeStrokeWidth: Float = 8f,
    val isEraserActive: Boolean = false,
    val isPinned: Boolean = false,
    val reminderAt: Long? = null,
    val isSaving: Boolean = false,
    val isRecognizingText: Boolean = false,
    val recognitionStatus: String? = null,
    val lastSavedAt: Long? = null
)

/**
 * ViewModel Editor Hibrida lengkap: teks, auto-format Rp, checklist, gambar, link, emoji,
 * background pastel/pola, pengingat kalender, kanvas coretan, & pengenal tulisan/gambar ke teks.
 */
class EditorViewModel(
    private val noteIdArg: Long,
    private val repository: NoteRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState(noteId = noteIdArg))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val availableFolders: StateFlow<List<String>> = preferences.customGroups

    private var autoSaveJob: Job? = null
    private var hasUnsavedChanges = false

    init {
        if (noteIdArg > 0L) {
            viewModelScope.launch {
                repository.getNoteById(noteIdArg)?.let { note ->
                    _uiState.update {
                        it.copy(
                            noteId = note.id,
                            title = note.title,
                            content = note.content,
                            folder = note.folder,
                            bgColorId = note.bgColorId,
                            bgPatternId = note.bgPatternId,
                            checklist = note.checklist,
                            strokes = note.strokes,
                            images = note.images,
                            links = note.links,
                            isPinned = note.isPinned,
                            reminderAt = note.reminderAt,
                            lastSavedAt = note.updatedAt
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle) }
        scheduleAutoSave()
    }

    fun onContentChange(newContent: String) {
        val corrected = if (newContent.endsWith(" ") || newContent.endsWith("\n")) {
            SmartSnippetParser.formatNominalsToRupiah(newContent)
        } else {
            newContent
        }
        _uiState.update { it.copy(content = corrected) }
        scheduleAutoSave()
    }

    fun formatAllNominalsInContent() {
        _uiState.update { state ->
            state.copy(content = SmartSnippetParser.formatNominalsToRupiah(state.content))
        }
        scheduleAutoSave()
    }

    fun insertEmoji(emoji: String) {
        _uiState.update { state ->
            state.copy(content = state.content + emoji)
        }
        scheduleAutoSave()
    }

    fun onFolderChange(newFolder: String) {
        preferences.addCustomGroup(newFolder)
        _uiState.update { it.copy(folder = newFolder) }
        scheduleAutoSave()
    }

    fun setBgColor(colorId: String) {
        _uiState.update { it.copy(bgColorId = colorId) }
        scheduleAutoSave()
    }

    fun setBgPattern(patternId: String) {
        _uiState.update { it.copy(bgPatternId = patternId) }
        scheduleAutoSave()
    }

    fun setReminder(triggerAtMillis: Long?) {
        _uiState.update { it.copy(reminderAt = triggerAtMillis) }
        scheduleAutoSave()
    }

    fun attachImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ImageStorageHelper.saveCompressedImage(context, uri)
            if (savedPath != null) {
                _uiState.update { it.copy(images = it.images + savedPath) }
                scheduleAutoSave()
            }
        }
    }

    fun removeImage(path: String) {
        _uiState.update { state ->
            state.copy(images = state.images.filterNot { it == path })
        }
        scheduleAutoSave()
    }

    fun extractTextFromImage(context: Context, imagePath: String) {
        if (_uiState.value.isRecognizingText) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRecognizingText = true, recognitionStatus = "Membaca teks gambar...") }
            val uri = Uri.fromFile(File(imagePath))
            HandwritingRecognizer.recognizeTextFromImage(context, uri)
                .onSuccess { text ->
                    val cleaned = text.trim()
                    if (cleaned.isNotEmpty()) {
                        _uiState.update { state ->
                            val merged = if (state.content.isBlank()) cleaned else "${state.content.trimEnd()}\n$cleaned"
                            state.copy(
                                content = merged,
                                isRecognizingText = false,
                                recognitionStatus = "Teks gambar berhasil diekstrak"
                            )
                        }
                        scheduleAutoSave()
                    } else {
                        _uiState.update {
                            it.copy(isRecognizingText = false, recognitionStatus = "Tidak ada teks terdeteksi di gambar")
                        }
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(isRecognizingText = false, recognitionStatus = "Gagal membaca teks dari gambar")
                    }
                }
        }
    }

    fun addLink(label: String, rawUrl: String) {
        val trimmedUrl = rawUrl.trim()
        if (trimmedUrl.isBlank()) return
        val normalizedUrl = if (trimmedUrl.startsWith("http://", true) || trimmedUrl.startsWith("https://", true)) {
            trimmedUrl
        } else {
            "https://$trimmedUrl"
        }
        val cleanLabel = label.trim().ifBlank {
            normalizedUrl.removePrefix("https://").removePrefix("http://")
        }
        _uiState.update { it.copy(links = it.links + NoteLink(cleanLabel, normalizedUrl)) }
        scheduleAutoSave()
    }

    fun removeLink(index: Int) {
        _uiState.update { state ->
            if (index !in state.links.indices) return@update state
            val updated = state.links.toMutableList().apply { removeAt(index) }
            state.copy(links = updated)
        }
        scheduleAutoSave()
    }

    fun currentNoteSnapshot(): Note {
        val state = _uiState.value
        return Note(
            id = state.noteId,
            title = state.title,
            content = state.content,
            folder = state.folder,
            bgColorId = state.bgColorId,
            bgPatternId = state.bgPatternId,
            checklist = state.checklist,
            strokes = state.strokes,
            images = state.images,
            links = state.links,
            isPinned = state.isPinned,
            reminderAt = state.reminderAt,
            updatedAt = state.lastSavedAt ?: System.currentTimeMillis()
        )
    }

    fun toggleDrawingMode() {
        _uiState.update { it.copy(isDrawingMode = !it.isDrawingMode) }
    }

    fun selectBrush(brushType: BrushType) {
        _uiState.update { it.copy(activeBrush = brushType, isEraserActive = false) }
    }

    fun selectColor(colorArgb: Long) {
        _uiState.update { it.copy(activeColorArgb = colorArgb, isEraserActive = false) }
    }

    fun toggleEraser() {
        _uiState.update { it.copy(isEraserActive = !it.isEraserActive) }
    }

    fun onStrokeAdded(stroke: NoteStroke) {
        _uiState.update {
            it.copy(
                strokes = it.strokes + stroke,
                redoStack = emptyList()
            )
        }
        scheduleAutoSave()
    }

    fun onStrokeErased(index: Int) {
        _uiState.update { state ->
            if (index !in state.strokes.indices) return@update state
            val updated = state.strokes.toMutableList().apply { removeAt(index) }
            state.copy(strokes = updated)
        }
        scheduleAutoSave()
    }

    fun undoStroke() {
        _uiState.update { state ->
            if (state.strokes.isEmpty()) return@update state
            val removed = state.strokes.last()
            state.copy(
                strokes = state.strokes.dropLast(1),
                redoStack = state.redoStack + removed
            )
        }
        scheduleAutoSave()
    }

    fun redoStroke() {
        _uiState.update { state ->
            if (state.redoStack.isEmpty()) return@update state
            val restored = state.redoStack.last()
            state.copy(
                strokes = state.strokes + restored,
                redoStack = state.redoStack.dropLast(1)
            )
        }
        scheduleAutoSave()
    }

    fun convertStrokesToText(clearStrokesAfter: Boolean = false) {
        val currentStrokes = _uiState.value.strokes
        if (currentStrokes.isEmpty() || _uiState.value.isRecognizingText) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isRecognizingText = true, recognitionStatus = "Mengenali tulisan...")
            }
            val result = HandwritingRecognizer.recognizeStrokes(currentStrokes)
            result.onSuccess { recognized ->
                val trimmed = recognized.trim()
                if (trimmed.isNotEmpty()) {
                    _uiState.update { state ->
                        val merged = if (state.content.isBlank()) {
                            trimmed
                        } else {
                            "${state.content.trimEnd()}\n$trimmed"
                        }
                        state.copy(
                            content = merged,
                            strokes = if (clearStrokesAfter) emptyList() else state.strokes,
                            isDrawingMode = false,
                            isRecognizingText = false,
                            recognitionStatus = "Teks berhasil ditambahkan"
                        )
                    }
                    scheduleAutoSave()
                } else {
                    _uiState.update {
                        it.copy(
                            isRecognizingText = false,
                            recognitionStatus = "Tidak ada huruf/angka yang terdeteksi"
                        )
                    }
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isRecognizingText = false,
                        recognitionStatus = "Gagal mengenali tulisan (butuh unduh model pertama kali)"
                    )
                }
            }
        }
    }

    fun addChecklistItem() {
        val newItem = ChecklistItem(id = UUID.randomUUID().toString(), text = "")
        _uiState.update { it.copy(checklist = it.checklist + newItem) }
        scheduleAutoSave()
    }

    fun updateChecklistItem(id: String, text: String? = null, isChecked: Boolean? = null) {
        _uiState.update { state ->
            val updated = state.checklist.map { item ->
                if (item.id == id) {
                    item.copy(
                        text = text ?: item.text,
                        isChecked = isChecked ?: item.isChecked
                    )
                } else {
                    item
                }
            }
            state.copy(checklist = updated)
        }
        scheduleAutoSave()
    }

    fun removeChecklistItem(id: String) {
        _uiState.update { state ->
            state.copy(checklist = state.checklist.filterNot { it.id == id })
        }
        scheduleAutoSave()
    }

    private fun scheduleAutoSave() {
        hasUnsavedChanges = true
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(400L)
            persistNow()
        }
    }

    fun saveImmediately() {
        if (!hasUnsavedChanges) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistNow()
        }
    }

    private suspend fun persistNow() {
        val state = _uiState.value
        val isEmptyNote = state.title.isBlank() &&
            state.content.isBlank() &&
            state.checklist.isEmpty() &&
            state.strokes.isEmpty() &&
            state.images.isEmpty() &&
            state.links.isEmpty()

        if (isEmptyNote && state.noteId == 0L) {
            hasUnsavedChanges = false
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        val now = System.currentTimeMillis()
        val savedId = withContext(NonCancellable) {
            repository.upsertNote(
                Note(
                    id = state.noteId,
                    title = state.title,
                    content = state.content,
                    folder = state.folder,
                    bgColorId = state.bgColorId,
                    bgPatternId = state.bgPatternId,
                    checklist = state.checklist,
                    strokes = state.strokes,
                    images = state.images,
                    links = state.links,
                    isPinned = state.isPinned,
                    reminderAt = state.reminderAt,
                    updatedAt = now
                )
            )
        }
        hasUnsavedChanges = false
        _uiState.update {
            it.copy(
                noteId = if (it.noteId == 0L) savedId else it.noteId,
                isSaving = false,
                lastSavedAt = now
            )
        }
    }

    override fun onCleared() {
        if (hasUnsavedChanges) {
            autoSaveJob?.cancel()
        }
        super.onCleared()
    }

    class Factory(
        private val noteId: Long,
        private val repository: NoteRepository,
        private val preferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(noteId, repository, preferences) as T
        }
    }
}
