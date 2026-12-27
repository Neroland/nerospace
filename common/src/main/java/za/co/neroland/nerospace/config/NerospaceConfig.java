package za.co.neroland.nerospace.config;

import za.co.neroland.nerolandcore.config.ConfigManager;
import za.co.neroland.nerolandcore.config.ConfigSchema;
import za.co.neroland.nerolandcore.config.ConfigValue;

/**
 * Nerospace's config, now backed by Neroland Core's shared {@link ConfigManager}. Core owns the single
 * {@code config/nerospace.properties} file (defaults, range validation, in-place key migration, the
 * {@code /neroland config reload} hot-reload, and server-authoritative client sync) — Nerospace just
 * declares the schema once and reads the typed {@link ConfigValue} handles through the same static getters
 * the rest of the mod already calls, so no machine code changed.
 *
 * <p>The key names are unchanged from the previous standalone properties file, so an existing
 * {@code nerospace.properties} migrates seamlessly (Core preserves user edits, only rewriting when a key
 * is missing).</p>
 *
 * <p><b>POPIA/GDPR:</b> the gameplay-balance multipliers are <i>server-authoritative</i> (a client uses
 * the server's values when connected). {@code telemetryEnabled} is deliberately <b>not</b>
 * server-authoritative — anonymous crash reporting is a per-client opt-out that a server must never force
 * on or off. The server-sync snapshot carries only config keys/values, never player data.</p>
 */
public final class NerospaceConfig {

    /** Multiplier range (mirrors the prior config): 0.1× .. 10×. */
    private static final double MULT_MIN = 0.1D;
    private static final double MULT_MAX = 10.0D;

    private static final ConfigSchema SCHEMA = ConfigSchema.create("nerospace",
            "Nerospace config (managed by Neroland Core). All multipliers 0.1..10, default 1.");

    private static final ConfigValue<Boolean> TELEMETRY = SCHEMA.bool("telemetryEnabled", true, false,
            "send anonymous, Nerospace-only crash reports (Sentry, EU servers) - stack trace, "
            + "mod/MC/loader/OS/Java versions, your other installed mods, this mod's config, recent in-game "
            + "actions, anonymous stability/timing; no IP, username, UUID, world data or chat; file paths "
            + "scrubbed of your account name. false = opt out of all of it. See PRIVACY.md");
    private static final ConfigValue<Double> ENERGY_RATE = SCHEMA.doubleRange("energyRateMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales FE/tick of the Combustion Generator, Passive Generator, "
            + "Solar Panels and station Solar Wings, and each Solar Panel's energy buffer. "
            + "Does not scale other machine buffers or the Quarry");
    private static final ConfigValue<Double> OXYGEN_DRAIN = SCHEMA.doubleRange("oxygenDrainMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales how fast air drains off a safe zone");
    private static final ConfigValue<Double> OXYGEN_CAPACITY = SCHEMA.doubleRange("oxygenCapacityMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales player + suit air capacity");
    private static final ConfigValue<Double> FUEL_COST = SCHEMA.doubleRange("fuelCostMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales rocket launch fuel (the distance cost, never above the tank), "
            + "cargo-rocket fuel, oxygen spent per air at an airlock, and the energy used by the Grinder, "
            + "the Oxygen Generator, the Fuel Refinery and the Terraformer");
    private static final ConfigValue<Double> MACHINE_SPEED = SCHEMA.doubleRange("machineSpeedMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales machine work speed (higher = faster)");
    private static final ConfigValue<Double> GRAVITY = SCHEMA.doubleRange("gravityMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "global scale on per-dimension/per-biome gravity (higher = stronger)");
    private static final ConfigValue<Integer> QUARRY_MAX_SIDE = SCHEMA.intRange("quarryMaxSide",
            64, 4, 64, true, "max quarry landmark claim side in blocks (4..64, default 64)");
    private static final ConfigValue<Integer> QUARRY_FRAME_DECAY_TICKS = SCHEMA.intRange("quarryFrameDecayTicks",
            600, 20, 24000, true, "base delay in ticks before an orphaned quarry frame block crumbles and "
            + "drops its casing; each block waits base + rand(base*7), so the default 600 spreads the ring's "
            + "decay over ~30s..4min (20..24000)");
    private static final ConfigValue<Boolean> ALIEN_RAIDS = SCHEMA.bool("alienRaidsEnabled", true, true,
            "allow hostile mobs to raid alien villages at night (true by default; false = opt out)");
    private static final ConfigValue<Boolean> TERRAFORMER_FORCE_LOAD = SCHEMA.bool("terraformerForceLoadEnabled",
            false, true, "a running Terraformer keeps a small window of chunks loaded so it terraforms "
            + "while you are away (false by default; opt-in - costs server memory/TPS while it runs)");
    private static final ConfigValue<Boolean> LINK_MODULE = SCHEMA.bool("linkModuleEnabled", true, true,
            "expose Nerospace data to the NeroLink companion bridge (your own rockets, stations, planets, "
            + "life support and Star Guide progress - never another player's). true by default; false = the "
            + "companion app reports Nerospace as absent. Server-authoritative: the server decides");
    private static final ConfigValue<Boolean> WELCOME_MESSAGE = SCHEMA.bool("welcomeMessageEnabled",
            true, true, "show the two-line Nerospace welcome in chat when a player joins (the Star Guide "
            + "prompt plus the feedback link). true by default; false = join silently. "
            + "Server-authoritative: the server sends the message, so the server decides");

    // --- Cargo rockets (docs/CARGO-ROCKETS.md §5) — all server-authoritative -------------------
    private static final ConfigValue<Integer> CARGO_PAD_SLOTS = SCHEMA.intRange("cargoPadSlots",
            18, 1, 27, true, "usable cargo slots on a Cargo Pad = the payload a cargo rocket carries (1..27)");
    private static final ConfigValue<Integer> CARGO_FUEL_CAPACITY = SCHEMA.intRange("cargoFuelCapacity",
            16_000, 1_000, 64_000, true, "rocket fuel (mB) a Cargo Pad's pipe-fed fuel buffer holds");
    private static final ConfigValue<Double> CARGO_TRAVEL_TIME = SCHEMA.doubleRange("cargoTravelTimeMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales cargo-rocket travel time (higher = slower flights)");
    private static final ConfigValue<Integer> CARGO_HOLD_RETRY_SECONDS = SCHEMA.intRange("cargoHoldRetrySeconds",
            30, 5, 600, true, "how often a holding cargo flight retries its landing (seconds)");
    private static final ConfigValue<Integer> CARGO_HOLD_TIMEOUT_MINUTES = SCHEMA.intRange("cargoHoldTimeoutMinutes",
            30, 1, 1440, true, "how long a cargo flight holds before its cargo is dropped as a crate at the "
            + "destination (minutes; cargo is never deleted)");
    private static final ConfigValue<Integer> CARGO_FLIGHT_RETENTION_DAYS = SCHEMA.intRange("cargoFlightRetentionDays",
            7, 1, 90, true, "in-game days a completed cargo flight record is kept before it is pruned");
    private static final ConfigValue<Integer> CARGO_MAX_FLIGHTS_PER_OWNER = SCHEMA.intRange("cargoMaxFlightsPerOwner",
            16, 1, 128, true, "concurrent live cargo flights one player may have");
    private static final ConfigValue<Integer> CARGO_MAX_PADS = SCHEMA.intRange("cargoMaxPads",
            256, 8, 4096, true, "hard cap on registered Cargo Pads (keeps a grief-spammed registry small)");

    // --- Economy (only used when the optional NeroEconomy mod is installed) ----------------------
    // Every amount defaults to 0 = off, so a server that does not opt in plays exactly as before.
    private static final ConfigValue<Integer> ECONOMY_FIRST_VISIT_REWARD = SCHEMA.intRange("economyFirstVisitReward",
            0, 0, 1_000_000, true, "credits paid once when a player first reaches each planet (0 = off; needs "
            + "NeroEconomy, paid from its Reserve and subject to its sibling budgets)");
    private static final ConfigValue<Integer> ECONOMY_LAUNCH_FEE = SCHEMA.intRange("economyLaunchFee",
            0, 0, 1_000_000, true, "credits charged per crewed or cargo rocket launch (0 = off; needs NeroEconomy; "
            + "a player who cannot pay is refused the launch)");
    private static final ConfigValue<Integer> ECONOMY_DOCKING_FEE = SCHEMA.intRange("economyDockingFee",
            0, 0, 1_000_000, true, "credits charged per flight bound for an orbital station, on top of the launch "
            + "fee (0 = off; needs NeroEconomy)");

    // --- 2.0 planets: clock, weather, solar and later-stage keys (all server-authoritative) --------------
    // Every 1.x key above keeps its name, type and default. These are appended; a 1.x file loads unchanged and
    // gains them on the next write.
    private static final ConfigValue<Boolean> BLOCKS_NYX_STONE_LIGHT_ABSORB = SCHEMA.bool("blocks.nyxStoneLightAbsorb",
            true, true, "Nyx Stone dims light around it (false = it only blocks light)");
    private static final ConfigValue<Boolean> BLOCKS_METHANE_ICE_BREAKS_BLOCKS = SCHEMA.bool("blocks.methaneIceBreaksBlocks",
            false, true, "Methane Ice explosions break blocks (false by default: they hurt entities only, no craters)");
    // Per-chunk caps ("config may lower, never raise"): default = max = the locked number.
    private static final ConfigValue<Integer> CAP_SPORE_MOSS = SCHEMA.intRange("blocks.sporeMossCap",
            48, 0, 48, true, "max Spore Moss per chunk (0..48)");
    private static final ConfigValue<Integer> CAP_SHADOW_LICHEN = SCHEMA.intRange("blocks.shadowLichenCap",
            32, 0, 32, true, "max Shadow Lichen faces per chunk (0..32)");
    private static final ConfigValue<Integer> CAP_REGOLITH_DRIFT = SCHEMA.intRange("blocks.regolithDriftCap",
            16, 0, 16, true, "max Red Regolith dune-drift moves per chunk per dust storm (0..16)");
    private static final ConfigValue<Integer> CAP_ASH_LAYER = SCHEMA.intRange("blocks.ashLayerCap",
            4, 0, 4, true, "max Ash Layer height ash fall builds up (0..4; players can still stack to 8)");
    private static final ConfigValue<Integer> CAP_FROST_CRYSTAL = SCHEMA.intRange("blocks.frostCrystalCap",
            64, 0, 64, true, "max Frost Crystal Clusters that grow per chunk when diamond dust ends (0..64)");
    private static final ConfigValue<Integer> CAP_DAWNBAND = SCHEMA.intRange("blocks.dawnbandCap",
            256, 0, 256, true, "max Dawnband Stone per chunk that light up per flare (0..256)");
    private static final ConfigValue<Integer> CAP_GRAVITY_OVERRIDE = SCHEMA.intRange("blocks.gravityOverrideCap",
            64, 0, 64, true, "max Gravity Shard Blocks + Gravity Plates per chunk (0..64)");
    private static final ConfigValue<Integer> CAP_METHANE_CHAIN = SCHEMA.intRange("blocks.methaneChainCap",
            4, 0, 4, true, "max Methane Ice explosions per chunk per 5 seconds (0..4)");
    // --- Oxygen suit (server-authoritative) ----------------------------------------------------------
    private static final ConfigValue<Boolean> SUIT_UNDERWATER_REBREATHER = SCHEMA.bool("suit.underwaterRebreather",
            true, true, "a full Oxygen Suit breathes from its tank under water in any dimension (the vanilla bubbles "
            + "show the tank; drowning resumes once it is empty). false = vanilla drowning off Nerospace worlds");
    private static final ConfigValue<Boolean> SUIT_STATUS_MESSAGES = SCHEMA.bool("suit.statusMessages", true, true,
            "show a one-line action-bar cue when your breathing changes (breathable air, on the suit tank, holding "
            + "your breath, incomplete suit, low or empty tank). false = no cues");
    private static final ConfigValue<Boolean> SUIT_LEGACY_CONVERSION = SCHEMA.bool("suit.legacyConversion", true, true,
            "convert an old oxygen suit into the Pathfinder Suit the first time a player holds or wears it");
    private static final ConfigValue<Double> SUIT_ENERGY_CAPACITY = SCHEMA.doubleRange("suit.energyCapacityMultiplier",
            1.0D, 0.1D, 10.0D, true, "scales Pathfinder Suit battery sizes");
    private static final ConfigValue<Double> SUIT_ENERGY_USE = SCHEMA.doubleRange("suit.energyUseMultiplier",
            1.0D, 0.0D, 10.0D, true, "scales Pathfinder Suit module energy costs (0 = free)");
    private static final ConfigValue<Boolean> SUIT_FLIGHT_ENABLED = SCHEMA.bool("suit.flight.enabled", true, true,
            "master switch for the Jump-Jet and the Flight Harness");
    private static final ConfigValue<String> SUIT_FLIGHT_DIMENSIONS = SCHEMA.string("suit.flight.dimensionMode",
            "all", true, "where suit flight works: all, nerospace_only, or none");
    private static final ConfigValue<String> SUIT_FLIGHT_DENYLIST = SCHEMA.string("suit.flight.dimensionDenylist",
            "", true, "extra dimension ids where suit flight is refused, separated by commas");
    private static final ConfigValue<Double> SUIT_FLIGHT_MAX_SPEED = SCHEMA.doubleRange("suit.flight.maxSpeed",
            0.6D, 0.1D, 2.0D, true, "suit flight cruise speed in blocks per tick (boost is 1.6 times this)");
    private static final ConfigValue<Integer> SUIT_FLIGHT_COMBAT_LOCK = SCHEMA.intRange("suit.flight.combatLockTicks",
            60, 0, 1200, true, "ticks suit flight stays off after another player hurts you");
    private static final ConfigValue<Integer> SUIT_FLIGHT_RESERVE = SCHEMA.intRange("suit.flight.failsafeReservePercent",
            3, 0, 20, true, "percent of the battery kept for a controlled descent");
    private static final ConfigValue<Integer> SUIT_HOVER_BURST = SCHEMA.intRange("suit.hover.maxBurstTicks",
            60, 10, 400, true, "how long a Jump-Jet burst can climb");
    private static final ConfigValue<Double> SUIT_SHIELD_CAP = SCHEMA.doubleRange("suit.kineticShield.maxAbsorbPerHit",
            4.0D, 0.0D, 20.0D, true, "damage the Kinetic Shield can absorb from one hit");
    private static final ConfigValue<Integer> SUIT_SCANNER_RADIUS = SCHEMA.intRange("suit.scanner.radius",
            32, 8, 64, true, "Ore Scanner radius in blocks");
    private static final ConfigValue<Integer> SUIT_SCANNER_COOLDOWN = SCHEMA.intRange("suit.scanner.cooldownTicks",
            100, 20, 1200, true, "ticks between Ore Scanner pulses");
    private static final ConfigValue<Integer> SUIT_SOLAR_RATE = SCHEMA.intRange("suit.solarSkinRate",
            2, 0, 100, true, "FE per tick the Solar Skin adds at solar factor 1");
    private static final ConfigValue<Integer> SUIT_FABRICATOR_RATE = SCHEMA.intRange("suit.fabricatorChargeRate",
            2000, 0, 100000, true, "FE per tick the Suit Fabricator feeds into a worn suit");
    private static final ConfigValue<Integer> SUIT_DOCK_RATE = SCHEMA.intRange("suit.dockChargeRate",
            500, 0, 100000, true, "FE per tick the Suit Dock feeds into a worn or docked suit");
    private static final ConfigValue<Boolean> SUIT_ENCHANTING = SCHEMA.bool("suit.allowEnchanting", true, true,
            "Pathfinder Suit pieces can be enchanted");
    private static final ConfigValue<Double> PARTICLES_JET = SCHEMA.doubleRange("particles.jet.perPlayerPerTick",
            0.6D, 0.0D, 8.0D, false, "jet plume particles per player per tick");
    private static final ConfigValue<Boolean> HUD_SUIT_ENERGY = SCHEMA.bool("hud.suitEnergyBar", true, false,
            "draw the suit energy bar");
    private static final ConfigValue<Boolean> HUD_SUIT_MODULES = SCHEMA.bool("hud.suitModuleIcons", true, false,
            "draw the active suit module names");
    private static final ConfigValue<Double> HUD_SUIT_SCALE = SCHEMA.doubleRange("hud.suitScale",
            1.0D, 0.5D, 2.0D, false, "scale of the suit HUD block");
    private static final ConfigValue<Boolean> SUIT_SCANNER_OUTLINE = SCHEMA.bool("suit.scanner.outline", true, false,
            "outline the ores an Ore Scanner pulse marks, visible through terrain. false = glowing sparks "
            + "instead. Client-side only");
    private static final ConfigValue<Boolean> WEATHER_ENABLED = SCHEMA.bool("weather.enabled", true, true,
            "planet weather (dust storms, ash fall, diamond dust, spore blooms, flares). false = clear skies everywhere");
    private static final ConfigValue<Double> WEATHER_FREQUENCY = SCHEMA.doubleRange("weather.frequencyMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales how often planet weather starts (higher = more often)");
    private static final ConfigValue<Double> WEATHER_DURATION = SCHEMA.doubleRange("weather.durationMultiplier",
            1.0D, MULT_MIN, MULT_MAX, true, "scales how long planet weather lasts");
    private static final ConfigValue<Integer> WEATHER_PARTICLE_BUDGET = SCHEMA.intRange("weather.particleBudget",
            1000, 0, 4000, true, "weather particles a client may spawn per second (0..4000)");
    private static final ConfigValue<Integer> WEATHER_EMBER_STRIKE_INTERVAL = SCHEMA.intRange(
            "weather.emberStrikeIntervalTicks", 100, 40, 12000, true,
            "ticks between Cindara ember strikes near each player during strong ash fall (40..12000)");
    // Per-planet weather switches, read by key through planetWeatherEnabled (each planet definition names its
    // key, weather.<planet>.enabled). Declared here, in this order, so they appear in the file.
    static {
        SCHEMA.bool("weather.greenxertz.enabled", true, true, "spore blooms on Greenxertz");
        SCHEMA.bool("weather.mars.enabled", true, true, "dust storms on Mars");
        SCHEMA.bool("weather.cindara.enabled", true, true, "ash fall on Cindara");
        SCHEMA.bool("weather.glacira.enabled", true, true, "diamond dust on Glacira");
        SCHEMA.bool("weather.nyxara.enabled", true, true, "flares on Nyxara");
        SCHEMA.bool("weather.europa.enabled", true, true, "plume fall and radiation storms on Europa");
        SCHEMA.bool("weather.titan.enabled", true, true, "methane rain on Titan");
        SCHEMA.bool("weather.mercury.enabled", true, true, "solar scorch on Mercury");
        SCHEMA.bool("weather.venus.enabled", true, true, "acid rain on Venus");
        SCHEMA.bool("weather.jupiter.enabled", true, true, "band storms on Jupiter");
        SCHEMA.bool("weather.saturn.enabled", true, true, "ring snow on Saturn");
        SCHEMA.bool("weather.uranus.enabled", true, true, "ice squalls on Uranus");
        SCHEMA.bool("weather.neptune.enabled", true, true, "dark storms on Neptune");
        SCHEMA.bool("weather.pluto.enabled", true, true, "nitrogen snow on Pluto");
        SCHEMA.bool("weather.ganymede.enabled", true, true, "radiation-belt weather on Ganymede");
        SCHEMA.bool("weather.callisto.enabled", true, true, "crater dust on Callisto");
        SCHEMA.bool("weather.asteroid_belt.enabled", true, true, "solar storms and debris streams in the Asteroid Belt");
    }
    private static final ConfigValue<Boolean> CLOCK_ENABLED = SCHEMA.bool("clock.enabled", true, true,
            "planet day/night clocks. false = every planet clock holds at noon (Greenxertz keeps its real day)");
    private static final ConfigValue<Boolean> SOLAR_CLOCK_DRIVEN = SCHEMA.bool("solar.clockDriven", true, true,
            "solar panels on planets follow the planet's day and weather (averaging at least the old output). "
            + "false = the 1.x flat double rate on every Nerospace world");
    private static final ConfigValue<Integer> LANDING_POD_SEARCH_RADIUS = SCHEMA.intRange("landing.podSearchRadius",
            24, 6, 24, true, "how far (blocks) an arriving rocket searches for a safe Landing Pod site (6..24)");
    private static final ConfigValue<Integer> STATIONS_MAX_MEMBERS = SCHEMA.intRange("stations.maxMembers",
            16, 0, 16, true, "members a station owner may add (0..16)");
    private static final ConfigValue<Integer> STATIONS_MAX_MODULES = SCHEMA.intRange("stations.maxModules",
            10, 0, 10, true, "modules a station may have (0..10)");
    private static final ConfigValue<Integer> STATIONS_MIN_SPACING = SCHEMA.intRange("stations.minSpacing",
            512, 128, 4096, true, "least distance (blocks, on each axis) between a station placed with a charter in "
            + "the station dimension and every other station centre or the origin platform (128..4096)");
    private static final ConfigValue<Integer> STATIONS_MAX_RADIUS = SCHEMA.intRange("stations.maxRadius",
            30000, 1024, 1000000, true, "how far from 0,0 (blocks, on each axis) a station may be placed with a "
            + "charter in the station dimension (1024..1000000)");
    private static final ConfigValue<Integer> STATIONS_FREE_DOCK_RADIUS = SCHEMA.intRange("stations.freeDockRadius",
            2048, 0, 8192, true, "how close (blocks) a hand-placed Docking Ring outside every station claim must be to "
            + "where a rocket last stood in the station dimension (or to the origin before its first station flight) "
            + "to appear in its dock list as a free dock; 0 turns free docks off (0..8192)");
    private static final ConfigValue<Integer> ROCKETS_MAX_CREW = SCHEMA.intRange("rockets.maxCrew",
            4, 1, 4, true, "players a crewed rocket seats: the first aboard is the pilot, the rest are crew (1..4; "
            + "cargo rockets stay uncrewed)");
    private static final ConfigValue<Integer> ROCKETS_ASCENT_HEIGHT = SCHEMA.intRange("rockets.ascentHeight",
            96, 24, 256, true, "blocks a rocket climbs before it leaves for its destination; 24 is the climb "
            + "before 2.4.0, and low-gravity worlds add a little on top (24..256)");
    private static final ConfigValue<Integer> ROVER_CAPACITY = SCHEMA.intRange("rover.capacity",
            40000, 1000, 1000000, true, "FE a Mars rover's battery holds (1000..1000000)");
    private static final ConfigValue<Integer> ROVER_MAX_PER_PLAYER = SCHEMA.intRange("rover.maxPerPlayer",
            4, 1, 64, true, "rovers one player may have placed at once, counted over loaded rovers when "
            + "placing (1..64)");
    private static final ConfigValue<Integer> ROVER_DRAIN_PER_TICK = SCHEMA.intRange("rover.drainPerTick",
            5, 0, 1000, true, "FE a rover uses per tick while its driver holds the throttle; 0 = free "
            + "driving (0..1000)");
    private static final ConfigValue<Integer> ROVER_CHARGE_RATE = SCHEMA.intRange("rover.chargeRate",
            200, 0, 100000, true, "FE per tick a parked rover draws from Neroland energy blocks next to it; 0 = no "
            + "charging (0..100000)");
    private static final ConfigValue<Integer> NYXARA_TWILIGHT_BAND_WIDTH = SCHEMA.intRange("nyxara.twilightBandWidth",
            2048, 512, 16384, true, "full width (blocks) of Nyxara's habitable twilight band (512..16384); applies "
            + "to new worlds only - an existing world keeps the width it was created with");

    // --- Ambient planet particles (client-side, per player; never server-authoritative) ---------------------
    private static final ConfigValue<Boolean> PARTICLES_ENABLED = SCHEMA.bool("particles.enabled", true, false,
            "drifting planet particles around you (Mars dust, Cindara ash and embers, Greenxertz spores, Glacira "
            + "diamond dust, Nyxara nebula motes). Client-side only; false = none");
    private static final ConfigValue<Double> PARTICLES_DUST = particleRate("dust", 0.6D, "Mars dust");
    private static final ConfigValue<Double> PARTICLES_ASH = particleRate("ash", 0.5D, "Cindara ash");
    private static final ConfigValue<Double> PARTICLES_SPORE = particleRate("spore", 0.4D, "Greenxertz spores");
    private static final ConfigValue<Double> PARTICLES_DIAMOND_DUST = particleRate("diamond_dust", 0.8D,
            "Glacira diamond dust");
    private static final ConfigValue<Double> PARTICLES_EMBER = particleRate("ember", 0.2D,
            "Cindara embers near lava and magma");
    private static final ConfigValue<Double> PARTICLES_NEBULA_MOTE = particleRate("nebula_mote", 0.3D,
            "Nyxara nebula motes");

    // --- HUD (client-side, per player; never server-authoritative) ----------------------------------------
    private static final ConfigValue<Boolean> HUD_CLOCK_DIAL = SCHEMA.bool("hud.clockDial", true, false,
            "show the planet clock dial above the oxygen gauge on planets with a day cycle. Client-side only");
    private static final ConfigValue<Integer> HUD_CLOCK_DIAL_SCALE = SCHEMA.intRange("hud.clockDialScale", 1, 1, 2,
            false, "clock dial size: 1 = 16 px, 2 = 32 px. Client-side only");
    private static final ConfigValue<Boolean> HUD_WEATHER_LINE = SCHEMA.bool("hud.weatherLine", true, false,
            "show the current planet weather and its intensity above the oxygen gauge. Client-side only");

    // --- Sky (client-side, per player; never server-authoritative) ----------------------------------------
    private static final ConfigValue<Boolean> SKY_AURORA = SCHEMA.bool("sky.aurora", true, false,
            "draw aurora curtains in planet skies (Glacira, Nyxara's nightside, Mars after a dust storm, the Greenxertz "
            + "spore shimmer). Client-side only; false = none");
    private static final ConfigValue<Boolean> SKY_SHOOTING_STARS = SCHEMA.bool("sky.shootingStars", true, false,
            "draw shooting stars in planet skies. Client-side only; false = none");
    private static final ConfigValue<String> SKY_QUALITY = SCHEMA.string("sky.quality", "full", false,
            "planet sky detail: full, or lite (half the aurora layers and segments, no cloud deck, slightly smaller "
            + "stars) for low-end GPUs. Client-side only");
    private static final ConfigValue<String> SKY_BODY_STYLE = SCHEMA.string("sky.bodyStyle", "globe", false,
            "how suns, moons and planets are drawn in planet skies: globe (shaded spheres), or square (flat, "
            + "detailed squares in the vanilla style). Client-side only; applies straight away");
    private static final ConfigValue<String> SHADERS_DIMENSION_COMPAT = SCHEMA.string("shaders.dimensionCompat",
            "auto", false, "with a shader pack: auto asks the pack for its End look on every Nerospace world but Greenxertz, so "
            + "they do not get a blue sky and the pack's clouds; off leaves the pack's own choice. A pack that "
            + "supports a Nerospace world itself always wins. Client-side only");
    private static final ConfigValue<Boolean> SHADERS_DRAW_PLANET_SKY = SCHEMA.bool("shaders.drawPlanetSky",
            true, false, "with a shader pack: draw the Nerospace planets, moons and stars through the pack's sky; "
            + "false leaves the sky to the pack. Client-side only");
    // --- NeroRuins hand-off (2.15) — server-authoritative ----------------------------------------
    private static final ConfigValue<Boolean> PRECURSOR_SHARDS = SCHEMA.bool("precursorShards", true, true,
            "with NeroRuins installed, each new Ancient Ruin's loot vault also holds one Starlog Shard (a Precursor "
            + "Trail waypoint). true by default; false = Ancient Ruins keep their usual loot only. Has no effect "
            + "without NeroRuins");
    private static final ConfigValue<Integer> TUNNEL_BORE_MAX_LENGTH = SCHEMA.intRange("tunnelBoreMaxLength",
            128, 8, 128, true, "max tunnel length a Tunnel Bore digs, in blocks; each tier's own limit "
            + "(32/64/128) is clamped to this (8..128, default 128)");
    // --- Satellites (2.24) — server-authoritative -----------------------------------------------
    private static final ConfigValue<Boolean> SATELLITES_ENABLED = SCHEMA.bool("satellitesEnabled", true, true,
            "whether satellites may be launched and do their work; false pauses "
            + "the ones in orbit, and their time still runs out");
    private static final ConfigValue<Integer> SATELLITE_LIFETIME_DAYS = SCHEMA.intRange("satelliteLifetimeDays", 14, 1, 365, true,
            "how many Minecraft days one satellite works before it burns up "
            + "(1..365, default 14)");
    private static final ConfigValue<Integer> SATELLITES_PER_PLAYER = SCHEMA.intRange("satellitesPerPlayer", 4, 1, 6, true,
            "how many satellites one player may have over each world (1..6, "
            + "default 4)");
    private static final ConfigValue<Integer> SURVEY_RADIUS_CHUNKS = SCHEMA.intRange("surveyRadiusChunks", 8, 1, 16, true,
            "how far a Survey Satellite looks from its centre, in chunks (1..16, "
            + "default 8)");
    private static final ConfigValue<Integer> SURVEY_CHUNKS_PER_SECOND = SCHEMA.intRange("surveyChunksPerSecond", 4, 1, 32, true,
            "how many loaded chunks one Survey Satellite counts each second "
            + "(1..32, default 4); it never loads a chunk");
    private static final ConfigValue<Integer> RELAY_MAX_PER_TICK = SCHEMA.intRange("relayMaxPerTick", 2000, 1, 100000, true,
            "energy one Relay Satellite can send each tick over all its dishes "
            + "(1..100000, default 2000)");
    private static final ConfigValue<Integer> RELAY_BASE_LOSS_PERCENT = SCHEMA.intRange("relayBaseLossPercent", 10, 0, 75, true,
            "energy a Relay Satellite loses on every link, in percent (0..75, "
            + "default 10)");
    private static final ConfigValue<Integer> RELAY_LOSS_PER_100 = SCHEMA.intRange("relayLossPercentPer100Blocks", 5, 0, 75, true,
            "further energy lost for each 100 blocks between two dishes, in "
            + "percent (0..75, default 5); a link never loses more than 75 in all");
    private static final ConfigValue<Integer> RELAY_RANGE = SCHEMA.intRange("relayRange", 2000, 16, 100000, true,
            "how far apart two dishes may stand, in blocks (16..100000, default "
            + "2000)");
    private static final ConfigValue<Integer> WATCH_WARNING_SECONDS = SCHEMA.intRange("watchWarningSeconds", 120, 30, 600, true,
            "how many seconds before an impact a Watch Satellite warns its owner "
            + "(30..600, default 120)");
    private static final ConfigValue<Integer> SHIPYARD_DISCOUNT = SCHEMA.intRange("shipyardDiscountPercent",
            25, 0, 75, true, "how much less material a Shipyard Fabricator needs than the crafting grid, in percent, "
            + "rounded up to whole items (0..75)");
    private static final ConfigValue<Integer> FUEL_DEPOT_CAPACITY = SCHEMA.intRange("fuelDepotCapacityMb",
            64000, 1000, 256000, true, "rocket fuel one Fuel Depot Tank holds, in mB (1000..256000)");
    private static final ConfigValue<Integer> FUEL_DEPOT_REFUEL = SCHEMA.intRange("fuelDepotRefuelPerTick",
            200, 0, 10000, true, "rocket fuel a powered Fuel Depot pumps into rockets docked at its station, in mB per "
            + "tick for all of them together; 0 turns it off (0..10000)");
    private static final ConfigValue<Boolean> CARGO_PAD_FREIGHT = SCHEMA.bool("cargoPadFreight", true, true,
            "whether other mods, such as NeroColonies, may send goods by Cargo Rocket between Cargo Pads that are public "
            + "or have no owner; false returns goods still waiting, and rockets already flying finish");

    private static ConfigValue<Double> particleRate(String type, double def, String what) {
        return SCHEMA.doubleRange("particles." + type + ".perPlayerPerTick", def, 0.0D, 8.0D, false,
                what + ": particles spawned around you per tick at full weather (0..8; also capped by "
                + "weather.particleBudget per second). Client-side only");
    }

    private static volatile boolean loaded;

    private NerospaceConfig() {
    }

    public static int cargoPadSlots() {
        return CARGO_PAD_SLOTS.get();
    }

    public static int cargoFuelCapacity() {
        return CARGO_FUEL_CAPACITY.get();
    }

    public static double cargoTravelTimeMultiplier() {
        return CARGO_TRAVEL_TIME.get();
    }

    public static int cargoHoldRetryTicks() {
        return CARGO_HOLD_RETRY_SECONDS.get() * 20;
    }

    public static long cargoHoldTimeoutTicks() {
        return CARGO_HOLD_TIMEOUT_MINUTES.get() * 1_200L;
    }

    public static long cargoFlightRetentionTicks() {
        return CARGO_FLIGHT_RETENTION_DAYS.get() * 24_000L;
    }

    public static int cargoMaxFlightsPerOwner() {
        return CARGO_MAX_FLIGHTS_PER_OWNER.get();
    }

    public static boolean cargoPadFreight() {
        return CARGO_PAD_FREIGHT.get();
    }

    public static int cargoMaxPads() {
        return CARGO_MAX_PADS.get();
    }

    /** Credits for a player's first arrival at each planet; 0 = off. Used only with NeroEconomy. */
    public static int economyFirstVisitReward() {
        return ECONOMY_FIRST_VISIT_REWARD.get();
    }

    /** Credits charged per rocket launch; 0 = off. Used only with NeroEconomy. */
    public static int economyLaunchFee() {
        return ECONOMY_LAUNCH_FEE.get();
    }

    /** Credits charged per flight bound for an orbital station; 0 = off. Used only with NeroEconomy. */
    public static int economyDockingFee() {
        return ECONOMY_DOCKING_FEE.get();
    }

    public static boolean nyxStoneLightAbsorb() {
        return BLOCKS_NYX_STONE_LIGHT_ABSORB.get();
    }

    public static boolean methaneIceBreaksBlocks() {
        return BLOCKS_METHANE_ICE_BREAKS_BLOCKS.get();
    }

    public static int sporeMossCap() {
        return CAP_SPORE_MOSS.get();
    }

    public static int shadowLichenCap() {
        return CAP_SHADOW_LICHEN.get();
    }

    public static int regolithDriftCap() {
        return CAP_REGOLITH_DRIFT.get();
    }

    public static int ashLayerCap() {
        return CAP_ASH_LAYER.get();
    }

    public static int frostCrystalCap() {
        return CAP_FROST_CRYSTAL.get();
    }

    public static int dawnbandCap() {
        return CAP_DAWNBAND.get();
    }

    public static int gravityOverrideCap() {
        return CAP_GRAVITY_OVERRIDE.get();
    }

    public static int methaneChainCap() {
        return CAP_METHANE_CHAIN.get();
    }

    /** Ticks between Cindara ember-strike steps per level (default 100, min 40). */
    public static int emberStrikeIntervalTicks() {
        return WEATHER_EMBER_STRIKE_INTERVAL.get();
    }

    /** Master weather switch (default true). */
    public static boolean weatherEnabled() {
        return WEATHER_ENABLED.get();
    }

    /**
     * A per-planet weather switch read by its schema key ({@code weather.<planet>.enabled}, named by the planet
     * definition). A key missing from the schema is a wiring bug: it logs once and reads as enabled.
     */
    public static boolean planetWeatherEnabled(String key) {
        ConfigValue<?> value = SCHEMA.value(key);
        if (value != null && value.get() instanceof Boolean on) {
            return on;
        }
        if (MISSING_WEATHER_KEYS.add(key)) {
            za.co.neroland.nerospace.NerospaceCommon.LOGGER.warn("[Nerospace] no config key {}; weather stays on", key);
        }
        return true;
    }

    private static final java.util.Set<String> MISSING_WEATHER_KEYS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static double weatherFrequencyMultiplier() {
        return WEATHER_FREQUENCY.get();
    }

    public static double weatherDurationMultiplier() {
        return WEATHER_DURATION.get();
    }

    public static int weatherParticleBudget() {
        return WEATHER_PARTICLE_BUDGET.get();
    }

    /** Whether planet clocks run (default true); false pins every PlanetClock planet at noon. */
    public static boolean clockEnabled() {
        return CLOCK_ENABLED.get();
    }

    /** Whether planet solar output follows the clock (default true); false = the 1.x flat 2x. */
    public static boolean solarClockDriven() {
        return SOLAR_CLOCK_DRIVEN.get();
    }

    public static int landingPodSearchRadius() {
        return LANDING_POD_SEARCH_RADIUS.get();
    }

    public static int stationsMaxMembers() {
        return STATIONS_MAX_MEMBERS.get();
    }

    public static int stationsMinSpacing() {
        return STATIONS_MIN_SPACING.get();
    }

    public static int stationsMaxRadius() {
        return STATIONS_MAX_RADIUS.get();
    }

    public static int stationsFreeDockRadius() {
        return STATIONS_FREE_DOCK_RADIUS.get();
    }

    /** Nominal blocks a rocket climbs before the transfer ({@code rockets.ascentHeight}, 24..256). */
    public static int rocketsAscentHeight() {
        return ROCKETS_ASCENT_HEIGHT.get();
    }

    /** Seats in a crewed rocket ({@code rockets.maxCrew}, 1..4); read through {@code rocket.Crew#maxCrew}. */
    public static int rocketsMaxCrew() {
        return ROCKETS_MAX_CREW.get();
    }

    /** Mars rover battery size ({@code rover.capacity}, FE). */
    public static int roverCapacity() {
        return ROVER_CAPACITY.get();
    }

    /** Rovers one player may have placed ({@code rover.maxPerPlayer}). */
    public static int roverMaxPerPlayer() {
        return ROVER_MAX_PER_PLAYER.get();
    }

    /** FE per tick of throttle ({@code rover.drainPerTick}). */
    public static int roverDrainPerTick() {
        return ROVER_DRAIN_PER_TICK.get();
    }

    /** FE per tick a parked rover may draw ({@code rover.chargeRate}). */
    public static int roverChargeRate() {
        return ROVER_CHARGE_RATE.get();
    }

    public static int stationsMaxModules() {
        return STATIONS_MAX_MODULES.get();
    }

    public static int nyxaraTwilightBandWidth() {
        return NYXARA_TWILIGHT_BAND_WIDTH.get();
    }

    /** Client-side: whether the HUD clock dial shows. */
    public static boolean hudClockDial() {
        return HUD_CLOCK_DIAL.get();
    }

    /** Client-side: the HUD clock dial scale, 1 or 2. */
    public static int hudClockDialScale() {
        return HUD_CLOCK_DIAL_SCALE.get();
    }

    /** Whether a full Oxygen Suit works as an underwater rebreather in any dimension. */
    public static boolean suitUnderwaterRebreather() {
        return SUIT_UNDERWATER_REBREATHER.get();
    }

    /** Whether breathing-state changes show an action-bar cue. */
    public static boolean suitStatusMessages() {
        return SUIT_STATUS_MESSAGES.get();
    }

    public static boolean suitLegacyConversion() {
        return SUIT_LEGACY_CONVERSION.get();
    }

    public static double suitEnergyCapacityMultiplier() {
        return SUIT_ENERGY_CAPACITY.get();
    }

    public static double suitEnergyUseMultiplier() {
        return SUIT_ENERGY_USE.get();
    }

    public static boolean suitFlightEnabled() {
        return SUIT_FLIGHT_ENABLED.get();
    }

    public static String suitFlightDimensionMode() {
        String mode = SUIT_FLIGHT_DIMENSIONS.get();
        if ("none".equals(mode) || "nerospace_only".equals(mode) || "all".equals(mode)) {
            return mode;
        }
        return "all";
    }

    public static String suitFlightDimensionDenylist() {
        return SUIT_FLIGHT_DENYLIST.get();
    }

    public static double suitFlightMaxSpeed() {
        return SUIT_FLIGHT_MAX_SPEED.get();
    }

    public static int suitFlightCombatLockTicks() {
        return SUIT_FLIGHT_COMBAT_LOCK.get();
    }

    public static int suitFlightReservePercent() {
        return SUIT_FLIGHT_RESERVE.get();
    }

    public static int suitHoverMaxBurstTicks() {
        return SUIT_HOVER_BURST.get();
    }

    public static double suitKineticShieldCap() {
        return SUIT_SHIELD_CAP.get();
    }

    public static int suitScannerRadius() {
        return SUIT_SCANNER_RADIUS.get();
    }

    public static int suitScannerCooldownTicks() {
        return SUIT_SCANNER_COOLDOWN.get();
    }

    public static int suitSolarSkinRate() {
        return SUIT_SOLAR_RATE.get();
    }

    public static int suitFabricatorChargeRate() {
        return SUIT_FABRICATOR_RATE.get();
    }

    public static int suitDockChargeRate() {
        return SUIT_DOCK_RATE.get();
    }

    public static boolean suitAllowEnchanting() {
        return SUIT_ENCHANTING.get();
    }

    public static double particlesJetPerPlayerPerTick() {
        return PARTICLES_JET.get();
    }

    public static boolean hudSuitEnergyBar() {
        return HUD_SUIT_ENERGY.get();
    }

    public static boolean hudSuitModuleIcons() {
        return HUD_SUIT_MODULES.get();
    }

    public static double hudSuitScale() {
        return HUD_SUIT_SCALE.get();
    }

    /** Client-side: outline the Survey Scanner's marked ores (true) or show sparks at them (false). */
    public static boolean suitScannerOutline() {
        return SUIT_SCANNER_OUTLINE.get();
    }

    /** Client-side: whether the HUD weather line shows. */
    public static boolean hudWeatherLine() {
        return HUD_WEATHER_LINE.get();
    }

    /** Client-side: whether planet skies draw aurora curtains. */
    public static boolean skyAurora() {
        return SKY_AURORA.get();
    }

    /** Client-side: whether planet skies draw shooting stars. */
    public static boolean skyShootingStars() {
        return SKY_SHOOTING_STARS.get();
    }

    /** Client-side {@code sky.bodyStyle}: {@code globe} or {@code square} (read live; see {@code SkyBodyStyle}). */
    public static String skyBodyStyle() {
        return SKY_BODY_STYLE.get();
    }

    /** Client-side {@code shaders.dimensionCompat}: {@code auto} or {@code off} (read live). */
    public static String shadersDimensionCompat() {
        return SHADERS_DIMENSION_COMPAT.get();
    }

    /** Client-side {@code shaders.drawPlanetSky}: draw the planet sky while a shader pack is active (read live). */
    public static boolean shadersDrawPlanetSky() {
        return SHADERS_DRAW_PLANET_SKY.get();
    }

    /** Client-side: whether the sky runs at {@code lite} quality ({@code sky.quality=lite}; anything else is full). */
    public static boolean skyLite() {
        return isLite(SKY_QUALITY.get());
    }

    /** {@code sky.quality} parsing: {@code lite} (any case, trimmed) is lite, everything else full. */
    public static boolean isLite(String quality) {
        return quality != null && "lite".equalsIgnoreCase(quality.trim());
    }

    /** Client-side: whether ambient planet particles spawn at all. */
    public static boolean particlesEnabled() {
        return PARTICLES_ENABLED.get();
    }

    /** Client-side spawn rate (particles per player per tick at full weather) for a particle type id. */
    public static double particleRate(String type) {
        return switch (type) {
            case "dust" -> PARTICLES_DUST.get();
            case "ash" -> PARTICLES_ASH.get();
            case "spore" -> PARTICLES_SPORE.get();
            case "diamond_dust" -> PARTICLES_DIAMOND_DUST.get();
            case "ember" -> PARTICLES_EMBER.get();
            case "nebula_mote" -> PARTICLES_NEBULA_MOTE.get();
            default -> 0.0D;
        };
    }

    /** The schema (read-only use: tests and diagnostics). */
    public static ConfigSchema schema() {
        return SCHEMA;
    }

    public static boolean isTelemetryEnabled() {
        return TELEMETRY.get();
    }

    public static double energyRateMultiplier() {
        return ENERGY_RATE.get();
    }

    public static double oxygenDrainMultiplier() {
        return OXYGEN_DRAIN.get();
    }

    public static double oxygenCapacityMultiplier() {
        return OXYGEN_CAPACITY.get();
    }

    public static double fuelCostMultiplier() {
        return FUEL_COST.get();
    }

    public static double machineSpeedMultiplier() {
        return MACHINE_SPEED.get();
    }

    /** Global multiplier applied to every resolved gravity factor (default 1.0 = unchanged). */
    public static double gravityMultiplier() {
        return GRAVITY.get();
    }

    /** Configured quarry footprint side, clamped to a practical 4..64 block range. */
    public static int quarryMaxSide() {
        return QUARRY_MAX_SIDE.get();
    }

    /** Percent a Shipyard Fabricator saves on materials ({@code shipyardDiscountPercent}). */
    public static int shipyardDiscountPercent() {
        return SHIPYARD_DISCOUNT.get();
    }

    /** Rocket fuel one Fuel Depot Tank holds, mB ({@code fuelDepotCapacityMb}). */
    public static int fuelDepotCapacityMb() {
        return FUEL_DEPOT_CAPACITY.get();
    }

    /** Rocket fuel a powered Fuel Depot pumps per tick, mB ({@code fuelDepotRefuelPerTick}). */
    public static int fuelDepotRefuelPerTick() {
        return FUEL_DEPOT_REFUEL.get();
    }

    /** Configured Tunnel Bore length cap (8..128); each tier's own maximum is clamped to it. */
    public static int tunnelBoreMaxLength() {
        return TUNNEL_BORE_MAX_LENGTH.get();
    }

    public static boolean satellitesEnabled() {
        return SATELLITES_ENABLED.get();
    }

    public static int satelliteLifetimeDays() {
        return SATELLITE_LIFETIME_DAYS.get();
    }

    public static int satellitesPerPlayer() {
        return SATELLITES_PER_PLAYER.get();
    }

    public static int surveyRadiusChunks() {
        return SURVEY_RADIUS_CHUNKS.get();
    }

    public static int surveyChunksPerSecond() {
        return SURVEY_CHUNKS_PER_SECOND.get();
    }

    public static int relayMaxPerTick() {
        return RELAY_MAX_PER_TICK.get();
    }

    public static int relayBaseLossPercent() {
        return RELAY_BASE_LOSS_PERCENT.get();
    }

    public static int relayLossPercentPer100Blocks() {
        return RELAY_LOSS_PER_100.get();
    }

    public static int relayRange() {
        return RELAY_RANGE.get();
    }

    public static int watchWarningSeconds() {
        return WATCH_WARNING_SECONDS.get();
    }

    /**
     * Base scheduled-tick delay before an orphaned quarry frame block crumbles (each block adds a
     * random spread of up to 7× this base, so the ring decays block by block; default 600 ≈ 30s–4min).
     */
    public static int quarryFrameDecayTicks() {
        return QUARRY_FRAME_DECAY_TICKS.get();
    }

    /** Whether config-gated night raids on alien villages are enabled (default true; opt-out). */
    /** Whether a new Ancient Ruin adds one NeroRuins Starlog Shard to its vault when NeroRuins is loaded (default true). */
    public static boolean precursorShards() {
        return PRECURSOR_SHARDS.get();
    }

    public static boolean alienRaidsEnabled() {
        return ALIEN_RAIDS.get();
    }

    /** Whether the Terraformer actively force-loads a small window of chunks while running (default false; opt-in). */
    public static boolean terraformerForceLoadEnabled() {
        return TERRAFORMER_FORCE_LOAD.get();
    }

    /**
     * Whether Nerospace registers its NeroLink module (player-scoped data sections, the two safe actions and
     * the live events). Default true. Checked both when the module registers and again on every snapshot,
     * action and publish, so a mid-session {@code /neroland config reload} takes effect immediately.
     */
    public static boolean linkModuleEnabled() {
        return LINK_MODULE.get();
    }

    /**
     * Whether the on-join welcome message (the Star Guide prompt and the feedback link) is sent to a
     * joining player. Default true; set false to join silently. Read on every join, so a mid-session
     * {@code /neroland config reload} takes effect immediately.
     */
    public static boolean welcomeMessageEnabled() {
        return WELCOME_MESSAGE.get();
    }

    /**
     * Inverse-scales a base work interval by the machine-speed multiplier: a higher speed yields a
     * SHORTER interval, clamped to ≥1 tick (so 10× can't produce a zero-tick interval). Mirrors the root
     * {@code Tuning} interval-clamp contract.
     */
    public static int scaleInterval(int baseTicks, double speedMultiplier) {
        return Math.max(1, (int) Math.round(baseTicks / Math.max(0.01D, speedMultiplier)));
    }

    /**
     * Applies a balance multiplier to a base integer rate, clamped to a minimum of 1 so an extreme low
     * multiplier (0.1×) can never zero a rate (mirrors the root {@code Tuning} clamping contract).
     */
    public static int scale(int base, double multiplier) {
        return Math.max(1, (int) Math.round(base * multiplier));
    }

    /**
     * Registers the schema with Neroland Core, which reads {@code nerospace.properties} immediately
     * (creating it with defaults if absent). Idempotent — safe to call once at mod init, before telemetry
     * checks {@link #isTelemetryEnabled()}.
     */
    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        ConfigManager.register(SCHEMA);
    }
}
