package cn.hkim.addon.utils.render

import com.mojang.renderpearl.api.pipeline.*
import com.mojang.blaze3d.vertex.DefaultVertexFormat
//? if 26.3 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import net.minecraft.client.renderer.RenderPipelines
//? } else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.pipeline.RenderPipelines
*///? }
import net.minecraft.resources.Identifier

object CustomRenderPipelines {

    // 26.4 removed the old LINES/DEBUG_FILLED/GUI snippets. The replacements are the
    // snippet the built-in factories use, plus the explicit shaders/bind groups below.
    private val LINES_BASE: RenderPipeline.Snippet =
        //? if 26.3 {
        RenderPipelines.LINES_SNIPPET
        //? } else {
        //RenderPipelines.MATRICES_FOG_SNIPPET
        //? }

    private val DEBUG_FILLED_BASE: RenderPipeline.Snippet =
        //? if 26.3 {
        RenderPipelines.DEBUG_FILLED_SNIPPET
        //? } else {
        //RenderPipelines.GLOBALS_SNIPPET
        //? }

    private val GUI_BASE: RenderPipeline.Snippet =
        //? if 26.3 {
        RenderPipelines.GUI_SNIPPET
        //? } else {
        //RenderPipelines.GLOBALS_SNIPPET
        //? }

    private fun registered(pipeline: RenderPipeline): RenderPipeline {
        //? if 26.3 {
        return RenderPipelines.register(pipeline)
        //? } else {
        //return pipeline
        //? }
    }

    val LINES_ESP: RenderPipeline = registered(
        RenderPipeline.builder(LINES_BASE)
            .withLocation("lines_esp")
            //? if 26.3 {
            //? } else {
            /*.withVertexShader(Identifier.fromNamespaceAndPath("minecraft", "core/rendertype_lines"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("minecraft", "core/rendertype_lines"))
            *///? }
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withCull(false)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, true))
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .build()
    )

    val LINES_TRANSLUCENT_ESP: RenderPipeline = registered(
        RenderPipeline.builder(LINES_BASE)
            .withLocation("lines_translucent_esp")
            //? if 26.3 {
            //? } else {
            /*.withVertexShader(Identifier.fromNamespaceAndPath("minecraft", "core/rendertype_lines"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("minecraft", "core/rendertype_lines"))
            *///? }
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withCull(false)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .build()
    )

    val QUADS_ESP: RenderPipeline = registered(
        RenderPipeline.builder(DEBUG_FILLED_BASE)
            .withLocation("quads_esp")
            //? if 26.3 {
            //? } else {
            /*.withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader(Identifier.fromNamespaceAndPath("minecraft", "core/position_color"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("minecraft", "core/position_color"))
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            *///? }
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withCull(false)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .build()
    )


    val BACKGROUND: RenderPipeline = registered(
        RenderPipeline.builder(GUI_BASE)
            .withLocation(Identifier.fromNamespaceAndPath("hkim", "background"))
            //? if 26.3 {
            //? } else {
            /*.withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            *///? }
            .withVertexShader(Identifier.fromNamespaceAndPath("hkim", "core/bg"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("hkim", "core/bg"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withBindGroupLayout(
                BindGroupLayout.builder()
                    .withUniform("HkimBackground", UniformType.UNIFORM_BUFFER)
                    .build()
            )
            //? if 26.3 {
            //? } else {
            //.withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            //? }
            .withCull(false)
            .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build()
    )
}