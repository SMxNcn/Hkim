package cn.hkim.addon.utils.render

import net.minecraft.client.renderer.rendertype.LayeringTransform
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType

object CustomRenderType {
    val LINES_ESP: RenderType = RenderType.create(
        "lines-esp",
        //? if 26.3 {
        RenderSetup.builder(CustomRenderPipelines.LINES_ESP)
        //? } else {
        //RenderSetup.nonOitBuilder(CustomRenderPipelines.LINES_ESP)
        //? }
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup()
    )

    val LINES_TRANSLUCENT_ESP: RenderType = RenderType.create(
        "lines-translucent-esp",
        //? if 26.3 {
        RenderSetup.builder(CustomRenderPipelines.LINES_TRANSLUCENT_ESP)
        //? } else {
        //RenderSetup.nonOitBuilder(CustomRenderPipelines.LINES_TRANSLUCENT_ESP)
        //? }
            .createRenderSetup()
    )

    val QUADS_ESP: RenderType = RenderType.create(
        "quads-esp",
        //? if 26.3 {
        RenderSetup.builder(CustomRenderPipelines.QUADS_ESP)
        //? } else {
        //RenderSetup.nonOitBuilder(CustomRenderPipelines.QUADS_ESP)
        //? }
            .sortOnUpload()
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup()
    )
}