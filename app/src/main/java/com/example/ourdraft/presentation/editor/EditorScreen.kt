package com.example.ourdraft.presentation.editor

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ourdraft.domain.model.BrushType
import com.example.ourdraft.domain.util.SmartSnippetParser
import com.example.ourdraft.platform.PdfExporter
import com.example.ourdraft.platform.ReminderScheduler
import com.example.ourdraft.presentation.components.DrawingCanvas
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PaletteColors = listOf(
    0xFF1E1E1E, // Hitam
    0xFF1A73E8, // Biru
    0xFFD93025, // Merah
    0xFF1E8E3E, // Hijau
    0xFFF9AB00  // Kuning / Oranye
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit,
    onLaunchFloatingNote: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    var showFolderMenu by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }

    // Pastikan catatan langsung tersimpan saat user keluar/minimize/menutup aplikasi
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.saveImmediately()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.saveImmediately()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            state.isRecognizingText -> "Mengenali tulisan..."
                            state.isSaving -> "Menyimpan..."
                            else -> "Tersimpan lokal"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.saveImmediately()
                            onNavigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::addChecklistItem) {
                        Icon(
                            imageVector = Icons.Default.AddTask,
                            contentDescription = "Tambah Checklist"
                        )
                    }
                    IconButton(onClick = viewModel::toggleDrawingMode) {
                        Icon(
                            imageVector = Icons.Default.Draw,
                            contentDescription = "Mode Gambar",
                            tint = if (state.isDrawingMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.saveImmediately()
                            PdfExporter.exportAndShare(context, viewModel.currentNoteSnapshot())
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export PDF"
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.saveImmediately()
                            onLaunchFloatingNote(state.noteId)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureInPictureAlt,
                            contentDescription = "Buka di Floating Window"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (state.isDrawingMode) {
                DrawingToolbar(
                    activeBrush = state.activeBrush,
                    activeColorArgb = state.activeColorArgb,
                    isEraserActive = state.isEraserActive,
                    canUndo = state.strokes.isNotEmpty(),
                    canRedo = state.redoStack.isNotEmpty(),
                    canConvertToText = state.strokes.isNotEmpty() && !state.isRecognizingText,
                    onSelectBrush = viewModel::selectBrush,
                    onSelectColor = viewModel::selectColor,
                    onToggleEraser = viewModel::toggleEraser,
                    onUndo = viewModel::undoStroke,
                    onRedo = viewModel::redoStroke,
                    onConvertToText = { viewModel.convertStrokesToText(clearStrokesAfter = false) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState(), enabled = !state.isDrawingMode)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    enabled = !state.isDrawingMode,
                    textStyle = TextStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        if (state.title.isEmpty()) {
                            Text(
                                text = "Judul Catatan",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        AssistChip(
                            onClick = { showFolderMenu = true },
                            label = { Text(state.folder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = showFolderMenu,
                            onDismissRequest = { showFolderMenu = false }
                        ) {
                            listOf("Semua Catatan", "Kuliah", "Kerja", "Pribadi").forEach { folder ->
                                DropdownMenuItem(
                                    text = { Text(folder) },
                                    onClick = {
                                        viewModel.onFolderChange(folder)
                                        showFolderMenu = false
                                    }
                                )
                            }
                        }
                    }

                    AssistChip(
                        onClick = { showReminderDialog = true },
                        label = {
                            val reminderText = state.reminderAt?.let {
                                SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(it))
                            } ?: "Atur Pengingat"
                            Text(reminderText)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = "Pengingat Kalender",
                                modifier = Modifier.size(16.dp),
                                tint = if (state.reminderAt != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    )
                }

                if (showReminderDialog) {
                    AlertDialog(
                        onDismissRequest = { showReminderDialog = false },
                        title = { Text("Pengingat Memo Berjadwal") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Pilih waktu pengingat cepat atau tambahkan ke Kalender:")
                                TextButton(
                                    onClick = {
                                        val triggerAt = System.currentTimeMillis() + 60 * 60 * 1000L
                                        viewModel.setReminder(triggerAt)
                                        viewModel.saveImmediately()
                                        ReminderScheduler.scheduleReminder(
                                            context, state.noteId, state.title, triggerAt
                                        )
                                        showReminderDialog = false
                                    }
                                ) { Text("1 Jam Lagi") }
                                TextButton(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply {
                                            add(Calendar.DAY_OF_YEAR, 1)
                                            set(Calendar.HOUR_OF_DAY, 9)
                                            set(Calendar.MINUTE, 0)
                                            set(Calendar.SECOND, 0)
                                        }
                                        val triggerAt = cal.timeInMillis
                                        viewModel.setReminder(triggerAt)
                                        viewModel.saveImmediately()
                                        ReminderScheduler.scheduleReminder(
                                            context, state.noteId, state.title, triggerAt
                                        )
                                        showReminderDialog = false
                                    }
                                ) { Text("Besok Pagi (09:00)") }
                                if (state.reminderAt != null) {
                                    TextButton(
                                        onClick = {
                                            ReminderScheduler.openSystemCalendarEvent(
                                                context = context,
                                                title = state.title,
                                                description = state.content,
                                                triggerAtMillis = state.reminderAt!!
                                            )
                                            showReminderDialog = false
                                        }
                                    ) { Text("Tambah ke Google Calendar") }
                                    TextButton(
                                        onClick = {
                                            ReminderScheduler.cancelReminder(context, state.noteId)
                                            viewModel.setReminder(null)
                                            showReminderDialog = false
                                        }
                                    ) { Text("Hapus Pengingat") }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showReminderDialog = false }) {
                                Text("Tutup")
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                val snippet = remember(state.title, state.content, state.checklist) {
                    val checkText = state.checklist.joinToString("\n") { it.text }
                    SmartSnippetParser.parse("${state.title}\n$checkText\n${state.content}")
                }
                val formattedTotal = snippet.formattedTotal()
                if (formattedTotal != null || snippet.phoneNumbers.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 8.dp)
                    ) {
                        if (formattedTotal != null) {
                            AssistChip(
                                onClick = {},
                                label = { Text(formattedTotal, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                        if (snippet.nominalCount > 0) {
                            AssistChip(
                                onClick = viewModel::formatAllNominalsInContent,
                                label = { Text("Format Rp", fontWeight = FontWeight.Medium) }
                            )
                        }
                        snippet.phoneNumbers.forEach { waNumber ->
                            val chipLabel = if (snippet.phoneNumbers.size > 1) {
                                "Chat WA (+$waNumber)"
                            } else {
                                "Chat WA"
                            }
                            AssistChip(
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://wa.me/$waNumber")
                                    )
                                    context.startActivity(intent)
                                },
                                label = { Text(chipLabel, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (state.checklist.isNotEmpty()) {
                    state.checklist.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { checked ->
                                    viewModel.updateChecklistItem(item.id, isChecked = checked)
                                }
                            )
                            BasicTextField(
                                value = item.text,
                                onValueChange = { text ->
                                    viewModel.updateChecklistItem(item.id, text = text)
                                },
                                enabled = !state.isDrawingMode,
                                textStyle = TextStyle(
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (item.isChecked) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    }
                                ),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (item.text.isEmpty()) {
                                        Text(
                                            text = "Item tugas...",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                    inner()
                                }
                            )
                            IconButton(onClick = { viewModel.removeChecklistItem(item.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus item",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                BasicTextField(
                    value = state.content,
                    onValueChange = viewModel::onContentChange,
                    enabled = !state.isDrawingMode,
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        if (state.content.isEmpty()) {
                            Text(
                                text = "Mulai menulis catatan atau aktifkan ikon pena di atas untuk menggambar...",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        inner()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                )
            }

            // Layer kanvas coretan transparan di atas area catatan
            DrawingCanvas(
                strokes = state.strokes,
                activeBrush = state.activeBrush,
                activeColorArgb = state.activeColorArgb,
                activeStrokeWidth = state.activeStrokeWidth,
                isEraserActive = state.isEraserActive,
                onStrokeAdded = viewModel::onStrokeAdded,
                onStrokeErased = viewModel::onStrokeErased,
                enabled = state.isDrawingMode,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DrawingToolbar(
    activeBrush: BrushType,
    activeColorArgb: Long,
    isEraserActive: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    canConvertToText: Boolean,
    onSelectBrush: (BrushType) -> Unit,
    onSelectColor: (Long) -> Unit,
    onToggleEraser: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onConvertToText: () -> Unit
) {
    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelectBrush(BrushType.PEN) }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Pena",
                        tint = if (!isEraserActive && activeBrush == BrushType.PEN) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(onClick = { onSelectBrush(BrushType.HIGHLIGHTER) }) {
                    Icon(
                        imageVector = Icons.Default.Brush,
                        contentDescription = "Highlighter",
                        tint = if (!isEraserActive && activeBrush == BrushType.HIGHLIGHTER) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(onClick = onToggleEraser) {
                    Icon(
                        imageVector = Icons.Default.AutoFixNormal,
                        contentDescription = "Penghapus",
                        tint = if (isEraserActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaletteColors.forEach { colorHex ->
                    val isSelected = !isEraserActive && activeColorArgb == colorHex
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 24.dp else 20.dp)
                            .clip(CircleShape)
                            .background(Color(colorHex))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(colorHex) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onConvertToText, enabled = canConvertToText) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Ubah Coretan ke Teks",
                        tint = if (canConvertToText) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                }
            }
        }
    }
}
