package cn.hkim.addon.utils.waypoints

import cn.hkim.addon.utils.JsonIO
import cn.hkim.addon.utils.PathUtils
import cn.hkim.addon.utils.modMessage
import com.google.gson.GsonBuilder
import net.minecraft.core.BlockPos
import java.nio.file.Files
import java.nio.file.Path

object FarmingWaypoints {
    private val gson = GsonBuilder().setPrettyPrinting().registerTypeAdapter(Action::class.java, ActionAdapter()).create()

    internal var currentWaypoints: MutableList<WaypointData> = mutableListOf()
        private set

    var activeFile: String = ""
        private set

    data class WaypointData(
        val id: Int,
        val x: Int,
        val y: Int,
        val z: Int,
        val action: Action
    ) {
        val blockPos: BlockPos get() = BlockPos(x, y, z)
    }

    data class Action(
        val forward: Boolean = false,
        val back: Boolean = false,
        val left: Boolean = false,
        val right: Boolean = false,
        val leftClick: Boolean = false
    )

    private val waypointsDir: Path = PathUtils.subDir("waypoints")

    fun listFiles(): List<String> {
        if (!Files.isDirectory(waypointsDir)) return emptyList()
        Files.list(waypointsDir).use { stream ->
            return stream
                .map { it.fileName.toString() }
                .filter { it.endsWith(".json") }
                .map { it.removeSuffix(".json") }
                .toList()
        }
    }

    fun load(filename: String) {
        activeFile = filename
        currentWaypoints.clear()
        val file = PathUtils.file(waypointsDir, filename, "json")
        if (Files.notExists(file)) {
            runCatching { Files.createFile(file) }
                .onFailure { modMessage("§cFailed to create waypoint file: ${it.message}") }
            modMessage("§7Created & loaded empty waypoint file: §b$filename.json")
            return
        }

        val loaded = JsonIO.readOrNull<List<WaypointData>>(file, gson)
        if (loaded == null) {
            modMessage("§cFailed to load waypoints.")
            return
        }
        currentWaypoints.clear()
        currentWaypoints.addAll(loaded)
        reindexWaypoints()
        modMessage("§7Loaded ${currentWaypoints.size} waypoints from §b$filename.json")
    }

    fun unload() {
        currentWaypoints.clear()
        activeFile = ""
        modMessage("§cWaypoints unloaded.")
    }

    fun addAt(pos: BlockPos, action: Action = Action()) {
        val nextId = if (currentWaypoints.isEmpty()) 1 else currentWaypoints.maxOfOrNull { it.id }?.plus(1) ?: 1
        val wp = WaypointData(nextId, pos.x, pos.y, pos.z, action)
        currentWaypoints.add(wp)
        saveAsync()
        modMessage("§7Added waypoint #${wp.id} at §a${pos.x}, ${pos.y}, ${pos.z}§7 with $action.")
    }

    fun removeAt(pos: BlockPos): Boolean {
        val index = currentWaypoints.indexOfFirst { it.blockPos == pos }
        return if (index != -1) {
            currentWaypoints.removeAt(index)
            reindexWaypoints()
            saveAsync()
            modMessage("§7Removed waypoint at §c${pos.x}, ${pos.y}, ${pos.z}§7.")
            true
        } else false
    }

    fun updateAt(pos: BlockPos, action: Action) {
        val index = currentWaypoints.indexOfFirst { it.blockPos == pos }

        if (index != -1) {
            val oldWp = currentWaypoints[index]
            val newWp = WaypointData(oldWp.id, oldWp.x, oldWp.y, oldWp.z, action)
            currentWaypoints[index] = newWp
            saveAsync()
            modMessage("§7Updated waypoint at §b${pos.x}, ${pos.y}, ${pos.z} §7with $action.")
        } else addAt(pos, action)
    }

    fun reload() {
        if (activeFile.isBlank()) {
            modMessage("§cNo active waypoint file.")
            return
        }
        currentWaypoints.clear()
        val file = PathUtils.file(waypointsDir, activeFile, "json")
        if (Files.notExists(file)) {
            modMessage("§c$activeFile.json not found.")
            return
        }

        val loaded = JsonIO.readOrNull<List<WaypointData>>(file, gson)
        if (loaded == null) {
            modMessage("§cFailed to reload waypoints.")
            return
        }

        currentWaypoints.addAll(loaded)
        reindexWaypoints()

        modMessage("§7Reloaded ${currentWaypoints.size} waypoints. §8[$activeFile]§r")
    }

    private fun reindexWaypoints() {
        val reindex = currentWaypoints.mapIndexed { index, wp ->
            wp.copy(id = index + 1)
        }.toMutableList()

        currentWaypoints.clear()
        currentWaypoints.addAll(reindex)
    }

    private fun saveAsync() {
        if (activeFile.isBlank()) return
        val file = PathUtils.file(waypointsDir, activeFile, "json")
        if (!JsonIO.write(file, currentWaypoints, gson)) {
            modMessage("§cFailed to save waypoints.")
        }
    }
}
