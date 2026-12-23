package corundum.rubinated_nether.content.items;

import corundum.rubinated_nether.content.RNDataComponents;
import corundum.rubinated_nether.content.RNRarity;
import corundum.rubinated_nether.content.blocks.WaystoneBlock;
import corundum.rubinated_nether.content.blocks.WaystoneChunkLoader;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.utils.RealmNullSpheres;
import corundum.rubinated_nether.utils.SextantJourney;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SextantItem extends BundleItem {
    public SextantItem(Properties properties) {
        super(properties);
    }

    public static boolean isBoundTo(ItemStack stack, GlobalPos pos) {
        return stack.getItem() instanceof SextantItem && dataOf(stack).bound().contains(pos);
    }

    public static boolean knows(Player player, GlobalPos pos) {
        for (ItemStack stack : player.getInventory().items) {
            if (isBoundTo(stack, pos)) return true;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (isBoundTo(stack, pos)) return true;
        }
        return false;
    }

    public static SextantData dataOf(ItemStack stack) {
        return stack.getOrDefault(RNDataComponents.SEXTANT_DATA, SextantData.EMPTY);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        List<ItemStack> items = stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).itemCopyStream().toList();
        return items.isEmpty() ? Optional.empty() : Optional.of(new SextantTooltip(items, dataOf(stack)));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        return false;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        return false;
    }

    @Override
    public void onDestroyed(ItemEntity itemEntity) {
    }

    @Override
    public boolean canGrindstoneRepair(ItemStack stack) {
        return true;
    }

    public static boolean removeSelected(MinecraftServer server, ItemStack stack) {
        SextantData old = dataOf(stack);
        if (old.selectedPos().isEmpty()) {
            return false;
        }
        apply(server, stack, old, old.without(old.selected()));
        return true;
    }

    public static void release(MinecraftServer server, ItemStack stack) {
        SextantData data = dataOf(stack);
        if (data.tracking()) {
            data.selectedPos().ifPresent(pos -> setRubinated(server, pos, false));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return dataOf(stack).tracking() || super.isFoil(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof WaystoneBlock)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (RealmNullSpheres.isCentre(pos)) {
            return InteractionResult.FAIL;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        ItemStack stack = context.getItemInHand();
        SextantData old = dataOf(stack);
        GlobalPos target = GlobalPos.of(level.dimension(), pos);
        if (!old.canBind(target)) {
            if (context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.literal("This sextant can't hold more waystones"), true);
            }
            return InteractionResult.FAIL;
        }
        WaystoneChunkLoader.load(serverLevel, pos);
        apply(serverLevel.getServer(), stack, old, old.bind(target));
        if (context.getPlayer() instanceof ServerPlayer player) {
            RNAdvancementAwards.award(player, "bind_1_get_5_free", "bind_1_get_5_free");
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (dataOf(stack).bound().isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        MinecraftServer server = level.getServer();
        validate(server, stack);
        SextantData data = dataOf(stack);
        if (data.selectedPos().isEmpty()) {
            return InteractionResultHolder.consume(stack);
        }
        apply(server, stack, data, data.withTracking(!data.tracking()));
        SextantData now = dataOf(stack);
        if (now.tracking()) {
            announce(server, player, now);
        }
        if (now.tracking() && player instanceof ServerPlayer serverPlayer) {
            now.selectedPos().ifPresent(pos -> SextantJourney.onTracking(serverPlayer, pos));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && !dataOf(stack).bound().isEmpty()) {
            validate(level.getServer(), stack);
        }
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    public static void cycle(MinecraftServer server, ItemStack stack, Player player) {
        validate(server, stack);
        SextantData old = dataOf(stack);
        if (old.bound().size() < 2) {
            return;
        }
        apply(server, stack, old, old.next());
        announce(server, player, dataOf(stack));
    }

    private static void announce(MinecraftServer server, Player player, SextantData data) {
        Optional<GlobalPos> selected = data.selectedPos();
        if (selected.isEmpty() || !(player instanceof ServerPlayer)) {
            return;
        }
        ServerLevel target = server.getLevel(selected.get().dimension());
        Component name = target != null && target.isLoaded(selected.get().pos()) ? WaystoneBlock.nameAt(target, selected.get().pos()) : null;
        Component shown = name != null ? name : Component.translatable("block.rubinated_nether.waystone");
        player.displayClientMessage(Component.literal(data.tracking() ? "Tracking " : "Bound to ").append(shown), true);
    }

    public static void unbindNulled(MinecraftServer server, ItemStack stack) {
        validate(server, stack);
    }

    private static void validate(MinecraftServer server, ItemStack stack) {
        SextantData original = dataOf(stack);
        SextantData data = original;
        for (int i = data.bound().size() - 1; i >= 0; i--) {
            GlobalPos bound = data.bound().get(i);
            ServerLevel target = server.getLevel(bound.dimension());
            if (RealmNullSpheres.isCentre(bound.pos())) {
                if (target != null) WaystoneBlock.markNulled(target, bound.pos());
                data = data.without(i);
                continue;
            }
            if (target == null) {
                continue;
            }
            if (!target.isLoaded(bound.pos())) {
                WaystoneChunkLoader.load(target, bound.pos());
                continue;
            }
            if (!(target.getBlockState(bound.pos()).getBlock() instanceof WaystoneBlock)) {
                WaystoneChunkLoader.unload(target, bound.pos());
                data = data.without(i);
            }
        }
        if (data != original) {
            apply(server, stack, original, data);
        } else {
            syncContents(server, stack, data);
        }
    }

    private static void syncContents(MinecraftServer server, ItemStack stack, SextantData data) {
        List<ItemStack> desired = new ArrayList<>();
        for (int i = 0; i < data.bound().size(); i++) {
            GlobalPos bound = data.bound().get(i);
            ServerLevel target = server.getLevel(bound.dimension());
            if (target == null || !target.isLoaded(bound.pos())) {
                return;
            }
            ItemStack display = WaystoneBlock.displayStackOf(
                    data.tracking() && i == data.selected(),
                    WaystoneBlock.nameAt(target, bound.pos()),
                    WaystoneBlock.iconAt(target, bound.pos())
            );
            display.set(DataComponents.MAX_STACK_SIZE, SextantData.MAX_BOUND);
            desired.add(display);
        }
        BundleContents current = stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
        if (!ItemStack.listMatches(current.itemCopyStream().toList(), desired)) {
            stack.set(DataComponents.BUNDLE_CONTENTS, desired.isEmpty() ? BundleContents.EMPTY : new BundleContents(desired));
        }
    }

    private static void apply(MinecraftServer server, ItemStack stack, SextantData old, SextantData next) {
        Optional<GlobalPos> before = old.tracking() ? old.selectedPos() : Optional.empty();
        Optional<GlobalPos> after = next.tracking() ? next.selectedPos() : Optional.empty();
        if (before.isPresent() && !before.equals(after)) {
            setRubinated(server, before.get(), false);
        }
        if (after.isPresent()) {
            setRubinated(server, after.get(), true);
        }
        stack.set(RNDataComponents.SEXTANT_DATA, next);
        if (next.tracking()) {
            stack.set(DataComponents.RARITY, RNRarity.RUBINATED_NETHER_RUBY.get());
        } else if (stack.has(DataComponents.RARITY)) {
            stack.remove(DataComponents.RARITY);
        }
        syncContents(server, stack, next);
    }

    private static void setRubinated(MinecraftServer server, GlobalPos global, boolean rubinated) {
        ServerLevel level = server.getLevel(global.dimension());
        if (level == null || !level.isLoaded(global.pos())) {
            return;
        }
        BlockState state = level.getBlockState(global.pos());
        if (state.getBlock() instanceof WaystoneBlock && state.getValue(WaystoneBlock.RUBINATED) != rubinated) {
            level.setBlock(global.pos(), state.setValue(WaystoneBlock.RUBINATED, rubinated), 3);
        }
    }
}
