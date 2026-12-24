package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoDiagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator", remap = false)
public abstract class NoiseBasedChunkGeneratorMixin {
    @Inject(method = "doFill", at = @At("HEAD"), remap = false)
    private void tfo$beginTerrainFill(CallbackInfo ci) {
        TfoDiagnostics.beginWorldgenTerrainFill();
    }

    @Inject(method = "doFill", at = @At("RETURN"), remap = false)
    private void tfo$endTerrainFill(CallbackInfo ci) {
        TfoDiagnostics.endWorldgenTerrainFill();
    }
}
