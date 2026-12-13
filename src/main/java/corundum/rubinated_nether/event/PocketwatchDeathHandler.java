package corundum.rubinated_nether.event;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import corundum.rubinated_nether.content.items.PocketwatchData;
import corundum.rubinated_nether.content.items.PocketwatchItem;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = RubinatedNether.MODID)
public class PocketwatchDeathHandler {
    private static final Map<UUID, Integer> SAVING = new HashMap<>();

    private static ItemStack findOvercharged(ServerPlayer player, long gameTime) {
        long thresholdTicks = RNConfig.altarFullBlessingThreshold * 60L * 20L;
        for (ItemStack watch : PocketwatchItem.findPocketwatches(player)) {
            PocketwatchData data = watch.getOrDefault(RNDataComponents.POCKETWATCH_DATA, PocketwatchData.EMPTY);
            if (!PocketwatchItem.isEffectivelyTicking(data, gameTime)) {
                continue;
            }
            if (PocketwatchItem.getRemainingTicks(data, gameTime) > thresholdTicks) {
                return watch;
            }
            return ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    private static void startSave(ServerPlayer player, ItemStack watch, long gameTime) {
        watch.set(RNDataComponents.POCKETWATCH_DATA, PocketwatchData.BROKEN);
        player.getCooldowns().removeCooldown(RNItems.POCKETWATCH.get());
        PocketwatchItem.syncModelFrame(watch, gameTime);

        player.setHealth(1.0F);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        player.clearFire();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);

        SAVING.put(player.getUUID(), 0);
        PacketDistributor.sendToPlayer(player, PocketwatchSavePayload.INSTANCE);
        RNAdvancementAwards.award(player, "escape_death", "escape_death");
    }

    @SubscribeEvent
    public static void onLethalDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || SAVING.containsKey(player.getUUID())) {
            return;
        }
        if (event.getNewDamage() < player.getHealth() + player.getAbsorptionAmount()) {
            return;
        }
        long gameTime = player.level().getGameTime();
        ItemStack watch = findOvercharged(player, gameTime);
        if (watch.isEmpty()) {
            return;
        }
        event.setNewDamage(0.0F);
        startSave(player, watch, gameTime);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (SAVING.containsKey(player.getUUID())) {
            event.setCanceled(true);
            player.setHealth(1.0F);
            return;
        }

        long gameTime = player.level().getGameTime();

        for (ItemStack watch : PocketwatchItem.findPocketwatches(player)) {
            PocketwatchData data = watch.getOrDefault(RNDataComponents.POCKETWATCH_DATA, PocketwatchData.EMPTY);

            if (!PocketwatchItem.isEffectivelyTicking(data, gameTime)) {
                continue;
            }

            if (PocketwatchItem.getRemainingTicks(data, gameTime) > RNConfig.altarFullBlessingThreshold * 60L * 20L) {
                event.setCanceled(true);
                startSave(player, watch, gameTime);
            } else {
                watch.set(RNDataComponents.POCKETWATCH_DATA, PocketwatchData.EMPTY);
                PocketwatchItem.syncModelFrame(watch, gameTime);
            }
            break;
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SAVING.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Integer elapsed = SAVING.get(player.getUUID());
        if (elapsed == null) {
            return;
        }
        int next = elapsed + 1;
        if (next >= PocketwatchSavePayload.REALM_TICKS) {
            SAVING.remove(player.getUUID());
            return;
        }
        SAVING.put(player.getUUID(), next);
        if (next == PocketwatchSavePayload.TELEPORT_TICK) {
            teleportToSpawn(player);
        }
        if (next == PocketwatchSavePayload.BREAK_TICK) {
            RubinationAltarBlockEntity.trapInRealm(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        SAVING.remove(event.getEntity().getUUID());
    }

    public static void teleportToSpawn(ServerPlayer player) {
        DimensionTransition transition = player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
        ServerLevel level = transition.newLevel();
        Vec3 pos = transition.pos();

        player.stopRiding();
        player.clearFire();
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(level, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());

        if (transition.missingRespawnBlock()) {
            player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.NO_RESPAWN_BLOCK_AVAILABLE, 0.0F));
        }
    }
}
