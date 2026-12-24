package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoDiagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.minecraft.world.level.levelgen.densityfunction.DensitySampler$Bound", remap = false)
public abstract class DensitySamplerBoundMixin {
    @Inject(
            method = "sampleVolume(Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;)Lnet/minecraft/world/level/levelgen/densityfunction/ScopedDensityBuffer;",
            at = @At("HEAD"),
            remap = false
    )
    private void tfo$beginDensitySample(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.beginWorldgenDensitySample();
    }

    @Inject(
            method = "sampleVolume(Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;)Lnet/minecraft/world/level/levelgen/densityfunction/ScopedDensityBuffer;",
            at = @At("RETURN"),
            remap = false
    )
    private void tfo$endDensitySample(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.endWorldgenDensitySample();
    }
}
