package za.co.neroland.nerospace.world.planet.uranus;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** Uranus terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class UranusTerraform {

    public static final TerraformTable TABLE = new TerraformTable("uranus",
            biome("terraformed_uranus_rooted"), biome("terraformed_uranus_hydrated"),
            biome("terraformed_uranus_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("uranus_ice"), ns("methane_slate"), ns("cyan_cloudstone")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("woolly_drift")),
            List.of(core("caelite_ore")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            List.of(Rule.NO_ATMOSPHERE));

    private UranusTerraform() {
    }
}
