package dev.ukorganizer.xposed

import android.app.AndroidAppHelper
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.util.Log
import dev.ukorganizer.BuildConfig
import dev.ukorganizer.utils.DexKitSession
import dev.ukorganizer.utils.extensions.callSafely
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.Collections
import java.util.concurrent.Callable
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

object NotificationClassifierHooks {
    private const val TAG = "UkOrganizer"
    private val uri = Uri.parse("content://${BuildConfig.APPLICATION_ID}.translation")
    private val cache = Collections.synchronizedMap(object : LinkedHashMap<String, String>(16, .75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, String>) = size > 128
    })

    fun install(p: XC_LoadPackage.LoadPackageParam) {
        try {
            DexKitSession.withDexKit(p.appInfo.sourceDir) { d ->
                val method = d.findMethod { matcher { usingStrings("classifyByModelType: unknown model type!") } }
                    .mapNotNull { runCatching { it.getMethodInstance(p.classLoader) }.getOrNull() }
                    .single { it.parameterCount == 3 && it.parameterTypes[0].isEnum && it.parameterTypes[1] == Long::class.javaPrimitiveType && it.parameterTypes[2] == String::class.java && it.returnType == FloatArray::class.java }
                XposedBridge.hookMethod(method, object : XC_MethodHook() {
                    override fun beforeHookedMethod(x: MethodHookParam) {
                        Log.i(TAG, "classifier call method=${method.name} args=${x.args.size}")
                        XposedBridge.log("UkOrganizer: classifier call method=${method.name} args=${x.args.size}")
                        val modelType = x.args.getOrNull(0)?.javaClass?.name ?: "null"
                        val modelHandle = x.args.getOrNull(1)?.toString()?.let { if (it.length > 16) it.take(16) else it } ?: "null"
                        val text = x.args.getOrNull(2) as? String ?: run { fallback("text_arg_not_string"); return }
                        Log.i(TAG, "classifier args modelType=$modelType handlePresent=${modelHandle != "null"} textLength=${text.length}")
                        XposedBridge.log("UkOrganizer: classifier args modelType=$modelType handlePresent=${modelHandle != "null"} textLength=${text.length}")
                        val main = Looper.myLooper() == Looper.getMainLooper()
                        diag("classifier thread=${Thread.currentThread().name} main=$main")
                        if (text.isBlank()) { fallback("blank_text"); return }
                        if (!isEnabled()) { diag("classifier disabled by user"); return }
                        if (main) { fallback("main_thread"); return }
                        val wasCached = cache.containsKey(text)
                        diag("cache ${if (wasCached) "hit" else "miss"}")
                        diag("ipc start timeout_ms=5000")
                        val english = cache[text] ?: translate(text)?.also { cache[text] = it } ?: run { fallback("translation_unavailable"); return }
                        x.args[2] = english
                        diag("classifier argument replaced cacheHit=$wasCached")
                    }
                })
                XposedBridge.log("UkOrganizer: hook installed on ${method.declaringClass.name}.${method.name}")
            }
        } catch (t: Throwable) {
            XposedBridge.log("UkOrganizer: hook unavailable: ${t.javaClass.simpleName}")
        }
    }

    private fun translate(text: String): String? {
        val resolver = AndroidAppHelper.currentApplication()?.contentResolver ?: return null
        val started = System.nanoTime()
        val request = FutureTask(Callable {
            resolver.callSafely(uri, "to_english", null, Bundle().apply { putString("text", text) })
        })
        Thread(request, "UkOrganizer-IPC").start()
        val result = try {
            request.get(5, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            request.cancel(true)
            fallback("ipc_timeout_5000ms")
            return null
        } catch (t: Throwable) {
            fallback("ipc_${t.javaClass.simpleName}")
            return null
        } ?: run { fallback("ipc_no_result"); return null }
        val status = result.getString("status") ?: "missing_status"
        val detail = result.getString("detail") ?: "none"
        diag("ipc finished status=$status detail=$detail duration_ms=${(System.nanoTime() - started) / 1_000_000}")
        if (status != "OK") { fallback("provider_$detail"); return null }
        return result.getString("text")?.takeIf { it.isNotBlank() } ?: run { fallback("provider_empty_translation"); null }
    }

    private fun isEnabled(): Boolean {
        val resolver = AndroidAppHelper.currentApplication()?.contentResolver ?: return true
        return runCatching { resolver.callSafely(uri, "organizer_state", null, Bundle())?.getBoolean("enabled", true) ?: true }.getOrDefault(true)
    }

    private fun fallback(reason: String) = diag("fallback reason=$reason")
    private fun diag(message: String) {
        Log.i(TAG, message)
        XposedBridge.log("UkOrganizer: $message")
    }
}
