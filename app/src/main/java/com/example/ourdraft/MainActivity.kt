package com.example.ourdraft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ourdraft.data.local.AppPreferences
import com.example.ourdraft.domain.repository.NoteRepository
import com.example.ourdraft.multitasking.FloatingNoteService
import com.example.ourdraft.multitasking.OverlayPermissionHelper
import com.example.ourdraft.presentation.editor.EditorScreen
import com.example.ourdraft.presentation.editor.EditorViewModel
import com.example.ourdraft.presentation.home.HomeScreen
import com.example.ourdraft.presentation.home.HomeViewModel
import com.example.ourdraft.presentation.theme.OurDraftTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as OurDraftApplication
        val repository = app.noteRepository
        val preferences = app.appPreferences
        val initialNoteId = intent?.getLongExtra(FloatingNoteService.EXTRA_NOTE_ID, -1L) ?: -1L

        setContent {
            val isDarkTheme by preferences.isDarkTheme.collectAsStateWithLifecycle()
            OurDraftTheme(darkTheme = isDarkTheme) {
                OurDraftApp(
                    repository = repository,
                    preferences = preferences,
                    isDarkTheme = isDarkTheme,
                    initialNoteId = initialNoteId,
                    onRequestFloatingNote = { noteId -> launchFloatingNote(noteId) }
                )
            }
        }
    }

    private fun launchFloatingNote(noteId: Long): Boolean {
        return if (OverlayPermissionHelper.canDrawOverlays(this)) {
            FloatingNoteService.start(this, noteId)
            true
        } else {
            false
        }
    }
}

@Composable
private fun OurDraftApp(
    repository: NoteRepository,
    preferences: AppPreferences,
    isDarkTheme: Boolean,
    initialNoteId: Long,
    onRequestFloatingNote: (Long) -> Boolean
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    var showOverlayDisclosure by remember { mutableStateOf(false) }

    val startDestination = if (initialNoteId > 0L) "editor/$initialNoteId" else "home"

    fun tryLaunchFloating(noteId: Long = 0L) {
        if (!onRequestFloatingNote(noteId)) {
            showOverlayDisclosure = true
        }
    }

    if (showOverlayDisclosure) {
        AlertDialog(
            onDismissRequest = { showOverlayDisclosure = false },
            title = { Text("Izin Jendela Melayang") },
            text = {
                Text(
                    "o'Noter membutuhkan izin 'Tampilkan di atas aplikasi lain' agar Anda dapat " +
                        "membuka catatan cepat sambil menggunakan aplikasi lain (multitasking)."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayDisclosure = false
                        context.startActivity(
                            OverlayPermissionHelper.createOverlaySettingsIntent(context)
                        )
                    }
                ) {
                    Text("Buka Pengaturan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayDisclosure = false }) {
                    Text("Nanti")
                }
            }
        )
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("home") {
            val homeVm: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(repository, preferences)
            )
            HomeScreen(
                viewModel = homeVm,
                isDarkTheme = isDarkTheme,
                onToggleTheme = preferences::toggleDarkTheme,
                onCreateNote = { navController.navigate("editor/0") },
                onOpenNote = { noteId -> navController.navigate("editor/$noteId") },
                onLaunchFloatingNote = { tryLaunchFloating(0L) }
            )
        }

        composable(
            route = "editor/{noteId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType })
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
            val editorVm: EditorViewModel = viewModel(
                factory = EditorViewModel.Factory(noteId, repository, preferences)
            )
            EditorScreen(
                viewModel = editorVm,
                isDarkTheme = isDarkTheme,
                onNavigateBack = { navController.popBackStack() },
                onLaunchFloatingNote = { currentId -> tryLaunchFloating(currentId) }
            )
        }
    }
}
