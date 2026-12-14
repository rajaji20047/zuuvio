package com.zuuvio.app.cs

import android.content.Context
import android.util.Log
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.zuuvio.app.data.reikai.Http
import com.zuuvio.app.model.CsPluginInfo
import dalvik.system.PathClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Collections

data class CsInstalled(val internalName: String, val version: Int, val repoTag: String, val file: File) {
    val fileId: String get() = file.nameWithoutExtension
}

/**
 * Loads and executes CloudStream `.cs3` plugins inside Zuuvio via PathClassLoader.
 */
class CsHost private constructor(private val app: Context) {
    private val dir: File by lazy { File(app.filesDir, "cs3").apply { mkdirs() } }
    private val loaded = Collections.synchronizedSet(HashSet<String>())
    private val pluginsByFile = Collections.synchronizedMap(HashMap<String, Plugin>())
    private val pristineClient by lazy { com.lagradost.cloudstream3.app.baseClient }

    init {
        com.lagradost.cloudstream3.CloudStreamApp.setContext(app)
        runCatching { com.lagradost.api.setContext(java.lang.ref.WeakReference<Any>(app)) }
        runCatching { com.lagradost.cloudstream3.ui.settings.Globals.resolveFrom(app) }
        runCatching {
            com.lagradost.cloudstream3.app.baseClient = pristineClient.newBuilder()
                .cookieJar(WebkitCookieJar())
                .addNetworkInterceptor(CfClearance.interceptor)
                .build()
        }.onFailure { Log.w(TAG, "Couldn't configure shared CloudStream client", it) }
    }

    fun tag(repoUrl: String): String = Integer.toHexString(repoUrl.lowercase().hashCode())

    fun installed(): List<CsInstalled> = listInstalled(app)

    fun isInstalled(plugin: CsPluginInfo, repoUrl: String): Boolean =
        installed().any { it.internalName == plugin.internalName.ifBlank { plugin.name } && it.repoTag == tag(repoUrl) }

    fun installedVersion(plugin: CsPluginInfo, repoUrl: String): Int? =
        installed().firstOrNull { it.internalName == plugin.internalName.ifBlank { plugin.name } && it.repoTag == tag(repoUrl) }?.version

    suspend fun install(plugin: CsPluginInfo, repoUrl: String): Int = withContext(Dispatchers.IO) {
        val name = plugin.internalName.ifBlank { plugin.name }
        installed().filter { it.internalName == name && it.repoTag == tag(repoUrl) }.forEach { remove(it) }
        val f = File(dir, "$name@${plugin.version}@${tag(repoUrl)}.cs3")
        Http.download(plugin.url, f)
        val before = APIHolder.allProviders.count { it.sourcePlugin == f.nameWithoutExtension }
        if (!load(f)) {
            f.delete()
            throw IllegalStateException("${plugin.name} couldn’t be loaded")
        }
        APIHolder.allProviders.count { it.sourcePlugin == f.nameWithoutExtension } - before
    }

    fun uninstall(plugin: CsPluginInfo, repoUrl: String) {
        val name = plugin.internalName.ifBlank { plugin.name }
        installed().filter { it.internalName == name && it.repoTag == tag(repoUrl) }.forEach { remove(it) }
    }

    fun uninstallRepo(repoUrl: String) =
        installed().filter { it.repoTag == tag(repoUrl) }.forEach { remove(it) }

    private fun remove(i: CsInstalled) {
        val providers = APIHolder.allProviders
        synchronized(providers) {
            providers.filter { it.sourcePlugin == i.fileId }.forEach { api ->
                providers.remove(api)
                runCatching { APIHolder.removePluginMapping(api) }
            }
        }
        loaded.remove(i.file.absolutePath)
        pluginsByFile.remove(i.fileId)
        runCatching { i.file.setWritable(true); i.file.delete() }
    }

    @Volatile
    private var startupDone = false

    suspend fun ensureLoaded() {
        if (startupDone) return
        withContext(Dispatchers.IO) {
            synchronized(this@CsHost) {
                if (startupDone) return@withContext
                installed().forEach { load(it.file) }
                runCatching {
                    com.lagradost.cloudstream3.MainActivity.mainPluginsLoadedEvent(true)
                    com.lagradost.cloudstream3.MainActivity.afterPluginsLoadedEvent(true)
                    com.lagradost.cloudstream3.MainActivity.afterRepositoryLoadedEvent(true)
                }
                startupDone = true
            }
        }
    }

    private fun load(file: File): Boolean {
        if (loaded.contains(file.absolutePath)) return true
        return try {
            if (file.canWrite()) file.setReadOnly()
            val loader = PathClassLoader(file.absolutePath, app.classLoader)
            val manifest = JSONObject(
                loader.getResourceAsStream("manifest.json")?.bufferedReader()?.use { it.readText() } ?: return false
            )
            val className = manifest.optString("pluginClassName")
            if (className.isEmpty()) return false
            if (className.contains("aniyomi", true) || manifest.optString("name").contains("aniyomi", true)) return false
            val instance = loader.loadClass(className).getDeclaredConstructor().newInstance() as BasePlugin
            val fileId = file.nameWithoutExtension
            instance.filename = fileId
            if (instance is Plugin && manifest.optBoolean("requiresResources")) instance.resources = resourcesFor(file)
            val err = runCatching { if (instance is Plugin) instance.load(app) else instance.load() }.exceptionOrNull()
            val registered = APIHolder.allProviders.any { it.sourcePlugin == fileId }
            if (err != null && !registered) throw err
            loaded.add(file.absolutePath)
            if (instance is Plugin) pluginsByFile[fileId] = instance
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Load failed for ${file.name}: ${t.message}")
            false
        }
    }

    private fun resourcesFor(file: File): android.content.res.Resources {
        val assets = android.content.res.AssetManager::class.java.getDeclaredConstructor().newInstance()
        android.content.res.AssetManager::class.java.getMethod("addAssetPath", String::class.java).invoke(assets, file.absolutePath)
        return android.content.res.Resources(assets, app.resources.displayMetrics, app.resources.configuration)
    }

    fun apis(): List<MainAPI> = synchronized(APIHolder.allProviders) { APIHolder.allProviders.toList() }

    companion object {
        const val TAG = "CloudStream"

        fun listInstalled(context: Context): List<CsInstalled> =
            File(context.applicationContext.filesDir, "cs3").listFiles()
                ?.filter { it.isFile && it.extension == "cs3" }
                ?.mapNotNull { f ->
                    val p = f.nameWithoutExtension.split('@')
                    if (p.size < 3) null else CsInstalled(p[0], p[1].toIntOrNull() ?: 0, p[2], f)
                }.orEmpty()

        @Volatile
        private var inst: CsHost? = null

        fun get(context: Context): CsHost =
            inst ?: synchronized(this) { inst ?: CsHost(context.applicationContext).also { inst = it } }
    }
}
