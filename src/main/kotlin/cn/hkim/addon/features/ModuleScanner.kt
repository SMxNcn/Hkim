package cn.hkim.addon.features

import net.fabricmc.loader.api.FabricLoader
import java.io.File
import java.net.JarURLConnection
import java.net.URL

object ModuleScanner {
    private const val BASE_PACKAGE = "cn.hkim.addon.features.impl"
    private val targetPackages = Category.entries.map { "$BASE_PACKAGE.${it.name.lowercase()}" }

    fun discoverModules(): List<Module> {
        val classLoader = ModuleScanner::class.java.classLoader
        val modules = mutableListOf<Module>()

        for (packageName in targetPackages) {
            val resources = classLoader.getResources(packageName.replace('.', '/'))
            while (resources.hasMoreElements()) {
                val resource = resources.nextElement()
                when (resource.protocol) {
                    "file" -> scanDirectory(File(resource.toURI()), packageName, modules, classLoader)
                    "jar" -> scanJar(resource, packageName, modules, classLoader)
                }
            }
        }
        return modules
    }

    private fun scanDirectory(dir: File, packageName: String, modules: MutableList<Module>, classLoader: ClassLoader) {
        if (!dir.exists() || !dir.isDirectory) return

        dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".class") && '$' !in it.name }
            ?.forEach { file ->
                val className = "$packageName.${file.name.removeSuffix(".class")}"
                loadAndCheckModule(className, modules, classLoader)
            }
    }

    private fun scanJar(resource: URL, packageName: String, modules: MutableList<Module>, classLoader: ClassLoader) {
        val connection = resource.openConnection() as? JarURLConnection ?: return
        val prefix = "${packageName.replace('.', '/')}/"

        connection.jarFile.use { jar ->
            jar.entries().asSequence()
                .filter { it.name.startsWith(prefix) && it.name.endsWith(".class") }
                .filter { it.name.substring(prefix.length).let { name -> '/' !in name && '$' !in name } }
                .forEach { entry ->
                    val className = entry.name.replace('/', '.').removeSuffix(".class")
                    loadAndCheckModule(className, modules, classLoader)
                }
        }
    }

    private fun loadAndCheckModule(className: String, modules: MutableList<Module>, classLoader: ClassLoader) {
        try {
            val clazz = Class.forName(className, false, classLoader)

            if (!Module::class.java.isAssignableFrom(clazz) || clazz == Module::class.java) return
            if (!clazz.isAnnotationPresent(ModuleInfo::class.java)) return
            if (clazz.isAnnotationPresent(DevModule::class.java) && !FabricLoader.getInstance().isDevelopmentEnvironment) return
            val instance = clazz.kotlin.objectInstance as? Module ?: return

            modules.add(instance)
        } catch (_: Throwable) { }
    }
}