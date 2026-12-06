package cn.hkim.addon.config

import cn.hkim.addon.Hkim
import cn.hkim.addon.config.settings.*
import cn.hkim.addon.features.Module
import cn.hkim.addon.features.ModuleManager
import cn.hkim.addon.utils.ColorUtils
import cn.hkim.addon.utils.JsonIO
import cn.hkim.addon.utils.PathUtils
import com.google.gson.JsonObject
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

object ModuleConfig {
    private val configFile: Path = PathUtils.file("hkim-config.json")
    private val bakDir: Path = PathUtils.subDir("bak")

    private var lastSaveTime = 0L
    private var backupDoneToday = false

    fun loadConfig() {
        if (Files.notExists(configFile)) {
            Hkim.logger.info("Config file not found, using defaults.")
            return
        }

        val rootJson = JsonIO.readOrNull<JsonObject>(configFile)
        if (rootJson != null) {
            for (module in ModuleManager.getAll()) {
                val moduleJson = rootJson.getAsJsonObject(module.id) ?: continue
                if (moduleJson.has("enabled")) {
                    module.enabled = moduleJson.get("enabled").asBoolean
                }
                applySettingsToModule(module, moduleJson)
                module.hudElements.forEach { it.loadFrom(moduleJson) }
            }
        }

        createBackup()
    }

    fun saveConfig() {
        val now = System.currentTimeMillis()
        if (now - lastSaveTime < 2000L) return
        lastSaveTime = now
        saveConfigInternal()
    }

    fun saveConfigImmediate() {
        lastSaveTime = 0L
        saveConfig()
    }

    private fun saveConfigInternal() {
        JsonIO.write(configFile, buildConfigJson())
    }

    private fun buildConfigJson(): JsonObject {
        val rootJson = JsonObject()

        for (module in ModuleManager.getAll()) {
            val moduleJson = JsonObject()
            moduleJson.addProperty("enabled", module.enabled)
            serializeModuleSettings(module, moduleJson)
            module.hudElements.forEach { it.saveTo(moduleJson) }

            if (moduleJson.entrySet().isNotEmpty()) {
                rootJson.add(module.id, moduleJson)
            }
        }

        return rootJson
    }

    private fun createBackup() {
        if (backupDoneToday) return

        try {
            if (Files.notExists(configFile)) return

            val dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val bakFile = bakDir.resolve("${dateStr}_hkim-config.json")

            Files.copy(configFile, bakFile, StandardCopyOption.REPLACE_EXISTING)
            backupDoneToday = true
            Hkim.logger.info("Config backup created: ${bakFile.fileName}")
        } catch (e: Exception) {
            Hkim.logger.error("Failed to create config backup: ${e.message}")
        }
    }

    private fun applySettingsToModule(module: Module, json: JsonObject) {
        for (setting in module.settings) {
            if (!setting.shouldSave) continue

            val key = setting.configKey
            if (!json.has(key)) continue

            try {
                val element = json.get(key)
                when (setting) {
                    is BooleanSetting -> setting.set(element.asBoolean)
                    is ColorSetting -> {
                        val rawValue = if (element.isJsonPrimitive && element.asJsonPrimitive.isNumber) {
                            element.asInt
                        } else {
                            ColorUtils.fromHexString(element.asString)
                        }
                        rawValue?.let { setting.set(it) }
                    }
                    is NumberSetting -> setting.set(snapNumber(element.asDouble, setting.min, setting.max, setting.step))
                    is KeybindSetting -> setting.setFromName(element.asString)
                    is TextSetting -> setting.set(element.asString)
                    is SelectorSetting -> {
                        val strVal = element.asString
                        if (strVal in setting.options) {
                            setting.select(strVal)
                        }
                    }
                }
            } catch (e: Exception) {
                Hkim.logger.warn("Failed to load setting '${setting.name}' in module '${module.id}': ${e.message}")
            }
        }
    }

    private fun serializeModuleSettings(module: Module, json: JsonObject) {
        for (setting in module.settings) {
            if (!setting.shouldSave) continue

            val key = setting.configKey
            val value = setting.get()

            when (setting) {
                is BooleanSetting -> json.addProperty(key, value as Boolean)
                is ColorSetting -> json.addProperty(key, ColorUtils.toHexString(value as Int))
                is NumberSetting -> json.addProperty(key, (cleanDoubleForJson(value as Number)))
                is KeybindSetting -> json.addProperty(key, KeybindSetting.keyCodeToName(value as Int, setting.keyType))
                is TextSetting -> json.addProperty(key, value as String)
                is SelectorSetting -> json.addProperty(key, setting.getSelected())
            }
        }
    }

    private fun cleanDoubleForJson(number: Number) = (number.toDouble() * 10000.0).roundToInt() / 10000.0

    private fun snapNumber(value: Double, min: Float, max: Float, step: Float): Float {
        val stepVal = step.toDouble()
        if (stepVal <= 0) return value.toFloat()

        val steps = ((value - min.toDouble()) / stepVal).roundToInt()
        var snapped = min.toDouble() + steps * stepVal
        snapped = snapped.coerceIn(min.toDouble(), max.toDouble())

        return snapped.toFloat()
    }
}