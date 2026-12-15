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
import java.util.zip.ZipFile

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

    private fun safeId(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "plugin" }

    fun installed(): List<CsInstalled> = listInstalled(app)

    fun isInstalled(plugin: CsPluginInfo, repoUrl: String): Boolean {
        val rawName = plugin.internalName.ifBlank { plugin.name }
        val rTag = tag(repoUrl)
        return installed().any { (it.internalName == rawName || it.internalName == safeId(rawName)) && it.repoTag == rTag }
    }

    fun installedVersion(plugin: CsPluginInfo, repoUrl: String): Int? {
        val rawName = plugin.internalName.ifBlank { plugin.name }
        val rTag = tag(repoUrl)
        return installed().firstOrNull { (it.internalName == rawName || it.internalName == safeId(rawName)) && it.repoTag == rTag }?.version
    }

    suspend fun install(plugin: CsPluginInfo, repoUrl: String): Int = withContext(Dispatchers.IO) {
        val rawName = plugin.internalName.ifBlank { plugin.name }
        val safeName = safeId(rawName)
        val rTag = tag(repoUrl)
        installed().filter { (it.internalName == rawName || it.internalName == safeName) && it.repoTag == rTag }.forEach { remove(it) }
        val f = File(dir, "$safeName@${plugin.version}@$rTag.cs3")
        runCatching {
            if (f.exists()) {
                f.setWritable(true)
                f.delete()
            }
        }
        Http.download(plugin.url, f)
        // Verify valid ZIP/DEX container (reject HTML error pages silently saved as .cs3)
        val isZip = runCatching {
            f.inputStream().use { ins ->
                val sig = ByteArray(2)
                ins.read(sig) == 2 && sig[0] == 0x50.toByte() && sig[1] == 0x4B.toByte()
            }
        }.getOrDefault(false)
        if (!isZip) {
            runCatching { f.setWritable(true); f.delete() }
            throw IllegalStateException("${plugin.name} download was not a valid .cs3 archive")
        }

        val before = APIHolder.allProviders.count { it.sourcePlugin == f.nameWithoutExtension }
        val res = load(f)
        if (res.isFailure) {
            runCatching { f.setWritable(true); f.delete() }
            val err = res.exceptionOrNull()
            val reason = err?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "incompatible plugin"
            throw IllegalStateException("${plugin.name} couldn't be loaded ($reason)")
        }
        APIHolder.allProviders.count { it.sourcePlugin == f.nameWithoutExtension } - before
    }

    fun uninstall(plugin: CsPluginInfo, repoUrl: String) {
        val rawName = plugin.internalName.ifBlank { plugin.name }
        val safeName = safeId(rawName)
        val rTag = tag(repoUrl)
        installed().filter { (it.internalName == rawName || it.internalName == safeName) && it.repoTag == rTag }.forEach { remove(it) }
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

    private fun readManifestText(file: File, loader: ClassLoader): String? {
        loader.getResourceAsStream("manifest.json")?.bufferedReader()?.use { return it.readText() }
        return runCatching {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("manifest.json") ?: zip.getEntry("plugin.json") ?: return@use null
                zip.getInputStream(entry).bufferedReader().use { it.readText() }
            }
        }.getOrNull()
    }

    private fun instantiatePlugin(clazz: Class<*>): Any {
        return runCatching {
            clazz.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
        }.getOrElse {
            runCatching {
                clazz.getField("INSTANCE").get(null)
            }.getOrElse {
                clazz.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }.newInstance(app)
            }
        }
    }

    private fun load(file: File): Result<Unit> {
        if (loaded.contains(file.absolutePath)) return Result.success(Unit)
        return try {
            // Android 14+ rejects loading DEX files that remain writable
            if (file.canWrite()) {
                file.setWritable(false, false)
                file.setReadOnly()
            }
            val loader = PathClassLoader(file.absolutePath, app.classLoader)
            val manifestRaw = readManifestText(file, loader)
                ?: return Result.failure(IllegalStateException("Missing manifest.json in .cs3"))
            val manifest = JSONObject(manifestRaw)
            val className = manifest.optString("pluginClassName").ifBlank { manifest.optString("mainClass") }
            if (className.isEmpty()) {
                return Result.failure(IllegalStateException("Missing pluginClassName in manifest"))
            }
            if (className.contains("aniyomi", true) || manifest.optString("name").contains("aniyomi", true)) {
                return Result.failure(IllegalStateException("Aniyomi wrapper plugins are unsupported"))
            }

            val clazz = loader.loadClass(className)
            val rawInstance = instantiatePlugin(clazz)
            val fileId = file.nameWithoutExtension

            if (rawInstance is BasePlugin) {
                rawInstance.filename = fileId
                if (rawInstance is Plugin && manifest.optBoolean("requiresResources")) {
                    rawInstance.resources = runCatching { resourcesFor(file) }.getOrNull()
                }
                val err = runCatching {
                    if (rawInstance is Plugin) rawInstance.load(app) else rawInstance.load()
                }.exceptionOrNull()
                val registered = APIHolder.allProviders.any { it.sourcePlugin == fileId }
                if (err != null && !registered) throw err
                loaded.add(file.absolutePath)
                if (rawInstance is Plugin) pluginsByFile[fileId] = rawInstance
                Result.success(Unit)
            } else if (rawInstance is MainAPI) {
                rawInstance.sourcePlugin = fileId
                synchronized(APIHolder.allProviders) {
                    APIHolder.allProviders.add(rawInstance)
                }
                loaded.add(file.absolutePath)
                Result.success(Unit)
            } else {
                Result.failure(ClassCastException("${rawInstance.javaClass.name} is not a CloudStream Plugin"))
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Load failed for ${file.name}", t)
            Result.failure(t)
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
