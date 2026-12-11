package dev.ukorganizer.translation

import android.content.res.Resources
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import android.util.Log
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * On-device ML Kit Translation + Language ID helper translating between English and the phone's
 * language. Calls block on Tasks and must not run on the main thread.
 */
object PhoneLanguageTranslator {

    enum class Status { OK, MODEL_NOT_READY, UNSUPPORTED, ERROR }

    class Result(val status: Status, val lines: List<String>? = null, val detail: String = status.name)

    private const val ENGLISH_TAG = "en"
    private const val ENGLISH_CONFIDENCE = 0.5f
    private const val TARGET_CONFIDENCE = 0.5f
    private const val IDENTIFY_TIMEOUT_SECONDS = 5L
    private const val TRANSLATE_TIMEOUT_SECONDS = 20L
    private const val CHECK_TIMEOUT_SECONDS = 10L
    private const val TO_ENGLISH_TIMEOUT_SECONDS = 5L

    private val lock = Any()
    private var translator: Pair<String, Translator>? = null
    private var toEnglish: Pair<String, Translator>? = null
    private val languageId: LanguageIdentifier by lazy {
        LanguageIdentification.getClient(
            LanguageIdentificationOptions.Builder().setConfidenceThreshold(0.01f).build()
        )
    }

    fun phoneLocale(): Locale =
        Resources.getSystem().configuration.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()

    /** ML Kit language code for [locale], or null if unsupported or already English. */
    fun targetLanguage(locale: Locale = Locale.forLanguageTag("uk")): String? =
        TranslateLanguage.fromLanguageTag(locale.language)?.takeIf { it == "uk" }

    /** Returns true when the on-device translation model for [target] is downloaded. */
    fun isModelDownloaded(target: String): Boolean = Tasks.await(
        RemoteModelManager.getInstance().isModelDownloaded(TranslateRemoteModel.Builder(target).build()),
        CHECK_TIMEOUT_SECONDS,
        TimeUnit.SECONDS
    )

    /** Downloads the model for [target] if needed, blocking until ready. */
    fun downloadModel(target: String) {
        Tasks.await(translator(target).downloadModelIfNeeded(DownloadConditions.Builder().build()))
    }

    /** Translates English entries in [lines] into the phone's language, keeping non-English lines. */
    fun fromEnglish(lines: List<String>): Result {
        val target = targetLanguage() ?: return Result(Status.UNSUPPORTED)
        val english = try {
            lines.map { it.isNotBlank() && isEnglish(it, target) }
        } catch (_: Exception) {
            return Result(Status.ERROR)
        }
        if (english.none { it }) return Result(Status.OK, lines)
        return try {
            if (!isModelDownloaded(target)) return Result(Status.MODEL_NOT_READY)
            val client = translator(target)
            val result = lines.mapIndexed { index, line ->
                if (!english[index]) return@mapIndexed line
                Tasks.await(client.translate(line), TRANSLATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    ?.takeIf { it.isNotBlank() } ?: return Result(Status.ERROR)
            }
            Result(Status.OK, result)
        } catch (_: Exception) {
            Result(Status.ERROR)
        }
    }

    /** Translates [text] into English when identified as the phone's language. */
    fun toEnglish(text: String, timeoutSeconds: Long = TO_ENGLISH_TIMEOUT_SECONDS): Result {
        val target = targetLanguage() ?: return fallback(Status.UNSUPPORTED, "uk_target_unavailable")
        if (text.isBlank()) return fallback(Status.UNSUPPORTED, "blank_text")
        val started = System.nanoTime()
        diag("language_id start target=$target timeout_s=$timeoutSeconds")
        return try {
            val found = Tasks.await(languageId.identifyPossibleLanguages(text), timeoutSeconds, TimeUnit.SECONDS)
            val phone = found.filter { TranslateLanguage.fromLanguageTag(it.languageTag) == target }
                .maxOfOrNull { it.confidence } ?: 0f
            val best = found.maxByOrNull { it.confidence }
            diag("language_id result best=${best?.languageTag ?: "none"} confidence=${best?.confidence ?: 0f} uk_confidence=$phone candidates=${found.size}")
            if (phone < TARGET_CONFIDENCE) return fallback(Status.UNSUPPORTED, "uk_confidence_below_threshold", started)
            diag("translation_model check start language=$target timeout_s=$CHECK_TIMEOUT_SECONDS")
            val downloaded = isModelDownloaded(target)
            diag("translation_model check result downloaded=$downloaded")
            if (!downloaded) return fallback(Status.MODEL_NOT_READY, "translation_model_not_downloaded", started)
            diag("translation start language=$target timeout_s=$timeoutSeconds")
            val english = Tasks.await(toEnglishTranslator(target).translate(text), timeoutSeconds, TimeUnit.SECONDS)
                ?.takeIf { it.isNotBlank() } ?: return fallback(Status.ERROR, "empty_translation", started)
            val elapsed = (System.nanoTime() - started) / 1_000_000
            diag("translation finished status=OK duration_ms=$elapsed")
            Result(Status.OK, listOf(english), "translated")
        } catch (e: Exception) {
            fallback(Status.ERROR, "${e.javaClass.simpleName}", started)
        }
    }

    private fun fallback(status: Status, reason: String, started: Long? = null): Result {
        val suffix = started?.let { " duration_ms=${(System.nanoTime() - it) / 1_000_000}" } ?: ""
        diag("fallback status=$status reason=$reason$suffix")
        return Result(status, detail = reason)
    }

    private fun diag(message: String) {
        Log.i("UkOrganizer", message)
    }

    private fun isEnglish(line: String, target: String): Boolean {
        val found = Tasks.await(languageId.identifyPossibleLanguages(line), IDENTIFY_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        val best = found.maxByOrNull { it.confidence } ?: return false
        val english = found.firstOrNull { it.languageTag == ENGLISH_TAG }?.confidence ?: 0f
        val phone = found.filter { TranslateLanguage.fromLanguageTag(it.languageTag) == target }
            .maxOfOrNull { it.confidence } ?: 0f
        return best.languageTag == ENGLISH_TAG && english >= ENGLISH_CONFIDENCE && phone < TARGET_CONFIDENCE
    }

    private fun toEnglishTranslator(target: String): Translator = synchronized(lock) {
        toEnglish?.takeIf { it.first == target }?.second ?: run {
            toEnglish?.second?.close()
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(target)
                    .setTargetLanguage(TranslateLanguage.ENGLISH)
                    .build()
            ).also { toEnglish = target to it }
        }
    }

    private fun translator(target: String): Translator = synchronized(lock) {
        translator?.takeIf { it.first == target }?.second ?: run {
            translator?.second?.close()
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(target)
                    .build()
            ).also { translator = target to it }
        }
    }

}
