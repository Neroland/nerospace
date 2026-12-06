package za.co.neroland.nerospace.world.planet.jupiter;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** Jupiter terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class JupiterTerraform {

    public static final TerraformTable TABLE = new TerraformTable("jupiter",
            biome("terraformed_jupiter_rooted"), biome("terraformed_jupiter_hydrated"),
            biome("terraformed_jupiter_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("metallic_hydrogen"), ns("ammonia_cloudstone"), ns("red_spot_stone")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("dune_drifter")),
            List.of(core("jovium_ore")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            List.of(Rule.NO_ATMOSPHERE));

    private JupiterTerraform() {
    }
}
