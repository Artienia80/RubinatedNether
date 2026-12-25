package corundum.rubinated_nether.event;

import com.mojang.logging.LogUtils;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNDamageTypes;
import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.content.TarnishStage;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.content.blocks.ChandelierBlock;
import corundum.rubinated_nether.content.blocks.entities.FreezerBlockEntity;
import corundum.rubinated_nether.content.enchantment.RNEnchantments;
import corundum.rubinated_nether.content.entity.BronzeEntity;
import corundum.rubinated_nether.content.items.DrillItem;
import corundum.rubinated_nether.content.items.MusicBoxItem;
import corundum.rubinated_nether.content.module.ToolModules;
import corundum.rubinated_nether.misc.DatapackRegistry;
import corundum.rubinated_nether.networking.CollectDiscsPayload;
import corundum.rubinated_nether.networking.SextantCyclePayload;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.blocks.WaystoneChunkLoader;
import corundum.rubinated_nether.content.blocks.entities.WaystoneBlockEntity;
import corundum.rubinated_nether.content.items.SextantData;
import corundum.rubinated_nether.content.items.SextantItem;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import corundum.rubinated_nether.networking.ConfigSync;
import corundum.rubinated_nether.networking.ConfigSyncPayload;
import corundum.rubinated_nether.networking.MusicBoxPlayPayload;
import corundum.rubinated_nether.networking.MusicBoxRetargetPayload;
import corundum.rubinated_nether.networking.MusicBoxStopPayload;
import corundum.rubinated_nether.networking.RealmAnchorsPayload;
import corundum.rubinated_nether.networking.RealmFloatPayload;
import corundum.rubinated_nether.networking.RealmClockPayload;
import corundum.rubinated_nether.utils.RealmClock;
import corundum.rubinated_nether.networking.RealmSeedPayload;
import corundum.rubinated_nether.utils.RealmSeed;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import corundum.rubinated_nether.utils.RealmPresence;
import corundum.rubinated_nether.utils.SextantJourney;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmFloat;
import corundum.rubinated_nether.utils.RealmLeylines;
import corundum.rubinated_nether.client.render.RubinateRealmRenderer;
import corundum.rubinated_nether.client.MusicBoxSoundInstance;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.InteractionHand;
import corundum.rubinated_nether.content.RubinousOmen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;


@EventBusSubscriber(modid = RubinatedNether.MODID)
public class RNCommonSubscriber {
    public static final Logger LOGGER = LogUtils.getLogger();

    @SubscribeEvent
    public static void onRubinousOmenAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getEffectInstance().getEffect().is(RNEffects.RUBINOUS_OMEN)) return;
        RNAdvancementAwards.award(player, "rubinous_omen", "rubinous_omen");
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingDamageEvent.Post event) {
        var entity = event.getEntity();
        var source = event.getSource();

        if (!source.is(RNDamageTypes.CHANDELIER)) return;
        if (!(source.getDirectEntity() instanceof FallingBlockEntity fallingBlock)) return;

        BlockState blockState = fallingBlock.getBlockState();
        if (!(blockState.getBlock() instanceof ChandelierBlock chandelier)) return;

        TarnishStage tarnishStage = chandelier.getAge();
        if (tarnishStage != TarnishStage.CRYSTALLIZED) return;

        entity.addEffect(new MobEffectInstance(RNEffects.BRONZE_DISEASED, 72000, 0));
    }

    @SubscribeEvent
    public static void onRealmBreak(BlockEvent.BreakEvent event) {
        if (RealmPresence.isIn(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRealmPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player
                && RealmPresence.isIn(player)
                && !event.getPlacedBlock().is(corundum.rubinated_nether.content.RNTags.Blocks.REALM_INPUT)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRealmLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (RealmPresence.isIn(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRealmRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (RealmPresence.isIn(event.getEntity())) {
            if (!event.getItemStack().is(corundum.rubinated_nether.content.RNTags.Items.REALM_INPUT)) {
                event.setUseItem(TriState.FALSE);
            }
            if (!event.getLevel().getBlockState(event.getPos()).is(corundum.rubinated_nether.content.RNTags.Blocks.REALM_IMMUNE)) {
                event.setUseBlock(TriState.FALSE);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onWaystoneNullOffering(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        ItemStack held = event.getItemStack();
        if (!held.is(RNBlocks.NULL_ABSENCE.get().asItem())) return;
        if (!(event.getLevel().getBlockState(pos).getBlock() instanceof WaystoneBlock)) return;
        boolean inRealm = event.getLevel().isClientSide ? RealmFloat.isFloating(player) : RealmPresence.isIn(player);
        if (!inRealm || player.isSpectator()
                || corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(pos)) return;
        if (!event.getLevel().isClientSide && player.getServer() != null) {
            corundum.rubinated_nether.utils.RealmNullSphereStore.add(player.getServer(), pos.immutable());
            WaystoneBlock.markNulled((net.minecraft.server.level.ServerLevel) event.getLevel(), pos);
            for (ServerPlayer online : player.getServer().getPlayerList().getPlayers()) {
                for (int i = 0; i < online.getInventory().getContainerSize(); i++) {
                    ItemStack stack = online.getInventory().getItem(i);
                    if (stack.getItem() instanceof SextantItem) SextantItem.unbindNulled(player.getServer(), stack);
                }
            }
            held.consume(1, player);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onWaystonePortal(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        if (!(event.getLevel().getBlockState(pos).getBlock() instanceof WaystoneBlock)) return;
        GlobalPos waystone = GlobalPos.of(event.getLevel().dimension(), pos);
        if (!SextantItem.isBoundTo(event.getItemStack(), waystone) || player.isSecondaryUseActive()) return;
        if (corundum.rubinated_nether.utils.RealmNullSpheres.isCentre(pos)) return;
        boolean inRealm = event.getLevel().isClientSide ? RealmFloat.isFloating(player) : RealmPresence.isIn(player);
        if (!event.getLevel().isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (inRealm) {
                boolean arrived = SextantJourney.arrives(serverPlayer);
                if (RealmPresence.leave(serverPlayer) && arrived) {
                    RNAdvancementAwards.award(serverPlayer, "arduous_journey", "arduous_journey");
                }
            } else {
                RealmPresence.enter(serverPlayer, serverPlayer.blockPosition());
            }
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onWaystoneIconSet(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!player.isSecondaryUseActive()) return;
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || held.getItem() instanceof SextantItem) return;
        if (RealmPresence.isIn(player)) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!(level.getBlockState(pos).getBlock() instanceof WaystoneBlock)) return;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WaystoneBlockEntity waystone) {
            Item icon = held.is(RNBlocks.WAYSTONE.asItem()) ? null : held.getItem();
            if (waystone.getIcon() != icon) {
                waystone.setIcon(icon);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void changeBronzeSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof BronzeEntity bronzeEntity)) return;

        event.setNewSize(bronzeEntity.isBurrowed() ?
                EntityDimensions.fixed(0.35F, 0.375F) :
                EntityDimensions.scalable(0.7F, 1.4F));
    }

    @SubscribeEvent
    public static void modifyBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        var itemStack = player.getMainHandItem();

        if (!(itemStack.getItem() instanceof DrillItem drillItem)) return;

        // getNewSpeed(), not getOriginalSpeed(): haste / fatigue have already been removed from it for mechanical tools
        var modified = drillItem.calcModifier(itemStack, event.getNewSpeed());
        if (modified > event.getNewSpeed())
            event.setNewSpeed(modified);
    }

    @SubscribeEvent
    public static void modifyCurseBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        var itemStack = player.getMainHandItem();
        int curseLevel = itemStack.getEnchantmentLevel(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(RNEnchantments.DEFICIENCY_CURSE));

        if (curseLevel > 0) {
            event.setNewSpeed(Math.max(0.1f, event.getOriginalSpeed() - (float) curseLevel));
        }
    }

    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores"));

    /**
     * Blessed Fortune: while Blessed, mining an ore has a chance (scaling with remaining effect time)
     * to roll the block's loot a second time. Replaces BlessedFortuneMixin.
     * <p>
     * Runs first so that other BlockDropsEvent listeners also see the bonus drops, like they did when
     * the mixin added them to NeoForge's captured drop list.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void doubleBlessedOreDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player)) return;

        MobEffectInstance blessed = player.getEffect(RNEffects.BLESSED);
        if (blessed == null || !event.getState().is(ORES)) return;

        ServerLevel level = event.getLevel();
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS) || level.restoringBlockSnapshots) return;

        if (actsAsSilkTouch(level, event.getTool())) return;

        float chance = Math.min(1.0f, blessed.getDuration() / 384000.0f);
        if (player.getRandom().nextFloat() >= chance) return;

        BlockPos pos = event.getPos();
        for (ItemStack stack : Block.getDrops(event.getState(), level, pos, event.getBlockEntity(), player, event.getTool())) {
            if (stack.isEmpty()) continue;
            // Same placement as Block.popResource
            double halfHeight = EntityType.ITEM.getHeight() / 2.0;
            double x = pos.getX() + 0.5 + Mth.nextDouble(level.random, -0.25, 0.25);
            double y = pos.getY() + 0.5 + Mth.nextDouble(level.random, -0.25, 0.25) - halfHeight;
            double z = pos.getZ() + 0.5 + Mth.nextDouble(level.random, -0.25, 0.25);
            ItemEntity entity = new ItemEntity(level, x, y, z, stack);
            entity.setDefaultPickUpDelay();
            event.getDrops().add(entity);
        }
    }

    private static boolean actsAsSilkTouch(ServerLevel level, ItemStack tool) {
        if (ToolModules.has(tool, ToolModules.DAMPENING)) return true;
        Holder<Enchantment> silkTouch = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        return tool.getEnchantmentLevel(silkTouch) > 0;
    }

    @SubscribeEvent
    public static void freezerFuel(ServerAboutToStartEvent event) {
        FreezerBlockEntity.cleanFreezingTimes();

        var entries = event.getServer().registryAccess().registryOrThrow(DatapackRegistry.FREEZER_FUELS).entrySet();
        LOGGER.info("Registered Freezer Fuels: {}", entries.size());

        for (var entry : entries) {
            var x = entry.getValue();
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(x.item()));

            LOGGER.info(x.toString());
            FreezerBlockEntity.addItemFreezingTime(item, x.freezeTime());
        }
    }

    @SubscribeEvent
    public static void registerPocketwatchSave(RegisterPayloadHandlersEvent event) {
        // Must be registered on BOTH sides, otherwise the NeoForge handshake rejects clients
        // ("channel is missing on the server side"). The handler body only runs on the client.
        event.registrar("1").playToClient(
                PocketwatchSavePayload.TYPE,
                PocketwatchSavePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RNClientSubscriber.handlePocketwatchSave())
        );
    }

    @SubscribeEvent
    public static void registerRealmSanity(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(corundum.rubinated_nether.networking.RealmSanityPayload.TYPE,
                corundum.rubinated_nether.networking.RealmSanityPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> corundum.rubinated_nether.client.RealmSanityHud.set(payload.full(), payload.empty(), payload.exposed())));
    }

    @SubscribeEvent
    public static void registerNullAbsence(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(corundum.rubinated_nether.networking.NullAbsencePayload.TYPE,
                corundum.rubinated_nether.networking.NullAbsencePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (!(ctx.player() instanceof net.minecraft.server.level.ServerPlayer player)
                            || player.isSpectator()
                            || !corundum.rubinated_nether.utils.RealmPresence.isIn(player)) {
                        return;
                    }
                    double reach = player.blockInteractionRange() + 1.0;
                    net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
                    net.minecraft.server.level.ServerLevel level = player.serverLevel();
                    var near = corundum.rubinated_nether.utils.RealmField.absences(eye.x, eye.y, eye.z, reach + 1.0,
                                    corundum.rubinated_nether.utils.RealmAnchors.positions(level)).stream()
                            .filter(absence -> !corundum.rubinated_nether.utils.TakenAbsences.isTaken(level, absence.cell()))
                            .toList();
                    var taken = corundum.rubinated_nether.utils.RealmField.aimed(near, eye,
                            eye.add(player.getViewVector(1.0F).scale(reach)), 2.0);
                    if (taken != null) {
                        corundum.rubinated_nether.utils.TakenAbsences.take(level, taken.cell());
                        player.getInventory().placeItemBackInInventory(new ItemStack(RNBlocks.NULL_ABSENCE.get()));
                        RNAdvancementAwards.award(player, "singularity", "harvest");
                        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                                net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 0.6F);
                    }
                }));
    }

    @SubscribeEvent
    public static void onNullspaceVenture(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)
                || player.tickCount % 20 != 0 || player.isSpectator()
                || !corundum.rubinated_nether.utils.RealmPresence.isIn(player)) {
            return;
        }
        double level = corundum.rubinated_nether.utils.RealmField.value(player.getX(), player.getY(), player.getZ(),
                corundum.rubinated_nether.utils.RealmAnchors.positions(player.serverLevel()));
        if (level <= -0.65) {
            RNAdvancementAwards.award(player, "here_be_dragons", "venture");
        }
    }

    @SubscribeEvent
    public static void registerTakenAbsences(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(corundum.rubinated_nether.networking.TakenAbsencesPayload.TYPE,
                corundum.rubinated_nether.networking.TakenAbsencesPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> corundum.rubinated_nether.client.render.RealmAbsences.setTaken(payload.cells())));
    }

    @SubscribeEvent
    public static void registerSextantCycle(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(SextantCyclePayload.TYPE, SextantCyclePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    Player player = ctx.player();
                    ItemStack held = player.getMainHandItem();
                    if (held.getItem() instanceof SextantItem && player.getServer() != null) {
                        GlobalPos before = SextantItem.dataOf(held).selectedPos().orElse(null);
                        SextantItem.cycle(player.getServer(), held, player);
                        SextantData after = SextantItem.dataOf(held);
                        GlobalPos now = after.selectedPos().orElse(null);
                        if (after.tracking() && now != null && !now.equals(before) && player instanceof ServerPlayer serverPlayer) {
                            SextantJourney.onTracking(serverPlayer, now);
                        }
                    }
                })
        );
    }

    @SubscribeEvent
    public static void registerWaystoneTickets(RegisterTicketControllersEvent event) {
        event.register(WaystoneChunkLoader.CONTROLLER);
    }

    @SubscribeEvent
    public static void registerCollectDiscs(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(CollectDiscsPayload.TYPE, CollectDiscsPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    Player player = ctx.player();
                    ItemStack carried = player.containerMenu.getCarried();
                    LOGGER.info("CollectDiscs received. menu={}, carried={}", player.containerMenu.getClass().getSimpleName(), carried);
                    player.displayClientMessage(Component.literal("DEBUG server: menu="
                            + player.containerMenu.getClass().getSimpleName() + ", carried=" + carried), false);
                    if (carried.getItem() instanceof MusicBoxItem) {
                        BundleContents before = carried.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
                        MusicBoxItem.collectDiscs(carried, player.containerMenu.slots, player);
                        BundleContents after = carried.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
                        player.displayClientMessage(Component.literal("DEBUG server: box discs " + before.size() + " -> " + after.size()), false); // remove once it works
                        player.containerMenu.broadcastChanges();
                    }
                }));
    }

    @SubscribeEvent
    public static void registerMusicBoxSound(RegisterPayloadHandlersEvent event) {
        // Both sides (see registerPocketwatchSave); the handlers only ever run on the client.
        var registrar = event.registrar("1");
        registrar.playToClient(MusicBoxPlayPayload.TYPE, MusicBoxPlayPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> MusicBoxSoundInstance.handlePlay(payload)));
        registrar.playToClient(MusicBoxRetargetPayload.TYPE, MusicBoxRetargetPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> MusicBoxSoundInstance.handleRetarget(payload)));
        registrar.playToClient(MusicBoxStopPayload.TYPE, MusicBoxStopPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> MusicBoxSoundInstance.handleStop(payload)));
    }

    @SubscribeEvent
    public static void registerRubinateRealm(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(RubinateRealmPayload.TYPE, RubinateRealmPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RubinateRealmRenderer.handle(payload)));
        registrar.playToClient(RealmFloatPayload.TYPE, RealmFloatPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    RealmFloat.setClientFloating(payload.floating());
                    if (payload.floating()) {
                        RealmLeylines.warm(ctx.player().getX(), ctx.player().getY(), ctx.player().getZ());
                    }
                }));
        registrar.playToClient(RealmSeedPayload.TYPE, RealmSeedPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RealmSeed.set(payload.seed())));
        registrar.playToClient(RealmClockPayload.TYPE, RealmClockPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RealmClockClient.setOffset(payload.offset())));
        registrar.playToClient(corundum.rubinated_nether.networking.NullSpheresPayload.TYPE, corundum.rubinated_nether.networking.NullSpheresPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> corundum.rubinated_nether.utils.RealmNullSpheres.set(payload.positions())));
        registrar.playToClient(RealmAnchorsPayload.TYPE, RealmAnchorsPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RealmCompression.setAnchors(payload.positions())));
    }

    @SubscribeEvent
    public static void registerConfigSync(RegisterPayloadHandlersEvent event) {
        // Must be registered on BOTH sides (see registerPocketwatchSave).
        event.registrar("1").playToClient(ConfigSyncPayload.TYPE, ConfigSyncPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    // Singleplayer/LAN host shares the JVM statics with the server: nothing to apply.
                    if (!ctx.connection().isMemoryConnection()) ConfigSync.applyOnClient(payload);
                }));
    }

    @SubscribeEvent
    public static void seedRealm(ServerStartingEvent event) {
        RealmSeed.set(event.getServer().overworld().getSeed());
    }

    @SubscribeEvent
    public static void syncConfigOnLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, ConfigSync.snapshot());
            PacketDistributor.sendToPlayer(sp, new RealmSeedPayload(RealmSeed.world()));
            PacketDistributor.sendToPlayer(sp, new RealmClockPayload(RealmClock.offset(sp.server.overworld())));
            RealmPresence.resume(sp);
        }
    }
}
