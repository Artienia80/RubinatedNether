package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import corundum.rubinated_nether.content.RNBlockEntities;
import corundum.rubinated_nether.content.RNBlocks;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RNRecipes;
import corundum.rubinated_nether.content.RNStats;
import corundum.rubinated_nether.content.RNTags;
import corundum.rubinated_nether.content.blocks.entities.BrazierBlockEntity;
import corundum.rubinated_nether.content.effect.BrazierPowerEffect;
import corundum.rubinated_nether.content.items.RuneItem;
import corundum.rubinated_nether.content.recipe.BaptismRecipe;
import corundum.rubinated_nether.utils.BrazierTracker;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import corundum.rubinated_nether.utils.RNConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.stream.Stream;

public class BrazierBlock extends BaseEntityBlock {
    public static final MapCodec<BrazierBlock> CODEC = simpleCodec(BrazierBlock::new);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 9);

    protected static final VoxelShape SHAPE = Stream.of(
            box(0, 0, 0, 16, 3, 16),
            box(2, 2, 2, 14, 5, 14),
            box(2, 5, 2, 14, 8, 14),
            box(2, 6, 2, 14, 16, 14)
    ).reduce(Shapes::or).get();

    protected static final VoxelShape COLLISION_SHAPE =
            Shapes.join(SHAPE, box(1.5, 6, 1.5, 14.5, 16, 14.5), BooleanOp.NOT_SAME);

    public BrazierBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);

        if (!level.isClientSide) {
            level.updateNeighborsAt(pos.below(), this);
            BrazierTracker.set(level, pos, state.getValue(LEVEL) > 0);
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof BrazierBlockEntity brazier) {
                blockEntity.setChanged();
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        int currentLevel = state.getValue(LEVEL);
        BlockEntity be = level.getBlockEntity(pos);

        if (!(be instanceof BrazierBlockEntity brazier)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (stack.is(RNTags.Items.GREAT_BRAZIER_FUEL)) {
            if (!level.isClientSide) {
                int secondsPerLevel = RNConfig.getBrazierSecondsPerLevel();
                int maxSeconds = secondsPerLevel * 9;

                if (brazier.getRemainingFuelSeconds() == 0) {
                    // Empty brazier - add with bonus
                    brazier.addFuelWithBonus(9, 1.05f);

                    int newLevel = brazier.calculateLevelFromFuel();
                    level.setBlock(pos, state.setValue(LEVEL, Math.min(9, newLevel)), 3);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);

                    if (!player.isCreative()) {
                        // Check if this is a bucket item
                        if (stack.is(RNItems.MOLTEN_RUBY_BUCKET.get())) {
                            // Replace bucket with empty bucket in the same slot
                            stack.shrink(1);
                            if (stack.isEmpty()) {
                                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                            } else {
                                // If there were multiple buckets, give back the empty bucket
                                ItemStack emptyBucket = new ItemStack(Items.BUCKET);
                                if (!player.getInventory().add(emptyBucket)) {
                                    player.drop(emptyBucket, false);
                                }
                            }
                        } else {
                            // For non-bucket items (Molten Ruby Block), just shrink
                            stack.shrink(1);
                        }
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                } else if (brazier.getRemainingFuelSeconds() + (secondsPerLevel * 9) <= maxSeconds) {
                    // Partially filled - add without bonus
                    brazier.addFuel(9);

                    int newLevel = brazier.calculateLevelFromFuel();
                    level.setBlock(pos, state.setValue(LEVEL, Math.min(9, newLevel)), 3);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);

                    if (!player.isCreative()) {
                        // Check if this is a bucket item
                        if (stack.is(RNItems.MOLTEN_RUBY_BUCKET.get())) {
                            // Replace bucket with empty bucket in the same slot
                            stack.shrink(1);
                            if (stack.isEmpty()) {
                                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                            } else {
                                // If there were multiple buckets, give back the empty bucket
                                ItemStack emptyBucket = new ItemStack(Items.BUCKET);
                                if (!player.getInventory().add(emptyBucket)) {
                                    player.drop(emptyBucket, false);
                                }
                            }
                        } else {
                            // For non-bucket items (Molten Ruby Block), just shrink
                            stack.shrink(1);
                        }
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            } else {
                // Client side - only show animation if completely empty
                if (currentLevel == 0) {
                    return ItemInteractionResult.sidedSuccess(true);
                }
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Molten Ruby - add one level
        if (stack.is(RNTags.Items.STANDARD_BRAZIER_FUEL)) {
            if (currentLevel < 9) {
                if (!level.isClientSide) {
                    brazier.addFuel(1);

                    // Update to visual level based on actual fuel
                    int newLevel = brazier.calculateLevelFromFuel();
                    level.setBlock(pos, state.setValue(LEVEL, Math.min(9, newLevel)), 3);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.5F);

                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Molten Ruby Nugget - add 1/9th of a level
        if (stack.is(RNTags.Items.SMALL_BRAZIER_FUEL)) {
            if (currentLevel < 9) {
                if (!level.isClientSide) {
                    int oldLevel = brazier.calculateLevelFromFuel();
                    brazier.addFuelNuggets(1);
                    int newLevel = brazier.calculateLevelFromFuel();

                    // Only update blockstate if we crossed a level threshold
                    if (newLevel != oldLevel) {
                        level.setBlock(pos, state.setValue(LEVEL, Math.min(9, newLevel)), 3);
                        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.8F, 1.8F);
                    } else {
                        // Still play a quieter sound for feedback
                        level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.5F, 1.5F);
                    }

                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        BaptismRecipe baptism = level.getRecipeManager()
                .getRecipeFor(RNRecipes.BAPTISM.get(), new SingleRecipeInput(stack), level)
                .map(RecipeHolder::value)
                .orElse(null);
        if (baptism != null) {
            int fuelCost = baptism.getFuelLevels();

            if (!level.isClientSide) {
                int secondsPerLevel = RNConfig.getBrazierSecondsPerLevel();

                if (brazier.getRemainingFuelSeconds() > secondsPerLevel * fuelCost) {
                    int oldLevel = currentLevel;

                    ItemStack baptised = baptism.assemble(new SingleRecipeInput(stack), level.registryAccess());

                    brazier.addFuel(-fuelCost);

                    int newLevel = brazier.calculateLevelFromFuel();
                    level.setBlock(pos, state.setValue(LEVEL, newLevel), 3);

                    if (newLevel != oldLevel) {
                        brazier.updateEffectAmplifiersForLevelChange(level, pos, newLevel);
                    }

                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }

                    boolean baptisedRune = baptised.getItem() instanceof RuneItem;
                    boolean baptisedOffering = baptised.is(RNItems.RITUAL_OFFERING.get());
                    boolean baptisedPomegranate = baptised.is(RNItems.RUBINATED_POMEGRANATE.get());

                    if (!player.getInventory().add(baptised)) {
                        player.drop(baptised, false);
                    }

                    player.awardStat(RNStats.BAPTISE_ITEM.get());

                    if (player instanceof ServerPlayer serverPlayer && baptisedRune) {
                        RNAdvancementAwards.award(serverPlayer, "baptism", "baptised_rune");
                    }

                    if (player instanceof ServerPlayer serverPlayer && baptisedOffering) {
                        RNAdvancementAwards.award(serverPlayer, "baptise_rod", "baptised_rod");
                    }

                    if (player instanceof ServerPlayer serverPlayer && baptisedPomegranate) {
                        RNAdvancementAwards.award(serverPlayer, "very_red_diet", "trigger");
                    }

                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);

                    return ItemInteractionResult.sidedSuccess(false);
                }
            } else {
                if (currentLevel > fuelCost) {
                    return ItemInteractionResult.sidedSuccess(true);
                }
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Bucket - extract ruby block (scoops ALL fuel out)
        if (stack.getItem() instanceof BucketItem && stack.is(Items.BUCKET)) {
            if (currentLevel > 0) {
                if (!level.isClientSide) {
                    int secondsPerLevel = RNConfig.getBrazierSecondsPerLevel();
                    int oldFuelSeconds = brazier.getRemainingFuelSeconds();

                    // Check if there's at least 9 levels worth of fuel
                    if (oldFuelSeconds >= secondsPerLevel * 9) {
                        // Bucket scoops out ALL fuel (destroys any bonus fuel)
                        brazier.setFuelForLevel(0);

                        // Update visual level to 0
                        level.setBlock(pos, state.setValue(LEVEL, 0), 3);

                        // Clear all effects immediately since brazier is now empty
                        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
                        AABB area = new AABB(x, y, z, x + 1, y + 1, z + 1).inflate(RNConfig.brazierEffectRange);
                        Predicate<Entity> selector = EntitySelector.withinDistance(x + 0.5, y + 0.5, z + 0.5, RNConfig.brazierEffectRange)
                                .and(EntitySelector.NO_SPECTATORS)
                                .and(e -> !corundum.rubinated_nether.utils.RealmIsolation.isRealmed(e));

                        for (ServerPlayer serverPlayer : level.getEntitiesOfClass(ServerPlayer.class, area, selector)) {
                            if (BrazierPowerEffect.isFromBrazier(serverPlayer)) {
                                BrazierPowerEffect.removeBrazierPower(serverPlayer);
                            }
                        }

                        // Consume bucket and give molten ruby bucket
                        if (!player.isCreative()) {
                            stack.shrink(1);
                        }

                        ItemStack moltenRubyBucket = new ItemStack(RNItems.MOLTEN_RUBY_BUCKET.get(), 1);
                        if (!player.getInventory().add(moltenRubyBucket)) {
                            player.drop(moltenRubyBucket, false);
                        }

                        level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Shovel - extract fuel (gives ruby or nuggets based on remaining time)
        if (stack.getItem() instanceof net.minecraft.world.item.ShovelItem) {
            if (currentLevel > 0) {
                if (!level.isClientSide) {
                    // Store old fuel amount before extraction
                    int oldFuelSeconds = brazier.getRemainingFuelSeconds();
                    int secondsPerLevel = RNConfig.getBrazierSecondsPerLevel();
                    int oldLevel = currentLevel;

                    ItemStack extracted = brazier.extractFuel();

                    if (!extracted.isEmpty()) {
                        int secondsRemoved;

                        // Note: extractFuel() should now never return a ruby block
                        // since those must be extracted with a bucket
                        if (extracted.is(RNItems.MOLTEN_RUBY.get())) {
                            secondsRemoved = secondsPerLevel;
                        } else if (extracted.is(RNItems.MOLTEN_RUBY_NUGGET.get())) {
                            int secondsPerNugget = secondsPerLevel / 9;
                            secondsRemoved = extracted.getCount() * secondsPerNugget;
                        } else {
                            secondsRemoved = 0;
                        }

                        // Calculate durability damage
                        int baseDamage;
                        if (extracted.is(RNItems.MOLTEN_RUBY.get())) {
                            baseDamage = 9;
                        } else if (extracted.is(RNItems.MOLTEN_RUBY_NUGGET.get())) {
                            baseDamage = extracted.getCount();
                        } else {
                            baseDamage = 0;
                        }

                        // Double damage if not netherite shovel
                        boolean isNetheriteShovel = stack.is(Items.NETHERITE_SHOVEL);
                        int finalDamage = isNetheriteShovel ? baseDamage : baseDamage * 2;

                        // Apply tool damage
                        if (!player.isCreative() && stack.isDamageableItem()) {
                            net.minecraft.world.entity.EquipmentSlot equipmentSlot = hand == InteractionHand.MAIN_HAND ?
                                    net.minecraft.world.entity.EquipmentSlot.MAINHAND :
                                    net.minecraft.world.entity.EquipmentSlot.OFFHAND;
                            stack.hurtAndBreak(finalDamage, player, equipmentSlot);
                        }

                        // Update visual level
                        int newLevel = brazier.calculateLevelFromFuel();
                        level.setBlock(pos, state.setValue(LEVEL, newLevel), 3);

                        // Update effects if level changed
                        if (newLevel != oldLevel) {
                            brazier.updateEffectAmplifiersForLevelChange(level, pos, newLevel);
                        }

                        level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);

                        // Give back the extracted item
                        if (!player.getInventory().add(extracted)) {
                            player.drop(extracted, false);
                        }
                    } else {
                        // Not enough fuel to extract even a nugget - fuel was voided
                        // Immediately remove effects from all players in range
                        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
                        AABB area = new AABB(x, y, z, x + 1, y + 1, z + 1).inflate(RNConfig.brazierEffectRange);
                        Predicate<Entity> selector = EntitySelector.withinDistance(x + 0.5, y + 0.5, z + 0.5, RNConfig.brazierEffectRange)
                                .and(EntitySelector.NO_SPECTATORS)
                                .and(e -> !corundum.rubinated_nether.utils.RealmIsolation.isRealmed(e));

                        for (ServerPlayer serverPlayer : level.getEntitiesOfClass(ServerPlayer.class, area, selector)) {
                            if (BrazierPowerEffect.isFromBrazier(serverPlayer)) {
                                BrazierPowerEffect.removeBrazierPower(serverPlayer);
                            }
                        }

                        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.0F);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    // Override onRemove to remove effect from players when brazier is broken
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // Only remove effects if the block is actually being removed (not just changing state)
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide) {
                level.updateNeighborsAt(pos.below(), this);
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity instanceof BrazierBlockEntity brazier) {
                    // Pass the current position so it's excluded from the search
                    brazier.removeEffectFromAllPlayersInRange(level, pos);
                }
            }
        }

        // Call super AFTER we've cleaned up effects
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == Direction.UP ? state.getValue(LEVEL) : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == Direction.UP ? state.getValue(LEVEL) : 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrazierBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide) {
            return createTickerHelper(blockEntityType, RNBlockEntities.BRAZIER.get(), BrazierBlockEntity::clientTickStatic);
        }
        return createTickerHelper(blockEntityType, RNBlockEntities.BRAZIER.get(), BrazierBlockEntity::serverTickStatic);
    }
}