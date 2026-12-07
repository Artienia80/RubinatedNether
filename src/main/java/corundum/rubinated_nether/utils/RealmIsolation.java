package corundum.rubinated_nether.utils;

import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.ThrowablePotionItem;

import java.util.Objects;

public final class RealmIsolation {
    private RealmIsolation() {
    }

    public static Object realmOf(Entity entity) {
        if (entity instanceof Player player) {
            return RubinationAltarBlockEntity.realmDimensionOf(player);
        }
        if (entity instanceof Projectile projectile && projectile.getOwner() instanceof Player owner) {
            return RubinationAltarBlockEntity.realmDimensionOf(owner);
        }
        return null;
    }

    public static boolean isRealmed(Entity entity) {
        return entity != null && realmOf(entity) != null;
    }

    public static boolean crosses(Entity a, Entity b) {
        return a != null && b != null && a != b && !Objects.equals(realmOf(a), realmOf(b));
    }

    public static boolean isHiddenFrom(Entity target, ServerPlayer viewer) {
        return target != viewer && !viewer.isSpectator() && !Objects.equals(realmOf(target), realmOf(viewer));
    }

    public static boolean canSee(Player a, Player b) {
        return a == b || Objects.equals(realmOf(a), realmOf(b));
    }

    public static boolean isOwnEffect(MobEffectInstance instance) {
        return instance.getEffect().unwrapKey()
                .map(key -> key.location().getNamespace().equals(RubinatedNether.MODID))
                .orElse(false);
    }

    public static boolean allowsItemUse(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        Item item = stack.getItem();
        if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(RubinatedNether.MODID)) {
            return true;
        }
        if (stack.has(DataComponents.FOOD)) {
            return true;
        }
        return item instanceof ArmorItem
                || item instanceof ElytraItem
                || item instanceof FireworkRocketItem
                || item instanceof ShieldItem
                || item instanceof SpyglassItem
                || (item instanceof PotionItem && !(item instanceof ThrowablePotionItem));
    }
}
