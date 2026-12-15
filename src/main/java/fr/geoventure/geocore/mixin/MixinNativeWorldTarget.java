package fr.geoventure.geocore.mixin;

//? if >=1.21.11 && <26.3 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.opengl.GlRenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import fr.geoventure.geocore.client.ShaderPacks;
import fr.geoventure.geocore.render.WorldEffects;
import fr.geoventure.geocore.render.WorldPipelines;

import java.util.Collection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Vanilla and loader world-render events precede the encoder's target binding.
// Widening cannot insert a callback after pipeline setup for the native draw.
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinNativeWorldTarget {
    @Inject(method = "trySetup", at = @At(value = "INVOKE", target =
            "Lcom/mojang/renderpearl/backend/opengl/GlCommandEncoder;applyPipelineState(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)V",
            shift = At.Shift.AFTER))
    private void geocore$nativeWorldTarget(GlRenderPass pass, Collection<String> uniforms,
                                         CallbackInfoReturnable<Boolean> callback, @Local RenderPipeline pipeline) {
        // Only Core's world pipelines inside the level pass. GUI, private-target and shadow draws keep their targets.
        if (WorldPipelines.contains(pipeline) && WorldEffects.isCollecting()
                && RenderSystem.outputColorTextureOverride == null && RenderSystem.outputDepthTextureOverride == null
                && ShaderPacks.inUse()) {
            ShaderPacks.bindWorldTarget();
        }
    }
}
*///?}
