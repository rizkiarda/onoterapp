package com.example.ourdraft.multitasking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ourdraft.domain.util.SmartSnippetParser
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.ourdraft.MainActivity
import com.example.ourdraft.OurDraftApplication
import com.example.ourdraft.R
import com.example.ourdraft.domain.model.BrushType
import com.example.ourdraft.domain.model.Note
import com.example.ourdraft.domain.model.NoteStroke
import com.example.ourdraft.presentation.components.DrawingCanvas
import com.example.ourdraft.presentation.theme.OurDraftTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Foreground Service yang menampilkan jendela catatan melayang (Floating Pop-up Note)
 * di atas aplikasi lain, mirip fitur Pop-up View Samsung Notes.
 */
class FloatingNoteService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var overlayView: ComposeView? = null

    private var currentNoteId by mutableStateOf(0L)
    private var noteTitle by mutableStateOf("")
    private var noteContent by mutableStateOf("")
    private var noteStrokes by mutableStateOf<List<NoteStroke>>(emptyList())
    private var isDrawingMode by mutableStateOf(false)
    private var isMinimized by mutableStateOf(false)
    private var saveJob: Job? = null

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, createNotification())
        attachOverlayWindow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val requestedId = intent?.getLongExtra(EXTRA_NOTE_ID, 0L) ?: 0L
        if (requestedId > 0L && requestedId != currentNoteId) {
            loadExistingNote(requestedId)
        }
        return START_STICKY
    }

    private fun loadExistingNote(noteId: Long) {
        val repo = (application as OurDraftApplication).noteRepository
        serviceScope.launch {
            repo.getNoteById(noteId)?.let { note ->
                currentNoteId = note.id
                noteTitle = note.title
                noteContent = note.content
                noteStrokes = note.strokes
            }
        }
    }

    private fun attachOverlayWindow() {
        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 220
        }

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingNoteService)
            setViewTreeSavedStateRegistryOwner(this@FloatingNoteService)
            setContent {
                val isDark by (application as OurDraftApplication).appPreferences.isDarkTheme.collectAsState()
                OurDraftTheme(darkTheme = isDark) {
                    FloatingNoteContent()
                }
            }
        }
        overlayView = composeView
        windowManager.addView(composeView, layoutParams)
    }

    @Composable
    private fun FloatingNoteContent() {
        if (isMinimized) {
            SmallFloatingActionButton(
                onClick = { toggleMinimize(false) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(52.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            moveWindow(dragAmount.x, dragAmount.y)
                        }
                    }
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Buka Floating Note")
            }
        } else {
            Card(
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.width(300.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    moveWindow(dragAmount.x, dragAmount.y)
                                }
                            }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DragIndicator,
                                contentDescription = "Geser jendela",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Quick Note",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row {
                            IconButton(
                                onClick = { isDrawingMode = !isDrawingMode },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Draw,
                                    contentDescription = "Mode Coretan",
                                    tint = if (isDrawingMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { openInMainApp() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.OpenInFull,
                                    contentDescription = "Buka layar penuh",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { toggleMinimize(true) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Minimize,
                                    contentDescription = "Minimize",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { stopSelf() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Tutup",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = {
                            noteTitle = it
                            scheduleSave()
                        },
                        placeholder = { Text("Judul memo...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isDrawingMode) {
                        DrawingCanvas(
                            strokes = noteStrokes,
                            activeBrush = BrushType.PEN,
                            activeColorArgb = 0xFF7C68D6,
                            activeStrokeWidth = 6f,
                            isEraserActive = false,
                            onStrokeAdded = { stroke ->
                                noteStrokes = noteStrokes + stroke
                                scheduleSave()
                            },
                            onStrokeErased = { index ->
                                if (index in noteStrokes.indices) {
                                    noteStrokes = noteStrokes.toMutableList().apply { removeAt(index) }
                                    scheduleSave()
                                }
                            },
                            backgroundColor = Color(0xFFFAF7FB),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    } else {
                        OutlinedTextField(
                            value = noteContent,
                            onValueChange = {
                                noteContent = if (it.endsWith(" ") || it.endsWith("\n")) {
                                    SmartSnippetParser.formatNominalsToRupiah(it)
                                } else {
                                    it
                                }
                                scheduleSave()
                            },
                            placeholder = { Text("Tulis catatan cepat...") },
                            minLines = 4,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    private fun moveWindow(dx: Float, dy: Float) {
        layoutParams.x += dx.roundToInt()
        layoutParams.y += dy.roundToInt()
        overlayView?.let { windowManager.updateViewLayout(it, layoutParams) }
    }

    private fun toggleMinimize(minimize: Boolean) {
        isMinimized = minimize
        layoutParams.flags = if (minimize) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }
        overlayView?.let { windowManager.updateViewLayout(it, layoutParams) }
    }

    private fun openInMainApp() {
        persistImmediate()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_NOTE_ID, currentNoteId)
        }
        startActivity(intent)
        stopSelf()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = serviceScope.launch {
            delay(350L)
            saveToDatabase()
        }
    }

    private fun persistImmediate() {
        saveJob?.cancel()
        serviceScope.launch { saveToDatabase() }
    }

    private suspend fun saveToDatabase() {
        if (noteTitle.isBlank() && noteContent.isBlank() && noteStrokes.isEmpty()) return
        val repo = (application as OurDraftApplication).noteRepository
        val existing = if (currentNoteId > 0L) repo.getNoteById(currentNoteId) else null
        val savedId = repo.upsertNote(
            (existing ?: Note()).copy(
                id = currentNoteId,
                title = noteTitle,
                content = noteContent,
                strokes = noteStrokes,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (currentNoteId == 0L) currentNoteId = savedId
    }

    private fun createNotification(): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.floating_note_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.floating_note_notification_title))
            .setContentText(getString(R.string.floating_note_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        persistImmediate()
        overlayView?.let { windowManager.removeView(it) }
        overlayView = null
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "ourdraft_floating_note"
        private const val NOTIFICATION_ID = 1001
        const val EXTRA_NOTE_ID = "extra_note_id"

        fun start(context: Context, noteId: Long = 0L) {
            val intent = Intent(context, FloatingNoteService::class.java).apply {
                putExtra(EXTRA_NOTE_ID, noteId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
