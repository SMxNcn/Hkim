package cn.hkim.addon.compat.iris

//? if 26.3 {
import cn.hkim.addon.utils.render.CustomRenderType
import com.mojang.renderpearl.api.pipeline.RenderPipeline
//? } else {
/*import cn.hkim.addon.utils.render.CustomRenderPipelines
import com.mojang.blaze3d.pipeline.RenderPipeline
*///? }
import net.fabricmc.loader.api.FabricLoader
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.api.v0.IrisProgram

enum class IrisShaderType {
    LINES,
    BASIC,
}

interface IrisCompatibility {
    fun registerPipeline(pipeline: RenderPipeline, shaderType: IrisShaderType) {}

    companion object : IrisCompatibility by resolve() {
        init {
            //? if 26.3 {
            registerPipeline(CustomRenderType.LINES_ESP.pipeline(), IrisShaderType.LINES)
            registerPipeline(CustomRenderType.LINES_TRANSLUCENT_ESP.pipeline(), IrisShaderType.LINES)
            registerPipeline(CustomRenderType.QUADS_ESP.pipeline(), IrisShaderType.BASIC)
            //? } else {
            /*registerPipeline(CustomRenderPipelines.LINES_ESP, IrisShaderType.LINES)
            registerPipeline(CustomRenderPipelines.LINES_TRANSLUCENT_ESP, IrisShaderType.LINES)
            registerPipeline(CustomRenderPipelines.QUADS_ESP, IrisShaderType.BASIC)
            *///? }
        }
    }
}

internal object IrisCompatImpl : IrisCompatibility {
    private val instance by lazy { IrisApi.getInstance() }

    override fun registerPipeline(pipeline: RenderPipeline, shaderType: IrisShaderType) {
        val type = when (shaderType) {
            IrisShaderType.BASIC -> IrisProgram.BASIC
            IrisShaderType.LINES -> IrisProgram.LINES
        }
        instance.assignPipeline(pipeline, type)
    }
}

internal object IrisCompatNoOp : IrisCompatibility

internal fun resolve(): IrisCompatibility {
    return if (FabricLoader.getInstance().isModLoaded("iris")) IrisCompatImpl else IrisCompatNoOp
}
