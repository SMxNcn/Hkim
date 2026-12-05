package cn.hkim.addon.compat

//? if 26.3 {
import net.minecraft.client.renderer.RenderPipelines
//? } else {
/*import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.pipeline.variant.TextRenderPipelineVariant
*///? }

object RenderCompat {
    @JvmField
    val GUI_TEXTURED =
        //? if 26.3 {
        RenderPipelines.GUI_TEXTURED
        //? } else {
        //GuiPipeline.TEXTURED
        //? }

    @JvmField
    val GUI_TEXTURED_PREMULTIPLIED_ALPHA =
        //? if 26.3 {
        RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA
        //? } else {
        //GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA
        //? }

    @JvmField
    val TEXT_POLYGON_OFFSET =
        //? if 26.3 {
        RenderPipelines.TEXT_POLYGON_OFFSET
        //? } else {
        /*RenderPipelines.text(
            RenderPipelines.TextParameters(
                TextRenderPipelineVariant.WORLD_POLYGON_OFFSET,
                null
            )
        )
        *///? }

    @JvmField
    val TEXT_SEE_THROUGH =
        //? if 26.3 {
        RenderPipelines.TEXT_SEE_THROUGH
        //? } else {
        /*RenderPipelines.text(
            RenderPipelines.TextParameters(
                TextRenderPipelineVariant.WORLD_SEE_THROUGH,
                null
            )
        )
        *///? }
}
