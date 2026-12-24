package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoDiagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class LevelSliceMixin {
    @Inject(method = "prepare", at = @At("HEAD"), remap = false)
    private static void tfo$beginPrepare(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.beginSodiumPrepare();
    }

    @Inject(method = "prepare", at = @At("RETURN"), remap = false)
    private static void tfo$endPrepare(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.endSodiumPrepare();
    }

    @Inject(method = "copyData", at = @At("HEAD"), remap = false)
    private void tfo$beginSliceCopy(CallbackInfo ci) {
        TfoDiagnostics.beginSodiumSliceCopy();
    }

    @Inject(method = "copyData", at = @At("RETURN"), remap = false)
    private void tfo$endSliceCopy(CallbackInfo ci) {
        TfoDiagnostics.endSodiumSliceCopy();
    }
}
