package cn.hkim.addon.compat.iris

import cn.hkim.addon.utils.render.CustomRenderType
//? if 26.3 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline
//? } else {
//import com.mojang.blaze3d.pipeline.RenderPipeline
//? }
import net.fabricmc.loader.api.FabricLoader
//? if 26.3 {
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.api.v0.IrisProgram
//? }
import net.minecraft.client.renderer.rendertype.RenderType

enum class IrisShaderType {
    LINES,
    BASIC,
}

interface IrisCompatibility {
    fun registerPipeline(pipeline: RenderPipeline, shaderType: IrisShaderType) {}
    fun registerRenderType(pipeline: RenderType, shaderType: IrisShaderType) {
        //? if 26.3 {
        registerPipeline(pipeline.pipeline(), shaderType)
        //? }
    }

    companion object : IrisCompatibility by resolve() {
        init {
            registerRenderType(CustomRenderType.LINES_ESP, IrisShaderType.LINES)
            registerRenderType(CustomRenderType.LINES_TRANSLUCENT_ESP, IrisShaderType.LINES)
            registerRenderType(CustomRenderType.QUADS_ESP, IrisShaderType.BASIC)
        }
    }
}

//? if 26.3 {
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
//? }

internal object IrisCompatNoOp : IrisCompatibility

internal fun resolve(): IrisCompatibility {
    //? if 26.3 {
    return if (FabricLoader.getInstance().isModLoaded("iris")) IrisCompatImpl else IrisCompatNoOp
    //? } else {
    //return IrisCompatNoOp
    //? }
}
