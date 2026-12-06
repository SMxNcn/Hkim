package cn.hkim.addon.utils

import cn.hkim.addon.Hkim
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.IOException
import java.lang.reflect.Type
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object FileIO {
    fun readBytes(path: Path): ByteArray? {
        if (!Files.isRegularFile(path)) return null
        return runCatching { Files.readAllBytes(path) }
            .onFailure { Hkim.logger.error("Failed to read file: $path", it) }
            .getOrNull()
    }

    fun writeBytesAtomic(path: Path, bytes: ByteArray): Boolean {
        var temp: Path? = null
        return try {
            val dir = path.toAbsolutePath().parent
            Files.createDirectories(dir)
            temp = Files.createTempFile(dir, "hkim-", ".tmp")
            Files.write(temp, bytes)
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: IOException) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (e: Exception) {
            Hkim.logger.error("Failed to write file: $path", e)
            runCatching { temp?.let { Files.deleteIfExists(it) } }
            false
        }
    }
}

object JsonIO {
    private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val compactGson: Gson = Gson()

    fun <T> readOrNull(path: Path, type: Type): T? = readOrNull(path, prettyGson, type)

    fun <T> readOrNull(path: Path, gson: Gson, type: Type): T? {
        val bytes = FileIO.readBytes(path) ?: return null
        return runCatching { gson.fromJson<T>(String(bytes, StandardCharsets.UTF_8), type) }
            .onFailure { Hkim.logger.error("Failed to parse JSON: $path", it) }
            .getOrNull()
    }

    inline fun <reified T> readOrNull(path: Path): T? = readOrNull(path, object : TypeToken<T>() {}.type)

    inline fun <reified T> readOrNull(path: Path, gson: Gson): T? =
        readOrNull(path, gson, object : TypeToken<T>() {}.type)

    fun <T> read(path: Path, type: Type, default: () -> T): T = readOrNull<T>(path, type) ?: default()

    fun <T> read(path: Path, gson: Gson, type: Type, default: () -> T): T =
        readOrNull<T>(path, gson, type) ?: default()

    inline fun <reified T> read(path: Path, default: () -> T): T = readOrNull<T>(path) ?: default()

    inline fun <reified T> read(path: Path, gson: Gson, default: () -> T): T =
        readOrNull<T>(path, gson) ?: default()

    fun write(path: Path, value: Any?, pretty: Boolean = true): Boolean =
        write(path, value, if (pretty) prettyGson else compactGson)

    fun write(path: Path, value: Any?, gson: Gson): Boolean {
        val bytes = runCatching { gson.toJson(value).toByteArray(StandardCharsets.UTF_8) }
            .getOrElse {
                Hkim.logger.error("Failed to serialize JSON: $path", it)
                return false
            }
        return FileIO.writeBytesAtomic(path, bytes)
    }
}
