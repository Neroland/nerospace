package za.co.neroland.nerospace.world.planet.mercury;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** Mercury terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class MercuryTerraform {

    public static final TerraformTable TABLE = new TerraformTable("mercury",
            biome("terraformed_mercury_rooted"), biome("terraformed_mercury_hydrated"),
            biome("terraformed_mercury_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("scorched_basalt"), ns("sunbaked_regolith"), ns("caloris_glass")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("ember_strutter")),
            List.of(core("cinnabar_ore")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            List.of());

    private MercuryTerraform() {
    }
}
