# o'Noter — Arsitektur Aplikasi Notes Multitasking

**o'Noter** adalah aplikasi pencatat *multitasking* (terinspirasi dari Samsung Notes) yang dibangun dengan arsitektur **Clean Architecture + MVVM + Offline-First**.

## 1. Tech Stack Utama (Jalur Paling Aman & Siap Play Store)
- **Bahasa:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3, Edge-to-Edge, Adaptive Layout untuk Split-Screen)
- **Database Lokal (Persistent):** Room (SQLite) — memastikan seluruh catatan, checklist, dan coretan kanvas tetap tersimpan permanen meskipun aplikasi ditutup (*force close*) atau perangkat di-restart.
- **Multitasking Engine:**
  - `FloatingNoteService` (`ForegroundService` + `WindowManager` Overlay) untuk jendela catatan melayang di atas aplikasi lain.
  - `QuickMemoTileService` (`TileService`) untuk akses cepat dari panel Quick Settings Android.
  - Dukungan penuh Multi-Window / Split-Screen (`android:resizeableActivity="true"`).
- **Kesiapan Web & Cloud Sync (Tahap Lanjutan):**
  - Layer `domain/` dan `NoteRepository` dipisahkan dari implementasi Android agar mudah dihubungkan ke **Supabase / Firebase** (Free Tier) untuk sinkronisasi Android ↔ Web di fase berikutnya.

## 2. Diagram Arsitektur

```mermaid
flowchart TD
    UI["Presentation Layer (Compose UI + ViewModels)"] --> DOM["Domain Layer (Models + Repository Interface)"]
    OVL["Multitasking Layer (FloatingNoteService + QuickMemoTile)"] --> UI
    OVL --> DOM
    DOM --> DATA["Data Layer (NoteRepositoryImpl + StrokeSerializer)"]
    DATA --> ROOM["Room SQLite Database (Local Persistent Storage)"]
    DATA -.->|"Fase Berikutnya (Opsional)"| CLOUD["Cloud Sync (Supabase / Firebase Free Tier)"]
```

## 3. Struktur Paket (`com.example.ourdraft`)
- `domain/model/` — Entitas murni (`Note`, `NoteStroke`, `ChecklistItem`, `BrushType`).
- `domain/repository/` — Kontrak `NoteRepository` (abstraksi sumber data).
- `data/local/` — Room Entity, DAO, Database, dan JSON serializer untuk data vektor coretan.
- `data/repository/` — Implementasi `NoteRepositoryImpl` (Local-First).
- `presentation/home/` — Daftar catatan, pencarian, filter folder/pin, dan tombol peluncur Floating Note.
- `presentation/editor/` — Editor hibrida (Teks, Checklist, dan Kanvas Gambar) dengan **Debounced Auto-Save**.
- `presentation/components/` — Komponen `DrawingCanvas` (Pen, Highlighter, Eraser, Undo/Redo) yang dipakai ulang oleh Editor utama maupun Floating Note.
- `multitasking/` — `FloatingNoteService`, `QuickMemoTileService`, dan `OverlayPermissionHelper` (kepatuhan kebijakan izin Overlay Google Play Store).
