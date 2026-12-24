package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoDiagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class RenderSectionManagerMixin {
    @Inject(method = "processChunkBuildResults", at = @At("HEAD"), remap = false)
    private void tfo$beginResultProcessing(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.beginSodiumResultProcessing();
    }

    @Inject(method = "processChunkBuildResults", at = @At("RETURN"), remap = false)
    private void tfo$endResultProcessing(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.endSodiumResultProcessing();
    }
}
