package fr.geoventure.geocore.mixin;

//? if >=1.21.11 {
import fr.geoventure.geocore.render.WorldEffects;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla exposes no post-composition callback. Fabric END_MAIN and NeoForge's last render stage
// are before Fabulous composition; FrameGraphSetupEvent is before passes are added. Access widening
// cannot add that timing point. Older versions use loader events instead of this mixin.
@Mixin(LevelRenderer.class)
public class MixinWorldEffects {
    //? if >=26.2 {
    private static final String RENDER_LEVEL = "render";
    //?} else {
    /*private static final String RENDER_LEVEL = "renderLevel";
    *///?}

    @Inject(method = RENDER_LEVEL, at = @At("HEAD"))
    private void geocore$beginWorldEffects(CallbackInfo ci) {
        WorldEffects.begin();
    }

    //? if >=26.3 {
    // The stage events around translucent terrain fire inside the open world pass, where no texture can be copied and
    // the pass cannot be replaced. Taken before the arguments of the next draw are loaded, so it gets the new pass.
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "executeClassicTransparency", argsOnly = true,
            at = @At(value = "CONSTANT", args = "stringValue=translucentTerrain"))
    private com.mojang.renderpearl.api.commands.RenderPass geocore$beforeTranslucentTerrain(
            com.mojang.renderpearl.api.commands.RenderPass pass) {
        return WorldEffects.beforeTranslucentTerrain(pass);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "executeClassicTransparency", argsOnly = true,
            at = @At(value = "CONSTANT", args = "stringValue=neoforge_render_after_translucent_blocks"))
    private com.mojang.renderpearl.api.commands.RenderPass geocore$afterTranslucentTerrain(
            com.mojang.renderpearl.api.commands.RenderPass pass) {
        return WorldEffects.afterTranslucentTerrain(pass);
    }

    @Inject(method = "executeClassicTransparency", at = @At("RETURN"))
    private void geocore$closeWorldPass(net.minecraft.client.renderer.chunk.ChunkSectionsToRender chunks,
            net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame features,
            com.mojang.renderpearl.api.commands.RenderPass pass, CallbackInfo ci) {
        pass.close();
    }
    //?}

    //? if <26.1 {
    /*// 1.21.11 keeps the culling frustum in a renderLevel local; 26.1's camera holds it.
    @Inject(method = "prepareCullFrustum", at = @At("RETURN"))
    private void geocore$cullFrustum(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<
            net.minecraft.client.renderer.culling.Frustum> cir) {
        fr.geoventure.geocore.render.Frustums.capture(cir.getReturnValue());
    }
    *///?}

    @Inject(method = RENDER_LEVEL, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelTargetBundle;clear()V"))
    private void geocore$finishWorldEffects(CallbackInfo ci) {
        if (!fr.geoventure.geocore.client.ShaderPacks.inUse()) WorldEffects.end();
    }

    // Under a shader pack, Iris runs its composite and final passes at this method's popMatrix (its own inject
    // there), writing the shaded frame into the main target and painting over anything drawn before. So world
    // effects end just after that call: over the finished image, with the world's depth still in the main depth
    // texture (Iris renders into it as depthtex0, without reverse-Z). The same point needs no other mixin: it is
    // the existing post-composition hook, moved later only while a pack is active. No-op once ended.
    @Inject(method = RENDER_LEVEL, at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix4fStack;popMatrix()Lorg/joml/Matrix4fStack;", shift = At.Shift.AFTER))
    private void geocore$finishWorldEffectsAfterShaderPack(CallbackInfo ci) {
        WorldEffects.end();
    }
}
//?}
