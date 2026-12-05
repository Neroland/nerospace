package za.co.neroland.nerospace.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.map.MapBounds;

/** 2.12.0: the terraform stage per chunk. */
class TerraformStageFieldTest {

    @Test
    void highestStageReachingTheChunkCentreWins() {
        List<TerraformStageField.Reach> reaches = List.of(new TerraformStageField.Reach(8, 8, 64, 32, 12));
        assertEquals(3, TerraformStageField.stageOf(reaches, 0, 0), "the centre chunk is Living");
        assertEquals(2, TerraformStageField.stageOf(reaches, 1, 0), "16 blocks out: Hydrated");
        assertEquals(1, TerraformStageField.stageOf(reaches, 3, 0), "48 blocks out: Rooted");
        assertEquals(0, TerraformStageField.stageOf(reaches, 5, 0), "80 blocks out: untouched");
        assertEquals(0, TerraformStageField.stageOf(List.of(), 0, 0));
    }

    @Test
    void overlayRegionsCountAtTheirStage() {
        TerraformStageField.Reach region = TerraformStageField.Reach.region(8, 8, 20, 2);
        assertEquals(new TerraformStageField.Reach(8, 8, 20, 20, 0), region);
        assertEquals(2, TerraformStageField.stageOf(List.of(region), 0, 0));
        assertEquals(new TerraformStageField.Reach(0, 0, 0, 0, 0), TerraformStageField.Reach.region(0, 0, 20, 0));
    }

    @Test
    void chunksStayInBoundsAreNearestTheCentreFirstAndCapped() {
        List<TerraformStageField.Reach> reaches = List.of(new TerraformStageField.Reach(8, 8, 64, 0, 0),
                new TerraformStageField.Reach(1_000, 1_000, 32, 0, 0));
        List<TerraformStageField.ChunkStage> all = TerraformStageField.chunks(reaches, MapBounds.around(0, 0, 256),
                10_000);
        assertTrue(all.stream().allMatch(c -> c.stage() == 1));
        assertTrue(all.stream().noneMatch(c -> c.chunkX() > 20), "the far terraformer is outside the bounds");
        assertEquals(new TerraformStageField.ChunkStage(0, 0, 1), all.get(0));
        assertEquals(3, TerraformStageField.chunks(reaches, MapBounds.around(0, 0, 256), 3).size());
        assertEquals(all, TerraformStageField.chunks(reaches, MapBounds.around(0, 0, 256), 10_000),
                "the same answer every time");
    }
}
