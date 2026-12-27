package dev.titum.tfo.mixin.client;

import dev.titum.tfo.client.TfoTerrainSectionCache;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator", remap = false)
public abstract class TerrainSectionCacheMixin {
    @Inject(method = "doFill", at = @At("HEAD"), remap = false)
    private void tfo$beginSectionCache(CallbackInfo ci) {
        TfoTerrainSectionCache.begin();
    }

    @Redirect(
            method = "doFill",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getSection(I)Lnet/minecraft/world/level/chunk/LevelChunkSection;"
            ),
            remap = false
    )
    private LevelChunkSection tfo$getCachedSection(ChunkAccess chunk, int sectionIndex) {
        return TfoTerrainSectionCache.getSection(chunk, sectionIndex);
    }

    @Inject(method = "doFill", at = @At("RETURN"), remap = false)
    private void tfo$endSectionCache(CallbackInfo ci) {
        TfoTerrainSectionCache.end();
    }
}
