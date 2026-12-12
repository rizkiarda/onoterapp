# o'Noter

**o'Noter** is a clean, pastel-themed **multitasking notes app** inspired by Samsung Notes, designed for fast, distraction-free productivity across Android and Web.

## Key Features

- **Multitasking Floating Pop-up Note:** Open a draggable, minimizable quick-memo window over other apps (`FloatingNoteService` + `QuickMemoTileService` + Split-Screen support on Android).
- **Hybrid Note Editor:** Write rich text, manage interactive checklists, attach compact images, save clickable links, insert emojis, and sketch on a smooth drawing canvas (Pen, Highlighter, Eraser, Undo/Redo).
- **Smart Snippet Bar:**
  - Auto-format bare nominal numbers (`45000` → `Rp 45.000`).
  - Auto-sum multiple prices (`Total: Rp ...`).
  - Detect Indonesian phone numbers (`08...` / `+62...`) with a one-tap **Chat WA** (`https://wa.me/...`) chip.
- **Handwriting & Image to Text:** Convert handwritten canvas strokes or attached images into typed text (Google ML Kit on Android, Tesseract.js on Web Preview).
- **Scheduled Memos & Calendar Reminders:** Set date/time reminders with notifications and Google Calendar / `.ics` integration.
- **Offline-First & Optional Google Drive Backup:** All notes stay saved locally by default (Room SQLite on Android / `localStorage` on Web), with optional one-click Google Drive (`appDataFolder`) backup whenever you choose to sign in.

## Tech Stack

- **Android:** Kotlin, Jetpack Compose (Material 3), Room (SQLite), Coroutines/StateFlow, Google ML Kit (Digital Ink & Text Recognition), Android `PdfDocument`, `AlarmManager`, `WindowManager`.
- **Architecture:** Clean Architecture (`domain`, `data`, `presentation`, `multitasking`, `platform`) + MVVM + Offline-First.
- **Web Preview:** Self-contained HTML/CSS/JS (`web-preview/index.html`) with HTML5 Canvas, `localStorage`, Tesseract.js, and Google Identity Services.

## Project Structure

```text
ourDraft/
├── ARCHITECTURE.md
├── app/
│   └── src/main/java/com/example/ourdraft/
│       ├── domain/          # Models, repository interfaces, SmartSnippetParser
│       ├── data/            # Room entities, DAO, database, repository impl
│       ├── presentation/    # Compose UI (Home, Editor, DrawingCanvas, Theme)
│       ├── multitasking/    # FloatingNoteService, QuickMemoTileService
│       └── platform/        # HandwritingRecognizer, PdfExporter, ReminderScheduler, GoogleDriveBackupManager
└── web-preview/
    ├── index.html           # Interactive Web Preview
    ├── logo.svg
    └── logo.jpg
```

## Getting Started

### Android App
1. Open the project folder in **Android Studio**.
2. Wait for **Gradle Sync** to finish (install Android SDK Platform 35 & Platform-Tools if prompted).
3. Run the app on an Android Emulator or physical device.

### Web Preview
Open `web-preview/index.html` via a local HTTP server (e.g., `http://localhost:8765/`) to preview and test all features in your browser.
