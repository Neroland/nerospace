package za.co.neroland.nerospace.world.planet.pluto;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** Pluto terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class PlutoTerraform {

    public static final TerraformTable TABLE = new TerraformTable("pluto",
            biome("terraformed_pluto_rooted"), biome("terraformed_pluto_hydrated"),
            biome("terraformed_pluto_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("nitrogen_ice"), ns("tholin_frost"), ns("pluto_rock")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("woolly_drift")),
            List.of(core("charonite_ore")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            List.of());

    private PlutoTerraform() {
    }
}
