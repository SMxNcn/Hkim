package cn.hkim.addon.utils.render.pip

//? if 26.3 {
import net.minecraft.client.renderer.RenderPipelines
//? } else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines
import com.mojang.blaze3d.pipeline.RenderPipeline
*///? }
import net.minecraft.resources.Identifier
import com.mojang.renderpearl.api.pipeline.*

object BlurPipelines {
    private val BIND_GROUP_LAYOUT: BindGroupLayout = createBindGroupLayout()

    // 26.4 renamed the fullscreen vertex shader from screenquad to screentriangle.
    private val SCREEN_VERTEX_SHADER: Identifier =
        //? if 26.3 {
        Identifier.fromNamespaceAndPath("minecraft", "core/screenquad")
        //? } else {
        //Identifier.fromNamespaceAndPath("minecraft", "core/screentriangle")
        //? }

    val DOWNSAMPLE: RenderPipeline = create("backdrop_downsample")
    val BLUR: RenderPipeline = create("backdrop_blur")
    val COMPOSITE: RenderPipeline = create("backdrop_composite")

    @JvmStatic
    fun ensureInitialized() = Unit

    private fun createBindGroupLayout(): BindGroupLayout {
        return BindGroupLayout.builder()
            .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("BlurConfig", UniformType.UNIFORM_BUFFER)
            .build()
    }

    private fun registered(pipeline: RenderPipeline): RenderPipeline {
        //? if 26.3 {
        return RenderPipelines.register(pipeline)
        //? } else {
        //return pipeline
        //? }
    }

    private fun create(name: String): RenderPipeline {
        val location = Identifier.fromNamespaceAndPath("hkim", "pipeline/$name")
        return registered(
            RenderPipeline.builder()
                .withLocation(location)
                .withVertexShader(SCREEN_VERTEX_SHADER)
                .withFragmentShader(Identifier.fromNamespaceAndPath("hkim", "core/$name"))
                .withBindGroupLayout(BIND_GROUP_LAYOUT)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withCull(false)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .build()
        )
    }
}
