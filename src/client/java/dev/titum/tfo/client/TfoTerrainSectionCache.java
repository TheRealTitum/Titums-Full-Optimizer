package dev.titum.tfo.client;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Reuses the stable section-array reference during one vanilla terrain-fill pass.
 * The array is owned by the chunk and is not replaced while doFill runs.
 */
public final class TfoTerrainSectionCache {
    private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(Cache::new);

    private TfoTerrainSectionCache() {}

    public static void begin() {
        Cache cache = CACHE.get();
        cache.chunk = null;
        cache.sections = null;
    }

    public static LevelChunkSection getSection(ChunkAccess chunk, int sectionIndex) {
        if (!TfoConfig.terrainSectionCacheEnabled()) {
            return chunk.getSection(sectionIndex);
        }

        Cache cache = CACHE.get();
        if (cache.chunk != chunk || cache.sections == null) {
            cache.chunk = chunk;
            cache.sections = chunk.getSections();
        }
        return cache.sections[sectionIndex];
    }

    public static void end() {
        CACHE.remove();
    }

    private static final class Cache {
        private ChunkAccess chunk;
        private LevelChunkSection[] sections;
    }
}
