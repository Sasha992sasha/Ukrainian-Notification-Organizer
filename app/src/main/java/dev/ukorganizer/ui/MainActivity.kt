package dev.ukorganizer.ui

import android.content.pm.PackageManager
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ukorganizer.device.*
import dev.ukorganizer.diagnostics.Diagnostics
import dev.ukorganizer.root.RootManager
import dev.ukorganizer.translation.PhoneLanguageTranslator
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "UkOrganizer-UI") }
    private val main = Handler(Looper.getMainLooper())
    private val root = RootManager()
    private val config by lazy { DeviceConfigManager(root) }
    private val tests by lazy { Diagnostics(this) }
    override fun onCreate(state: Bundle?) { super.onCreate(state); if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 707); setContent { App() } }
    override fun onDestroy() { worker.shutdownNow(); root.close(); super.onDestroy() }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable private fun App() {
        var busy by remember { mutableStateOf(false) }
        var statuses by remember { mutableStateOf(listOf("Root-доступ: не перевірено", "Xposed hook: не підтверджено", "Модель ML Kit: не перевірено", "Конфігурація Organizer: не перевірено", "Конфігурація Summaries: не перевірено", "Останній тест Organizer: Не підтверджено", "Останній тест Summaries: Не підтверджено")) }
        fun setup() { busy = true; worker.execute {
            val r = root.checkRoot(); val ok = root.isUidZero(r)
            val result = if (!ok) statuses.mapIndexed { i, s -> if (i == 0) "Root-доступ: відсутній — надайте root вручну через KernelSU Manager" else s } else {
                val before = runCatching { config.applyUkrainian(listOf(LanguageOverrides.BUNDLE, LanguageOverrides.SUMMARIES)) }.getOrNull()
                var model = runCatching { PhoneLanguageTranslator.isModelDownloaded("uk") }.getOrDefault(false)
                if (!model) { runCatching { PhoneLanguageTranslator.downloadModel("uk") }; model = runCatching { PhoneLanguageTranslator.isModelDownloaded("uk") }.getOrDefault(false) }
                val b = config.read(LanguageOverrides.BUNDLE); val s = config.read(LanguageOverrides.SUMMARIES)
                listOf("Root-доступ: надано (UID 0)", "Xposed hook: активність не підтверджена з UI", "Модель ML Kit: ${if (model) "готова" else "не готова"}", "Конфігурація Organizer: ${if (b.value != null && LanguageOverrides.isValid(b.value!!)) "перевірена" else "помилка"}", "Конфігурація Summaries: ${if (s.value != null && LanguageOverrides.isValid(s.value!!)) "перевірена" else "помилка"}", "Останній тест Organizer: Не підтверджено", "Останній тест Summaries: Не підтверджено")
            }; main.post { statuses = result; busy = false }
        } }
        fun test() { val id = System.currentTimeMillis(); tests.postTestNotification("Українська реклама $id", "Спеціальна українська пропозиція доступна сьогодні. Доставка безкоштовна."); tests.postTestNotification("Українське резюме $id", "Це довге українське сповіщення призначене для перевірки нативної Notification Summaries через Gemini Nano. ".repeat(8)); statuses = statuses.dropLast(2) + listOf("Останній тест Organizer: Не підтверджено — перевірте категорію в Google", "Останній тест Summaries: Не підтверджено — перевірте key_summarization") }
        MaterialTheme { Scaffold(topBar = { TopAppBar(title = { Text("Ukrainian Notification Organizer") }) }) { pad -> Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { statuses.forEach { Text(it) }; Button(::setup, Modifier.fillMaxWidth(), enabled = !busy) { Text("Перевірити та налаштувати") }; Button(::test, Modifier.fillMaxWidth(), enabled = !busy) { Text("Тестувати функції") }; if (busy) LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Після зміни DeviceConfig може знадобитися soft restart ASI.") } } }
    }
}
