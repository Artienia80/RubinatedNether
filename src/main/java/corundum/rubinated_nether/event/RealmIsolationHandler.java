package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNEffects;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.networking.RealmFloatPayload;
import corundum.rubinated_nether.networking.RubinateRealmPayload;
import corundum.rubinated_nether.utils.RealmAnchors;
import corundum.rubinated_nether.utils.RealmField;
import corundum.rubinated_nether.utils.RealmIsolation;
import corundum.rubinated_nether.utils.RealmPresence;
import corundum.rubinated_nether.utils.RubinatedText;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class RealmIsolationHandler {
    private static final int TARGET_SWEEP_INTERVAL = 10;
    private static final int NULL_DAMAGE_INTERVAL = 20;
    private static final float NULL_DAMAGE = 1.0F;
    private static final double TARGET_SWEEP_RANGE = 64.0;
    private static final double LEASH_SWEEP_RANGE = 16.0;
    private static DamageSource voidDamage;
    private static final Object NO_REALM = new Object();
    private static final Map<UUID, ServerPlayer> ENTERED = new HashMap<>();
    private static final Map<UUID, Boolean> PREVIOUS_MAYFLY = new HashMap<>();
    private static final Map<UUID, Object> LAST_REALM = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        RealmPresence.tickExpel(player);
        Object realm = RealmIsolation.realmOf(player);
        boolean realmed = realm != null;
        boolean entered = ENTERED.get(id) == player;
        if (realmed && !entered) {
            enter(player);
        } else if (!realmed && entered) {
            leave(player, true);
        }
        Object current = realm == null ? NO_REALM : realm;
        Object last = LAST_REALM.put(id, current);
        if (last == null) {
            last = NO_REALM;
        }
        if (!Objects.equals(last, current)) {
            syncVisibility(player, last, current);
            player.serverLevel().getChunkSource().move(player);
        }
        if (!realmed) {
            return;
        }
        if (player.tickCount % NULL_DAMAGE_INTERVAL == 0 && !RealmPresence.isExpelling(player) && breaksInNull(player)) {
            voidDamage = new DamageSource(player.damageSources().wither().typeHolder());
            player.hurt(voidDamage, NULL_DAMAGE);
            voidDamage = null;
            if (!player.isAlive()) {
                return;
            }
        }
        RealmAnchors.syncIfChanged(player);
        player.noPhysics = true;
        player.fallDistance = 0.0F;
        player.setOnGround(false);
        if (player.isFallFlying() && player.isShiftKeyDown()) {
            player.stopFallFlying();
        }
        player.clearFire();
        player.setAirSupply(player.getMaxAirSupply());
        if (player.tickCount % TARGET_SWEEP_INTERVAL == 0) {
            clearTargets(player);
        }
    }

    private static boolean breaksInNull(ServerPlayer player) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        if (RealmField.nullDepth(x, y, z) < RealmField.BREAK_DEPTH) {
            return false;
        }
        return RealmField.breaks(x, y, z, RealmAnchors.positions(player.serverLevel()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer joined)) {
            return;
        }
        LAST_REALM.put(joined.getUUID(), NO_REALM);
        for (ServerPlayer other : joined.server.getPlayerList().getPlayers()) {
            if (other == joined || RealmIsolation.canSee(joined, other)) {
                continue;
            }
            setScript(joined, other, true);
            setScript(other, joined, true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LAST_REALM.remove(player.getUUID());
        if (ENTERED.get(player.getUUID()) == player) {
            leave(player, false);
        }
        RealmPresence.forget(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        UUID id = event.getEntity().getUUID();
        ENTERED.remove(id);
        PREVIOUS_MAYFLY.remove(id);
        if (event.isWasDeath()) {
            RealmPresence.clear(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || RealmPresence.isIn(player)) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new RealmFloatPayload(false));
        PacketDistributor.sendToPlayer(player, RubinateRealmPayload.reset());
    }

    private static void syncVisibility(ServerPlayer player, Object from, Object to) {
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other == player) {
                continue;
            }
            Object otherRealm = RealmIsolation.realmOf(other);
            boolean wasVisible = Objects.equals(from == NO_REALM ? null : from, otherRealm);
            boolean nowVisible = Objects.equals(to == NO_REALM ? null : to, otherRealm);
            if (wasVisible == nowVisible) {
                continue;
            }
            setScript(other, player, !nowVisible);
            setScript(player, other, !nowVisible);
        }
    }

    private static void setScript(ServerPlayer viewer, ServerPlayer subject, boolean scripted) {
        Component name = scripted
                ? Component.literal(subject.getGameProfile().getName()).withStyle(Style.EMPTY.withFont(RubinatedText.RUBIN_FONT))
                : subject.getTabListDisplayName();
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), viewer.server.registryAccess());
        try {
            buf.writeEnumSet(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME), ClientboundPlayerInfoUpdatePacket.Action.class);
            buf.writeVarInt(1);
            buf.writeUUID(subject.getUUID());
            buf.writeBoolean(name != null);
            if (name != null) {
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, name);
            }
            viewer.connection.send(ClientboundPlayerInfoUpdatePacket.STREAM_CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }

    private static void enter(ServerPlayer player) {
        UUID id = player.getUUID();
        ENTERED.put(id, player);
        player.stopRiding();
        player.ejectPassengers();
        for (Mob leashed : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LEASH_SWEEP_RANGE), mob -> mob.getLeashHolder() == player)) {
            leashed.dropLeash(true, true);
        }
        player.stopUsingItem();
        player.stopSleepInBed(true, true);
        player.closeContainer();
        Abilities abilities = player.getAbilities();
        PREVIOUS_MAYFLY.put(id, abilities.mayfly);
        if (!abilities.mayfly) {
            abilities.mayfly = true;
            player.onUpdateAbilities();
        }
        RealmAnchors.sync(player);
        PacketDistributor.sendToPlayer(player, new RealmFloatPayload(true));
    }

    private static void leave(ServerPlayer player, boolean online) {
        UUID id = player.getUUID();
        ENTERED.remove(id);
        RealmAnchors.forget(id);
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        Boolean previous = PREVIOUS_MAYFLY.remove(id);
        if (previous != null && !previous) {
            Abilities abilities = player.getAbilities();
            abilities.mayfly = false;
            abilities.flying = false;
            if (online) {
                player.onUpdateAbilities();
            }
        }
        if (online) {
            PacketDistributor.sendToPlayer(player, new RealmFloatPayload(false));
            leaveBlocks(player);
        }
    }

    private static void leaveBlocks(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox();
        if (level.noCollision(player, box)) {
            return;
        }
        double minY = level.getMinBuildHeight();
        double maxY = level.getMaxBuildHeight();
        double startY = Math.max(player.getY(), minY);
        if (!level.dimensionType().hasCeiling()) {
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
            startY = Math.max(startY, surface);
        }
        for (double y = startY; y < maxY; y += 1.0) {
            if (level.noCollision(player, box.move(0.0, y - player.getY(), 0.0))) {
                player.connection.teleport(player.getX(), y, player.getZ(), player.getYRot(), player.getXRot());
                return;
            }
        }
    }

    private static void clearTargets(ServerPlayer player) {
        AABB area = player.getBoundingBox().inflate(TARGET_SWEEP_RANGE);
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, area, mob -> targets(mob, player))) {
            mob.setTarget(null);
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
        }
    }

    private static boolean targets(Mob mob, ServerPlayer player) {
        if (mob.getTarget() == player) {
            return true;
        }
        Brain<?> brain = mob.getBrain();
        return brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)
                && brain.getMemory(MemoryModuleType.ATTACK_TARGET).filter(target -> target == player).isPresent();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && RealmIsolation.crosses(event.getEntity(), target)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        Entity cause = source.getEntity();
        Entity direct = source.getDirectEntity();
        if (RealmIsolation.isRealmed(victim)) {
            boolean fromSameRealm = cause != null && cause != victim
                    && !RealmIsolation.crosses(victim, cause) && !RealmIsolation.crosses(victim, direct);
            if (!fromSameRealm && source != voidDamage && !source.is(DamageTypes.GENERIC_KILL)) {
                event.setCanceled(true);
            }
        } else if (RealmIsolation.crosses(victim, cause) || RealmIsolation.crosses(victim, direct)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChat(ServerChatEvent event) {
        ServerPlayer sender = event.getPlayer();
        var players = sender.server.getPlayerList().getPlayers();
        boolean crossing = false;
        for (ServerPlayer other : players) {
            if (!RealmIsolation.canSee(sender, other)) {
                crossing = true;
                break;
            }
        }
        if (!crossing) {
            return;
        }
        event.setCanceled(true);
        ChatType.Bound bound = ChatType.bind(ChatType.CHAT, sender);
        PlayerChatMessage message = PlayerChatMessage.unsigned(sender.getUUID(), event.getRawText())
                .withUnsignedContent(event.getMessage());
        sender.server.logChatMessage(message.decoratedContent(), bound, null);
        OutgoingChatMessage outgoing = OutgoingChatMessage.create(message);
        for (ServerPlayer other : players) {
            if (RealmIsolation.canSee(sender, other)) {
                other.sendChatMessage(outgoing, sender.shouldFilterMessageTo(other), bound);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (RealmIsolation.crosses(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (RealmIsolation.crosses(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (RealmIsolation.crosses(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) {
            return;
        }
        if (RealmIsolation.crosses(event.getProjectile(), hit.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!RealmIsolation.isRealmed(event.getEntity())) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.is(RNTags.Items.REALM_INPUT)) {
            return;
        }
        if (stack.getItem() instanceof BlockItem || !RealmIsolation.allowsItemUse(stack)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onToss(ItemTossEvent event) {
        if (RealmIsolation.isRealmed(event.getPlayer())) {
            event.setCanceled(true);
            event.getPlayer().getInventory().placeItemBackInInventory(event.getEntity().getItem());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (RealmIsolation.isRealmed(event.getPlayer())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onXpPickup(PlayerXpEvent.PickupXp event) {
        if (RealmIsolation.isRealmed(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMount(EntityMountEvent event) {
        if (event.isMounting() && (RealmIsolation.isRealmed(event.getEntityMounting())
                || RealmIsolation.crosses(event.getEntityMounting(), event.getEntityBeingMounted()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (RealmIsolation.isRealmed(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTeleport(EntityTeleportEvent event) {
        if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand) {
            return;
        }
        if (RealmIsolation.isRealmed(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!RealmIsolation.isRealmed(event.getEntity())) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        var effect = instance.getEffect();
        boolean harmful = !effect.is(RNEffects.RUBINOUS_OMEN) && effect.value().getCategory() == MobEffectCategory.HARMFUL;
        boolean worldAura = instance.isAmbient() && !RealmIsolation.isOwnEffect(instance);
        if (harmful || worldAura) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGameEvent(VanillaGameEvent event) {
        Entity cause = event.getCause();
        if (cause != null && RealmIsolation.isRealmed(cause)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Explosion explosion = event.getExplosion();
        Entity cause = explosion.getIndirectSourceEntity() != null ? explosion.getIndirectSourceEntity() : explosion.getDirectSourceEntity();
        event.getAffectedEntities().removeIf(entity -> cause == null ? RealmIsolation.isRealmed(entity) : RealmIsolation.crosses(cause, entity));
    }
}
