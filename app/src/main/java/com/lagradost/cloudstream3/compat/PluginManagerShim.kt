package com.lagradost.cloudstream3.plugins

import java.util.concurrent.ConcurrentHashMap

/**
 * Clean-room stand-ins for CloudStream's app-module `PluginManager` + `PluginData`.
 * Tracks loaded `.cs3` plugins so plugins inspecting `currentlyLoading` or `getPluginsOnline` link cleanly.
 */
data class PluginData(
    val internalName: String,
    val isOnline: Boolean = false,
    val filePath: String = "",
    val url: String? = null,
    val version: Int = 1,
)

object PluginManager {
    @Volatile
    var currentlyLoading: String? = null

    private val registered = ConcurrentHashMap<String, Pair<PluginData, BasePlugin>>()

    fun register(data: PluginData, plugin: BasePlugin) {
        val key = data.filePath.ifBlank { data.internalName }
        registered[key] = data to plugin
    }

    fun unregister(absolutePath: String) {
        registered.remove(absolutePath)
    }

    fun clear() {
        currentlyLoading = null
        registered.clear()
    }

    fun getPluginsOnline(): Array<PluginData> =
        registered.values.map { it.first }.filter { it.isOnline }.toTypedArray()

    fun getPluginsLocal(): Array<PluginData> =
        registered.values.map { it.first }.filter { !it.isOnline }.toTypedArray()

    fun unloadPlugin(absolutePath: String) {
        registered.remove(absolutePath)
    }
}
