package com.burixer85.minevera.voice.presentation

import android.speech.RecognizerIntent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecognizeSpeechIntentTest {

    private val intent = recognizeSpeechIntent(prompt = "Di qué añadir o quitar")

    @Test
    fun `listens in Spanish from Spain`() {
        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
        assertEquals("es-ES", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertEquals(5, intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 0))
    }

    // On phones without Google's offline Spanish pack (a Realme 6 with Android 11) asking for it makes Google answer
    // "La búsqueda por voz no está disponible"; left to itself, Google goes offline when it can.
    @Test
    fun `does not insist on the offline recogniser`() {
        assertFalse(intent.hasExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE))
    }
}
