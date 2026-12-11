package com.ceurealista.sunglow.mixin;

import com.ceurealista.sunglow.SunGlowRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Apenas acrescenta uma chamada DEPOIS de renderSky. Nao cancela, nao redireciona
 * e nao altera nada do ceu original (nem do FabricSkyBoxes).
 */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/WorldRenderer;renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void sunglow$afterSky(MatrixStack matrices, float tickDelta, long limitTime, boolean renderBlockOutline,
                                  Camera camera, GameRenderer gameRenderer, LightmapTextureManager lightmapTextureManager,
                                  Matrix4f projectionMatrix, CallbackInfo ci) {
        SunGlowRenderer.render(matrices, tickDelta, camera);
    }
}
