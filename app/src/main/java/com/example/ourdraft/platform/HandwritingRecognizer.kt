package com.example.ourdraft.platform

import android.content.Context
import android.net.Uri
import com.example.ourdraft.domain.model.NoteStroke
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * Pengenal tulisan tangan (Digital Ink) dan teks pada gambar (OCR) secara on-device
 * menggunakan Google ML Kit (gratis & offline setelah model terunduh).
 */
object HandwritingRecognizer {

    suspend fun recognizeStrokes(
        strokes: List<NoteStroke>,
        languageTag: String = "id"
    ): Result<String> = runCatching {
        if (strokes.isEmpty()) return@runCatching ""

        val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
            ?: DigitalInkRecognitionModelIdentifier.EN
        val model = DigitalInkRecognitionModel.builder(modelIdentifier).build()

        val remoteModelManager = RemoteModelManager.getInstance()
        val isDownloaded = remoteModelManager.isModelDownloaded(model).await()
        if (!isDownloaded) {
            remoteModelManager.download(model, DownloadConditions.Builder().build()).await()
        }

        val inkBuilder = Ink.builder()
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val strokeBuilder = Ink.Stroke.builder()
            stroke.points.forEachIndexed { index, pt ->
                strokeBuilder.addPoint(Ink.Point.create(pt.x, pt.y, index * 16L))
            }
            inkBuilder.addStroke(strokeBuilder.build())
        }

        val recognizer = DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(model).build()
        )
        try {
            val result = recognizer.recognize(inkBuilder.build()).await()
            result.candidates.firstOrNull()?.text.orEmpty()
        } finally {
            recognizer.close()
        }
    }

    suspend fun recognizeTextFromImage(context: Context, imageUri: Uri): Result<String> = runCatching {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val result = recognizer.process(image).await()
            result.text
        } finally {
            recognizer.close()
        }
    }
}
