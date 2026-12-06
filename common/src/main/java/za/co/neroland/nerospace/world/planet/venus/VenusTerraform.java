package za.co.neroland.nerospace.world.planet.venus;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** Venus terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class VenusTerraform {

    public static final TerraformTable TABLE = new TerraformTable("venus",
            biome("terraformed_venus_rooted"), biome("terraformed_venus_hydrated"),
            biome("terraformed_venus_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("venus_basalt"), ns("acid_crust"), ns("pyrite_sand")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("ember_strutter")),
            List.of(core("tesserite_ore")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            List.of(Rule.NO_ATMOSPHERE));

    private VenusTerraform() {
    }
}
