package com.example.ourdraft.presentation.editor

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ourdraft.presentation.theme.NoteBgPatterns
import com.example.ourdraft.presentation.theme.NoteBgSwatches
import com.example.ourdraft.presentation.theme.PastelAmbientBackground
import com.example.ourdraft.presentation.theme.drawNotePattern
import com.example.ourdraft.presentation.theme.resolveNoteCardColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PaletteColors = listOf(
    0xFF3A3340, // Charcoal Plum
    0xFF8B78D6, // Lavender
    0xFFE57399, // Pastel Rose
    0xFF66BB9A, // Mint
    0xFFF4A261  // Peach
)

private val QuickEmojis = listOf(
    "📝", "📌", "✅", "⭐", "💡", "📚",
    "💻", "🎨", "❤️", "🔥", "😊", "🎉",
    "📅", "🔗", "🎵", "☕", "🌸", "🦋",
    "✨", "🌈", "🫶", "🙌", "📖", "🧠"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit,
    onLaunchFloatingNote: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val availableFolders by viewModel.availableFolders.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    var showFolderMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showBgDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkLabelInput by remember { mutableStateOf("") }
    var linkUrlInput by remember { mutableStateOf("") }
    var showEmojiDialog by remember { mutableStateOf(false) }
    var lightboxImagePath by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.attachImageFromUri(context, uri)
        }
    }

    // Auto-save saat keluar, minimize, atau tutup app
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

    val (sheetBg, sheetTextColor, sheetMutedColor) = resolveNoteCardColors(
        bgColorId = state.bgColorId,
        indexInGrid = 0,
        isDarkTheme = isDarkTheme
    )

    PastelAmbientBackground(
        isDarkTheme = isDarkTheme,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Glassmorphic Floating Top Bar with ALL Editor Toggles
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.saveImmediately()
                                onNavigateBack()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }

                        Text(
                            text = when {
                                state.isRecognizingText -> "Membaca..."
                                state.isSaving -> "Menyimpan..."
                                else -> "Tersimpan"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorTopIcon(
                                icon = Icons.Default.Event,
                                contentDescription = "Pengingat Kalender",
                                active = state.reminderAt != null,
                                onClick = { showReminderDialog = true }
                            )
                            EditorTopIcon(
                                icon = Icons.Default.Palette,
                                contentDescription = "Ubah Background Memo",
                                active = state.bgColorId != "glass" || state.bgPatternId != "none",
                                onClick = { showBgDialog = true }
                            )
                            EditorTopIcon(
                                icon = Icons.Default.Image,
                                contentDescription = "Sisipkan Gambar",
                                onClick = { imagePickerLauncher.launch("image/*") }
                            )
                            EditorTopIcon(
                                icon = Icons.Default.Link,
                                contentDescription = "Sisipkan Link",
                                onClick = {
                                    linkLabelInput = ""
                                    linkUrlInput = ""
                                    showLinkDialog = true
                                }
                            )
                            EditorTopIcon(
                                icon = Icons.Default.SentimentSatisfiedAlt,
                                contentDescription = "Sisipkan Emoji",
                                onClick = { showEmojiDialog = true }
                            )
                            EditorTopIcon(
                                icon = Icons.Default.AddTask,
                                contentDescription = "Tambah Checklist",
                                onClick = viewModel::addChecklistItem
                            )
                            EditorTopIcon(
                                icon = Icons.Default.Draw,
                                contentDescription = "Mode Gambar",
                                active = state.isDrawingMode,
                                onClick = viewModel::toggleDrawingMode
                            )
                            EditorTopIcon(
                                icon = Icons.Default.PictureAsPdf,
                                contentDescription = "Export PDF",
                                onClick = {
                                    viewModel.saveImmediately()
                                    PdfExporter.exportAndShare(context, viewModel.currentNoteSnapshot())
                                }
                            )
                            EditorTopIcon(
                                icon = Icons.Default.PictureInPictureAlt,
                                contentDescription = "Floating Window",
                                onClick = {
                                    viewModel.saveImmediately()
                                    onLaunchFloatingNote(state.noteId)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Glassmorphic Rounded Editor Workspace Sheet
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = sheetBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = if (state.isDrawingMode) 68.dp else 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind { drawNotePattern(state.bgPatternId) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState(), enabled = !state.isDrawingMode)
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            BasicTextField(
                                value = state.title,
                                onValueChange = viewModel::onTitleChange,
                                enabled = !state.isDrawingMode,
                                textStyle = TextStyle(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sheetTextColor
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorationBox = { inner ->
                                    if (state.title.isEmpty()) {
                                        Text(
                                            text = "Judul Catatan",
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sheetMutedColor.copy(alpha = 0.55f)
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box {
                                    AssistChip(
                                        onClick = { showFolderMenu = true },
                                        label = { Text(state.folder, color = sheetTextColor, fontSize = 12.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Folder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    )
                                    DropdownMenu(
                                        expanded = showFolderMenu,
                                        onDismissRequest = { showFolderMenu = false }
                                    ) {
                                        availableFolders.forEach { folder ->
                                            DropdownMenuItem(
                                                text = { Text(folder) },
                                                onClick = {
                                                    viewModel.onFolderChange(folder)
                                                    showFolderMenu = false
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("+ Buat Grup Baru...", fontWeight = FontWeight.SemiBold) },
                                            onClick = {
                                                showFolderMenu = false
                                                newFolderName = ""
                                                showNewFolderDialog = true
                                            }
                                        )
                                    }
                                }

                                AssistChip(
                                    onClick = { showReminderDialog = true },
                                    label = {
                                        val reminderText = state.reminderAt?.let {
                                            SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(it))
                                        } ?: "Atur Pengingat"
                                        Text(reminderText, color = sheetTextColor, fontSize = 12.sp)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Event,
                                            contentDescription = "Pengingat Kalender",
                                            modifier = Modifier.size(15.dp),
                                            tint = if (state.reminderAt != null) MaterialTheme.colorScheme.primary else sheetMutedColor
                                        )
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                            // Attached Images Strip (Compact 72dp Thumbnails)
                            if (state.images.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    state.images.forEach { path ->
                                        val bmp = remember(path) { BitmapFactory.decodeFile(path)?.asImageBitmap() }
                                        if (bmp != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                                    .clickable { lightboxImagePath = path }
                                            ) {
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = "Gambar memo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(3.dp)
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xB83A3340))
                                                        .clickable { viewModel.removeImage(path) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Hapus gambar",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Attached Links Pills
                            if (state.links.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.links.forEachIndexed { index, noteLink ->
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFE8F3FC),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clickable {
                                                        runCatching {
                                                            context.startActivity(
                                                                Intent(Intent.ACTION_VIEW, Uri.parse(noteLink.url))
                                                            )
                                                        }
                                                    }
                                                    .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                            ) {
                                                Text(
                                                    text = "🔗 ${noteLink.label}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color(0xFF382873),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Hapus link",
                                                    tint = Color(0xFF5F576D),
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable { viewModel.removeLink(index) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Smart Snippet Bar (Nominal Total + Format Rp + Chat WA)
                            val checkText = state.checklist.joinToString("\n") { it.text }
                            val fullText = "${state.title}\n$checkText\n${state.content}"
                            val snippet = remember(fullText) { SmartSnippetParser.parse(fullText) }
                            val formattedTotal = snippet.formattedTotal()
                            val hasBareNominal = remember(state.content) {
                                SmartSnippetParser.formatNominalsToRupiah(state.content) != state.content
                            }

                            if (snippet.nominalCount > 0 || snippet.phoneNumbers.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        if (formattedTotal != null) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("💰 $formattedTotal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                            )
                                        }
                                        if (hasBareNominal) {
                                            AssistChip(
                                                onClick = viewModel::formatAllNominalsInContent,
                                                label = { Text("✨ Format Rp", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                                            )
                                        }
                                        snippet.phoneNumbers.forEach { waNumber ->
                                            val chipLabel = if (snippet.phoneNumbers.size > 1) {
                                                "💬 Chat WA (+$waNumber)"
                                            } else {
                                                "💬 Chat WA"
                                            }
                                            AssistChip(
                                                onClick = {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNumber"))
                                                    )
                                                },
                                                label = { Text(chipLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Interactive Checklist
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
                                                fontSize = 15.5.sp,
                                                color = if (item.isChecked) sheetMutedColor else sheetTextColor,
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
                                                        color = sheetMutedColor.copy(alpha = 0.55f)
                                                    )
                                                }
                                                inner()
                                            }
                                        )
                                        IconButton(onClick = { viewModel.removeChecklistItem(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Hapus item",
                                                tint = sheetMutedColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            BasicTextField(
                                value = state.content,
                                onValueChange = viewModel::onContentChange,
                                enabled = !state.isDrawingMode,
                                textStyle = TextStyle(
                                    fontSize = 15.5.sp,
                                    lineHeight = 24.sp,
                                    color = sheetTextColor
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorationBox = { inner ->
                                    if (state.content.isEmpty()) {
                                        Text(
                                            text = "Mulai menulis catatan, sisipkan gambar 🖼️ / link 🔗 / emoji 😊, atau aktifkan ✏️...",
                                            fontSize = 15.5.sp,
                                            color = sheetMutedColor.copy(alpha = 0.55f)
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(360.dp)
                            )
                        }

                        // Transparent Handwriting/Drawing Overlay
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

            // Floating Pill Drawing Toolbar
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
                    onConvertToText = { viewModel.convertStrokesToText(clearStrokesAfter = false) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Dialog Buat Grup Baru di Editor
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Buat Grup Baru") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Nama grup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            viewModel.onFolderChange(newFolderName.trim())
                        }
                        showNewFolderDialog = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Batal") }
            }
        )
    }

    // Dialog Background Minimalis & Solid Color
    if (showBgDialog) {
        AlertDialog(
            onDismissRequest = { showBgDialog = false },
            title = { Text("Background Memo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Solid Color Pastel", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteBgSwatches.forEach { swatch ->
                            val selected = state.bgColorId == swatch.id
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(swatch.color ?: MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.setBgColor(swatch.id) }
                            )
                        }
                    }

                    Text("Pola Minimalis", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NoteBgPatterns.forEach { (id, label) ->
                            FilterChip(
                                selected = state.bgPatternId == id,
                                onClick = { viewModel.setBgPattern(id) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBgDialog = false }) { Text("Selesai") }
            }
        )
    }

    // Dialog Sisipkan Link
    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Sisipkan Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = linkLabelInput,
                        onValueChange = { linkLabelInput = it },
                        label = { Text("Nama link (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = linkUrlInput,
                        onValueChange = { linkUrlInput = it },
                        label = { Text("URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addLink(linkLabelInput, linkUrlInput)
                        showLinkDialog = false
                    }
                ) { Text("Simpan Link") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Batal") }
            }
        )
    }

    // Dialog Emoji Picker
    if (showEmojiDialog) {
        AlertDialog(
            onDismissRequest = { showEmojiDialog = false },
            title = { Text("Pilih Emoji") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickEmojis.forEach { emoji ->
                        Surface(
                            onClick = {
                                viewModel.insertEmoji(emoji)
                                showEmojiDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEmojiDialog = false }) { Text("Tutup") }
            }
        )
    }

    // Dialog Pengingat Kalender
    if (showReminderDialog) {
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Pengingat Memo Berjadwal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pilih waktu pengingat cepat atau tambahkan ke Kalender:")
                    TextButton(
                        onClick = {
                            val triggerAt = System.currentTimeMillis() + 15 * 60 * 1000L
                            viewModel.setReminder(triggerAt)
                            viewModel.saveImmediately()
                            ReminderScheduler.scheduleReminder(context, state.noteId, state.title, triggerAt)
                            showReminderDialog = false
                        }
                    ) { Text("+15 Menit Lagi") }
                    TextButton(
                        onClick = {
                            val triggerAt = System.currentTimeMillis() + 60 * 60 * 1000L
                            viewModel.setReminder(triggerAt)
                            viewModel.saveImmediately()
                            ReminderScheduler.scheduleReminder(context, state.noteId, state.title, triggerAt)
                            showReminderDialog = false
                        }
                    ) { Text("+1 Jam Lagi") }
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
                            ReminderScheduler.scheduleReminder(context, state.noteId, state.title, triggerAt)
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
                        ) { Text("Tambahkan ke Google Calendar") }
                        TextButton(
                            onClick = {
                                ReminderScheduler.cancelReminder(context, state.noteId)
                                viewModel.setReminder(null)
                                showReminderDialog = false
                            }
                        ) { Text("Hapus Pengingat", color = Color(0xFFD93025)) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Tutup") }
            }
        )
    }

    // Dialog Lightbox Preview Gambar + OCR Ekstrak Teks
    if (lightboxImagePath != null) {
        val currentPath = lightboxImagePath!!
        val bmp = remember(currentPath) { BitmapFactory.decodeFile(currentPath)?.asImageBitmap() }
        AlertDialog(
            onDismissRequest = { lightboxImagePath = null },
            title = { Text("Lampiran Gambar") },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Preview gambar",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.extractTextFromImage(context, currentPath)
                        lightboxImagePath = null
                    }
                ) {
                    Text("✨ Ekstrak Teks")
                }
            },
            dismissButton = {
                TextButton(onClick = { lightboxImagePath = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun EditorTopIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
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
    onConvertToText: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelectBrush(BrushType.PEN) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Pena",
                        tint = if (!isEraserActive && activeBrush == BrushType.PEN) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { onSelectBrush(BrushType.HIGHLIGHTER) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Brush,
                        contentDescription = "Highlighter",
                        tint = if (!isEraserActive && activeBrush == BrushType.HIGHLIGHTER) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onToggleEraser, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.AutoFixNormal,
                        contentDescription = "Penghapus",
                        tint = if (isEraserActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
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
                            .size(if (isSelected) 22.dp else 18.dp)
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
                IconButton(onClick = onConvertToText, enabled = canConvertToText, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Ubah Coretan ke Teks",
                        tint = if (canConvertToText) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
