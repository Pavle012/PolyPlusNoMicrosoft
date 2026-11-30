package org.polyfrost.polyplus.client.network.http

import net.fabricmc.loader.api.FabricLoader
import java.io.File

/**
 * The personal login key issued by the backend, sent at login.
 * Read from `-Dpolyplus.loginKey=...` or from `<game dir>/polyplus/login_key.txt`.
 */
object LoginKey {
    const val HEADER = "X-Plus-Key"
    const val PROPERTY = "polyplus.loginKey"
    const val FILE_HINT = "polyplus/login_key.txt"

    private val file: File
        get() = File(FabricLoader.getInstance().gameDir.toFile(), FILE_HINT)

    fun read(): String? {
        System.getProperty(PROPERTY)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        return runCatching {
            file.takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun exists(): Boolean = read() != null

    fun save(key: String) {
        val target = file
        target.parentFile?.mkdirs()
        target.writeText(key.trim())
    }

    fun clear() {
        runCatching { file.delete() }
    }
}