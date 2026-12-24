package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoDiagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class ChunkBuilderMeshingTaskMixin {
    @Inject(method = "execute", at = @At("HEAD"), remap = false)
    private void tfo$beginMesh(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.beginSodiumMesh();
    }

    @Inject(method = "execute", at = @At("RETURN"), remap = false)
    private void tfo$endMesh(CallbackInfoReturnable<?> cir) {
        TfoDiagnostics.endSodiumMesh();
    }
}
