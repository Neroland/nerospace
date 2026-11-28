package za.co.neroland.nerospace.world.planet.titan;

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/**
 * Titan terraform table: the tholin dunes settle into a dark organic soil (Rooted), springs of liquid methane open, one
 * per chunk (Hydrated), and a sparse, hardy cold steppe takes hold (Living). The methane seas and lakes stay: they are
 * Titan's identity. Like Europa, the air never becomes breathable: a suit is still needed, a Cryo Weave is not.
 */
public final class TitanTerraform {

    public static final TerraformTable TABLE = new TerraformTable("titan",
            biome("terraformed_titan_rooted"), biome("terraformed_titan_hydrated"),
            biome("terraformed_titan_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("tholin_sand"), ns("tholin_sandstone"), ns("methane_frost"), ns("titan_ice"),
                    ns("cryolava_rock")),
            Optional.empty(),
            ns("liquid_methane"),
            List.of(w(mc("dead_bush"), 60), w(mc("short_dry_grass"), 40)),
            List.of(),
            List.of(ns("dune_drifter")),
            List.of(core("clathrate_ore")),
            Optional.empty(), 0.0,
            mc("white_ash"),
            List.of(Rule.OPEN_WATER_SPRING, Rule.NO_ATMOSPHERE));

    private TitanTerraform() {
    }
}
