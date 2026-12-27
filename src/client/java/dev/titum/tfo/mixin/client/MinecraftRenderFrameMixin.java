package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoRuntimeDiagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.minecraft.client.Minecraft", remap = false)
public abstract class MinecraftRenderFrameMixin {
    @Inject(method = "renderFrame", at = @At("HEAD"), remap = false)
    private void tfo$beginFrame(CallbackInfo ci) {
        TfoRuntimeDiagnostics.beginFrame();
    }

    @Inject(method = "renderFrame", at = @At("RETURN"), remap = false)
    private void tfo$endFrame(CallbackInfo ci) {
        TfoRuntimeDiagnostics.endFrame();
    }
}
