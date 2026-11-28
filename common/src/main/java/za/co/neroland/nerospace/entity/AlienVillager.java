package za.co.neroland.nerospace.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerospace.menu.MenuOpener;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.Planets;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.village.AlienTrades;
import za.co.neroland.nerospace.village.Reputation;

/**
 * Alien Villager (ALIEN_VILLAGERS_DESIGN.md). A social alien NPC of the nerospace planets: a
 * wary-neutral wanderer that the player wins over to unlock trades.
 *
 * <p>Phase 0/1: wanders its home biome, carries a per-individual variant (planet, biome, colour seed)
 * that drives a unique render tint + per-biome skin.
 *
 * <p>Phase 2: it is now a {@link Merchant}. Each villager tracks a per-player reputation score
 * (0..{@link Reputation#MAX}) -> 6 tiers. Gifting palette-appropriate goods raises reputation; at T1+
 * the villager opens the vanilla trading screen with a tier-gated offer list ({@link AlienTrades}).
 * Completing trades nudges reputation up. Reputation is stored on the villager for now; the Village
 * Core block (Phase 3/4) will aggregate it per-village.
 */
public class AlienVillager extends PathfinderMob implements Merchant {

    /** Which planet's species this villager belongs to (drives palette + silhouette later). */
    public enum Planet {
        // Persisted by ORDINAL ("Planet" NBT + synced data): append only, never reorder.
        GREENXERTZ("xertz"), CINDARA("ember_kin"), GLACIRA("frostbound"), NYXARA("duskborn"),
        // 2.4.0
        EUROPA("brinekin"),
        // 2.7.0
        TITAN("hazeborn");

        private final String culture;

        Planet(String culture) {
            this.culture = culture;
        }

        /** The villager culture id this species belongs to ({@code nerospace:<culture>}). */
        public net.minecraft.resources.Identifier culture() {
            return net.minecraft.resources.Identifier.fromNamespaceAndPath("nerospace", this.culture);
        }

        /** The species for a culture id, or GREENXERTZ (the 1.x default) when none matches. */
        public static Planet byCulture(net.minecraft.resources.Identifier culture) {
            for (Planet p : values()) {
                if (p.culture().equals(culture)) {
                    return p;
                }
            }
            return GREENXERTZ;
        }

        /**
         * The species stored as ordinal {@code i}. An out-of-range value (negative, or one a newer version wrote)
         * reads as {@link #GREENXERTZ}, the read default, so the fallback stays the same when a species is appended.
         */
        public static Planet byOrdinal(int i) {
            Planet[] values = values();
            return i >= 0 && i < values.length ? values[i] : GREENXERTZ;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_PLANET =
            SynchedEntityData.defineId(AlienVillager.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_BIOME =
            SynchedEntityData.defineId(AlienVillager.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_COLOR_SEED =
            SynchedEntityData.defineId(AlienVillager.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DISPLAY_TIER =
            SynchedEntityData.defineId(AlienVillager.class, EntityDataSerializers.INT);

    private static final Codec<Map<String, Integer>> REP_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);

    private boolean variantAssigned;

    private final Map<UUID, Integer> reputation = new HashMap<>();

    private Player tradingPlayer;
    private MerchantOffers offers;
    private int villagerXp;

    public AlienVillager(EntityType<? extends AlienVillager> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    //?} else {
    /*protected void defineSynchedData() {
        net.minecraft.network.syncher.SynchedEntityData builder = this.entityData;
    *///?}
        //? if >=1.20.5 {
        super.defineSynchedData(builder);
        //?} else {
        /*super.defineSynchedData();
        *///?}
        builder.define(DATA_PLANET, Planet.GREENXERTZ.ordinal());
        builder.define(DATA_BIOME, "");
        builder.define(DATA_COLOR_SEED, 0);
        builder.define(DATA_DISPLAY_TIER, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 4.0F, 1.0D, 1.2D));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (!this.variantAssigned) {
                assignVariant();
                this.variantAssigned = true;
            }
            if (this.tradingPlayer != null
                    && (this.tradingPlayer.isRemoved() || this.distanceToSqr(this.tradingPlayer) > 100.0D)) {
                this.setTradingPlayer(null);
            }
        }
    }

    private void assignVariant() {
        setColorSeed(this.random.nextInt() | 1);
        setPlanet(planetForDimension());
        Holder<Biome> biome = this.level().getBiome(this.blockPosition());
        biome.unwrapKey().ifPresent(key -> setBiomeId(key.identifier().toString()));
    }

    private Planet planetForDimension() {
        // The planet's villager culture; a world without one (or a non-planet dimension) keeps the 1.x default.
        PlanetDefinition planet = Planets.get(this.level().dimension());
        return planet == null ? Planet.GREENXERTZ
                : planet.traits().villagerCulture().map(Planet::byCulture).orElse(Planet.GREENXERTZ);
    }

    // --- Interaction: gifts + trading -----------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean gift = isGift(held);
        boolean canTrade = getTier(player) >= 1 && !this.isBaby();

        if (!gift && !canTrade) {
            if (!this.level().isClientSide()) {
                this.playSound(SoundEvents.VILLAGER_NO, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (gift) {
            receiveGift(player, held);
            return InteractionResult.SUCCESS;
        }
        if (this.getTradingPlayer() == null && this.isAlive()) {
            return startTrading(player) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    /** @return {@code true} if the trade screen actually opened. */
    private boolean startTrading(Player player) {
        rebuildOffers(player);
        this.setTradingPlayer(player);
        OptionalInt opt = MenuOpener.open(player, new SimpleMenuProvider(
                (id, inv, p) -> new MerchantMenu(id, inv, this), this.getDisplayName()));
        if (opt.isEmpty()) {
            // The platform refused the open, so there is no merchant screen and no close event coming.
            // Leaving the villager flagged as trading would lock it to a player who has no window —
            // nobody else could trade with it and they could not retry. Release it.
            this.setTradingPlayer(null);
            return false;
        }
        player.sendMerchantOffers(opt.getAsInt(), this.getOffers(), 1, this.getVillagerXp(),
                this.showProgressBar(), false);
        return true;
    }

    private void receiveGift(Player player, ItemStack held) {
        int gain = giftValue(held);
        if (gain <= 0) {
            return;
        }
        held.consume(1, player);
        addReputation(player, gain);
        this.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 1.6D, this.getZ(), 5, 0.3D, 0.3D, 0.3D, 0.0D);
        }
    }

    private boolean isGift(ItemStack stack) {
        return !stack.isEmpty() && giftValue(stack) > 0;
    }

    private int giftValue(ItemStack stack) {
        // Each culture also welcomes the good its table buys (ash, frost shards, shadow lichen; Xertz: quartz).
        String favourite = za.co.neroland.nerospace.village.VillagerCultures.byLegacy(getPlanet()).giftItem();
        if (!stack.is(ModItems.XERTZ_QUARTZ.get())
                && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(favourite)) {
            return 3;
        }
        if (stack.is(ModItems.XERTZ_QUARTZ.get())) {
            return 3;
        }
        if (stack.is(ModItems.NEROSIUM_INGOT.get())) {
            return 5;
        }
        if (stack.is(ModItems.ALIEN_FRAGMENT.get())) {
            return 6;
        }
        if (stack.is(Items.EMERALD)) {
            return 4;
        }
        return 0;
    }

    // --- Reputation -----------------------------------------------------------

    public int getReputation(Player player) {
        return this.reputation.getOrDefault(player.getUUID(), 0);
    }

    /** The stored score for {@code playerId} (0 when none); read-only, for the privacy export of an offline player. */
    public int getReputation(UUID playerId) {
        return this.reputation.getOrDefault(playerId, 0);
    }

    public int getTier(Player player) {
        return Reputation.tier(getReputation(player));
    }

    public void addReputation(Player player, int amount) {
        int value = Reputation.clamp(getReputation(player) + amount);
        this.reputation.put(player.getUUID(), value);
        refreshDisplayTier();
        if (this.tradingPlayer == player) {
            this.offers = null;
        }
    }

    /**
     * Whether this villager currently stores a reputation score for {@code playerId}. Used by the erasure
     * sweep to pick out only the villagers it actually has to touch.
     */
    public boolean remembers(UUID playerId) {
        return playerId != null && this.reputation.containsKey(playerId);
    }

    /**
     * POPIA/GDPR: drops a player's reputation entry from this villager.
     *
     * <p>{@link #reputation} is keyed by raw player UUID and is serialised into the villager's own entity
     * NBT, which makes it a per-player store in its own right — it must be reachable by Core's shared
     * erasure hook, and it is, through {@code data.NerospaceErasure}. Dropping the entry in memory is
     * enough to remove it from disk: the entity is written out from its live state on the next chunk save.</p>
     *
     * @return {@code true} if an entry was actually removed
     */
    public boolean forgetPlayer(UUID playerId) {
        if (playerId == null || this.reputation.remove(playerId) == null) {
            return false;
        }
        refreshDisplayTier();
        if (this.tradingPlayer != null && playerId.equals(this.tradingPlayer.getUUID())) {
            this.offers = null;
        }
        return true;
    }

    private void refreshDisplayTier() {
        int best = 0;
        for (int score : this.reputation.values()) {
            best = Math.max(best, Reputation.tier(score));
        }
        this.entityData.set(DATA_DISPLAY_TIER, best);
    }

    public int getDisplayTier() {
        return this.entityData.get(DATA_DISPLAY_TIER);
    }

    private void rebuildOffers(Player player) {
        int tier = player != null ? getTier(player) : 1;
        // One table per culture; the culture follows from the ordinal-persisted species.
        this.offers = AlienTrades.forCulture(getPlanet().culture(), Math.max(1, tier));
    }

    // --- Merchant -------------------------------------------------------------

    @Override
    public void setTradingPlayer(Player player) {
        this.tradingPlayer = player;
        if (player == null) {
            this.offers = null;
        }
    }

    @Override
    public Player getTradingPlayer() {
        return this.tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (this.offers == null) {
            rebuildOffers(this.tradingPlayer);
        }
        return this.offers;
    }

    @Override
    public void overrideOffers(MerchantOffers newOffers) {
        this.offers = newOffers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        this.villagerXp += Math.max(1, offer.getXp());
        if (this.tradingPlayer != null) {
            addReputation(this.tradingPlayer, 1);
        }
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
        // No price-demand simulation in Phase 2.
    }

    @Override
    public int getVillagerXp() {
        return this.villagerXp;
    }

    @Override
    public void overrideXp(int xp) {
        this.villagerXp = xp;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return this.level().isClientSide();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.tradingPlayer == player && this.isAlive() && this.distanceToSqr(player) <= 100.0D;
    }

    // --- Variant accessors -----------------------------------------------------

    public Planet getPlanet() {
        return Planet.byOrdinal(this.entityData.get(DATA_PLANET));
    }

    public void setPlanet(Planet planet) {
        this.entityData.set(DATA_PLANET, planet.ordinal());
    }

    public String getBiomeId() {
        return this.entityData.get(DATA_BIOME);
    }

    public void setBiomeId(String id) {
        this.entityData.set(DATA_BIOME, id);
    }

    public int getColorSeed() {
        return this.entityData.get(DATA_COLOR_SEED);
    }

    public void setColorSeed(int seed) {
        this.entityData.set(DATA_COLOR_SEED, seed);
    }

    // --- Persistence -----------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ValueOutput output = ValueOutput.of(tag, this.registryAccess());
    *///?}
        output.putInt("Planet", this.entityData.get(DATA_PLANET));
        output.putString("HomeBiome", getBiomeId());
        output.putInt("ColorSeed", getColorSeed());
        output.putBoolean("VariantAssigned", this.variantAssigned);
        output.putInt("VillagerXp", this.villagerXp);
        Map<String, Integer> serial = new HashMap<>();
        this.reputation.forEach((uuid, score) -> serial.put(uuid.toString(), score));
        output.store("Reputation", REP_CODEC, serial);
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
    //?} else {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ValueInput input = ValueInput.of(tag, this.registryAccess());
    *///?}
        this.entityData.set(DATA_PLANET, input.getIntOr("Planet", Planet.GREENXERTZ.ordinal()));
        setBiomeId(input.getStringOr("HomeBiome", ""));
        setColorSeed(input.getIntOr("ColorSeed", 0));
        this.variantAssigned = input.getBooleanOr("VariantAssigned", false);
        this.villagerXp = input.getIntOr("VillagerXp", 0);
        this.reputation.clear();
        Optional<Map<String, Integer>> stored = input.read("Reputation", REP_CODEC);
        stored.ifPresent(map -> {
            if (map.isEmpty()) {
                return;
            }
            // POPIA/GDPR load-time filter: an erasure request can arrive while this villager's chunk is unloaded,
            // so the loaded-entity sweep in data.NerospaceErasure never sees it. Drop the entry here instead (it is
            // simply not written back on the next chunk save): erased this session, or still in the Village Core
            // ledger's bounded, salted erasure-key list (no new data is stored for this).
            java.util.function.Predicate<UUID> erased =
                    za.co.neroland.nerospace.data.NerospaceErasure.villagerReputationFilter(this.level());
            map.forEach((key, score) -> {
                UUID id;
                try {
                    id = UUID.fromString(key);
                } catch (IllegalArgumentException ignored) {
                    return; // skip malformed UUID keys
                }
                if (erased.test(id)) {
                    return;
                }
                this.reputation.put(id, score);
            });
        });
        refreshDisplayTier();
    }

    // --- Sounds ---------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }
}
