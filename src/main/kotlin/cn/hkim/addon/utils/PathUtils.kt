package cn.hkim.addon.utils

import cn.hkim.addon.Hkim
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path

object PathUtils {
    val root: Path = FabricLoader.getInstance().configDir.resolve("hkim")

    init {
        ensureDir(root)
    }

    fun subDir(vararg subPaths: String): Path {
        var path = root
        for (sub in subPaths) {
            path = path.resolve(sub)
        }
        ensureDir(path)
        return path
    }

    fun file(name: String, vararg subDirs: String): Path {
        val dir = if (subDirs.isEmpty()) root.also { ensureDir(it) } else subDir(*subDirs)
        return dir.resolve(name)
    }

    fun file(dir: Path, name: String, extension: String? = null): Path {
        val ext = extension?.trim()?.trimStart('.')?.takeIf { it.isNotEmpty() }
        val fileName = if (ext == null || name.endsWith(".$ext")) name else "$name.$ext"
        return dir.resolve(fileName)
    }

    private fun ensureDir(path: Path) {
        runCatching { Files.createDirectories(path) }
            .onFailure { Hkim.logger.error("Failed to create directory: $path", it) }
    }
}
