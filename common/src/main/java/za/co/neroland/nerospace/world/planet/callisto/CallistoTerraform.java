package za.co.neroland.nerospace.world.planet.callisto;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** Callisto terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class CallistoTerraform {

    public static final TerraformTable TABLE = new TerraformTable("callisto",
            biome("terraformed_callisto_rooted"), biome("terraformed_callisto_hydrated"),
            biome("terraformed_callisto_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("callisto_ice"), ns("crater_regolith"), ns("callisto_rock")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("moon_hopper")),
            List.of(core("callistite_ore")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            List.of());

    private CallistoTerraform() {
    }
}
