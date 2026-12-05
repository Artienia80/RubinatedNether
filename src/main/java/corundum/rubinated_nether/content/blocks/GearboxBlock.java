package corundum.rubinated_nether.content.blocks;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import corundum.rubinated_nether.content.RNItems;
import corundum.rubinated_nether.content.RubinousOmen;
import corundum.rubinated_nether.content.TarnishStage;
import corundum.rubinated_nether.content.blocks.entities.gearbox.GearboxBlockEntity;
import corundum.rubinated_nether.utils.RNAdvancementAwards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GearboxBlock extends TarnishingBronzeBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<GearboxBlock> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    TarnishStage.CODEC.fieldOf("tarnishing_state").forGetter(GearboxBlock::getAge),
                    propertiesCodec()
            ).apply(instance, GearboxBlock::new)
    );

    public static final int MAX_CRANK = 15;
    public static final int STEP_TICKS = 10;
    public static final int STEPS_PER_TURN = 12;
    public static final float SNAP_TICKS = 3.0F;
    public static final float KEY_BREAK_CHANCE = 0.5F;
    public static final double PLAYER_SCAN_RADIUS = 64.0;
    public static final double WITNESS_RADIUS = 32.0;
    public static final double CRYSTALLIZED_TRIGGER_RADIUS = 16.0;

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty COOLING_DOWN = BooleanProperty.create("cooling_down");
    public static final IntegerProperty CRANK_LEVEL = BlockStateProperties.LEVEL;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");

    public GearboxBlock(TarnishStage stage, Properties properties) {
        super(stage, properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(POWERED, false)
                .setValue(COOLING_DOWN, false)
                .setValue(CRANK_LEVEL, 0)
                .setValue(WATERLOGGED, false)
                .setValue(NATURAL, true)
                .setValue(BROKEN, false));
    }

    public MapCodec<GearboxBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWERED, COOLING_DOWN, CRANK_LEVEL, WATERLOGGED, NATURAL, BROKEN);
        super.createBlockStateDefinition(builder);
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(LIT, false)
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()))
                .setValue(COOLING_DOWN, false)
                .setValue(CRANK_LEVEL, 0)
                .setValue(NATURAL, false)
                .setValue(BROKEN, !corundum.rubinated_nether.utils.BoxVariant.isGenerated(context.getItemInHand()))
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !isPeaceful(level)) {
            boolean powered = serverLevel.hasNeighborSignal(pos);
            if (powered && !state.getValue(LIT) && !state.getValue(COOLING_DOWN) && !state.getValue(BROKEN)) {
                fireLit(serverLevel, state.setValue(POWERED, true), pos);
                serverLevel.setBlock(pos, serverLevel.getBlockState(pos).setValue(POWERED, true), 3);
            }
            // Crystallized gearboxes start polling immediately on placement
            if (getAge() == TarnishStage.CRYSTALLIZED) {
                serverLevel.scheduleTick(pos, this, 20);
            }
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    private static boolean isPeaceful(Level level) {
        return level.getDifficulty() == Difficulty.PEACEFUL;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide()) {
            // If the world is on peaceful, deactivate immediately
            if (isPeaceful(level)) {
                if (state.getValue(LIT) || state.getValue(COOLING_DOWN) || state.getValue(CRANK_LEVEL) > 0) {
                    level.setBlock(pos, state
                            .setValue(LIT, false)
                            .setValue(COOLING_DOWN, false)
                            .setValue(CRANK_LEVEL, 0), 3);
                    if (level.getBlockEntity(pos) instanceof GearboxBlockEntity be) {
                        be.forceReset();
                    }
                }
                return;
            }

            if (state.getValue(COOLING_DOWN)) {
                super.tick(state, level, pos, random);
                // Crystallized gearboxes keep polling even during cooldown
                if (getAge() == TarnishStage.CRYSTALLIZED) {
                    level.scheduleTick(pos, this, 20);
                }
                return;
            }

            // Crystallized gearboxes auto-trigger when a player is within 16 blocks
            if (getAge() == TarnishStage.CRYSTALLIZED
                    && !state.getValue(LIT)
                    && isCrankable(state)) {
                AABB triggerBox = AABB.ofSize(
                        net.minecraft.world.phys.Vec3.atCenterOf(pos),
                        CRYSTALLIZED_TRIGGER_RADIUS * 2,
                        CRYSTALLIZED_TRIGGER_RADIUS * 2,
                        CRYSTALLIZED_TRIGGER_RADIUS * 2
                );
                boolean playerNearby = !level.getEntitiesOfClass(Player.class, triggerBox, player -> !corundum.rubinated_nether.utils.RealmIsolation.isRealmed(player)).isEmpty();
                if (playerNearby) {
                    fireLit(level, state, pos);
                    level.scheduleTick(pos, this, 20);
                    return;
                }
                // Keep polling every second while idle
                level.scheduleTick(pos, this, 20);
            }

            int crankCount = state.getValue(CRANK_LEVEL);
            if (crankCount >= MAX_CRANK) {
                fireLit(level, state, pos);
            } else if (crankCount > 0) {
                unwindCrank(level, state, pos);
            }
        }
        super.tick(state, level, pos, random);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Swapping to another tarnish stage replaces the block entity, which would wipe an in-progress spawn wave
        if (state.getValue(LIT) || state.getValue(COOLING_DOWN) || state.getValue(CRANK_LEVEL) > 0) {
            return;
        }
        super.randomTick(state, level, pos, random);
    }

    void fireLit(ServerLevel level, BlockState state, BlockPos pos) {
        // Never activate on peaceful
        if (isPeaceful(level)) return;

        Difficulty difficulty = level.getDifficulty();

        int baseTotal;
        int baseWaveSize;
        int waveDelaySecs;

        switch (difficulty) {
            case HARD ->   { baseTotal = 16; baseWaveSize = 4; waveDelaySecs = 100; }
            case NORMAL -> { baseTotal = 12; baseWaveSize = 3; waveDelaySecs = 80;  }
            default ->     { baseTotal = 6;  baseWaveSize = 2; waveDelaySecs = 60;  }
        }

        // Scan for nearby players
        AABB scanBox = AABB.ofSize(
                net.minecraft.world.phys.Vec3.atCenterOf(pos),
                PLAYER_SCAN_RADIUS * 2, PLAYER_SCAN_RADIUS * 2, PLAYER_SCAN_RADIUS * 2
        );
        List<Player> nearbyPlayers = level.getEntitiesOfClass(Player.class, scanBox, player -> !corundum.rubinated_nether.utils.RealmIsolation.isRealmed(player));
        int playerCount = Math.max(1, nearbyPlayers.size());

        // Rubinous Omen: Bad Omen converts to it, and it spreads to every player this gearbox detects
        // and to any gearbox within 32 blocks
        RubinousOmen.Omen omen = RubinousOmen.detectAndConvert(level, pos);
        if (omen != null) {
            RubinousOmen.propagate(level, pos, omen);
        }
        boolean rubinous = level.getBlockEntity(pos) instanceof GearboxBlockEntity omenBe && omenBe.isRubinous();

        // Apply player count multiplier first
        int totalBronzes = baseTotal * playerCount;
        int waveSize = baseWaveSize * playerCount;

        // Apply rubinous omen bonus to base total only (not multiplied)
        if (rubinous) {
            totalBronzes += baseTotal / 2;
        }

        state = state.setValue(CRANK_LEVEL, 0).setValue(LIT, true);
        level.setBlock(pos, state, 3);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS);

        net.minecraft.world.phys.Vec3 center = net.minecraft.world.phys.Vec3.atCenterOf(pos);
        for (Player player : nearbyPlayers) {
            if (player instanceof ServerPlayer serverPlayer
                    && !serverPlayer.isSpectator()
                    && !corundum.rubinated_nether.utils.RealmIsolation.isRealmed(serverPlayer)
                    && serverPlayer.distanceToSqr(center) <= WITNESS_RADIUS * WITNESS_RADIUS) {
                RNAdvancementAwards.award(serverPlayer, "witness", "witness");
                if (!state.getValue(NATURAL)) {
                    RNAdvancementAwards.award(serverPlayer, "summon_wave", "summon_wave");
                }
            }
        }

        if (level.getBlockEntity(pos) instanceof GearboxBlockEntity be) {
            be.startSpawning(totalBronzes, waveSize, waveDelaySecs * 20);
        }
    }

    public void finishCooldown(ServerLevel level, BlockState state, BlockPos pos) {
        state = state.setValue(COOLING_DOWN, false);
        if (!state.getValue(NATURAL) && level.random.nextFloat() < KEY_BREAK_CHANCE) {
            net.minecraft.world.phys.Vec3 center = net.minecraft.world.phys.Vec3.atCenterOf(pos);
            for (ServerPlayer serverPlayer : level.players()) {
                if (!serverPlayer.isSpectator()
                        && !corundum.rubinated_nether.utils.RealmIsolation.isRealmed(serverPlayer)
                        && serverPlayer.distanceToSqr(center) <= WITNESS_RADIUS * WITNESS_RADIUS) {
                    RNAdvancementAwards.award(serverPlayer, "key_break", "key_break");
                }
            }
            breakKey(level, state, pos);
            return;
        }
        if (state.getValue(POWERED) && !isPeaceful(level)) {
            fireLit(level, state, pos);
        } else {
            level.setBlock(pos, state, 3);
        }
    }

    private void breakKey(ServerLevel level, BlockState state, BlockPos pos) {
        level.setBlock(pos, state.setValue(BROKEN, true).setValue(LIT, false).setValue(CRANK_LEVEL, 0), 3);
        level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(RNItems.WINDING_KEY.get())),
                pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.15, 0.1, 0.15, 0.05);
    }

    private void repairKey(ServerLevel level, BlockState state, BlockPos pos, Player player, ItemStack stack) {
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        boolean powered = level.hasNeighborSignal(pos);
        state = state.setValue(BROKEN, false).setValue(POWERED, powered);
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (powered && !isPeaceful(level)) {
            fireLit(level, state, pos);
        } else {
            level.setBlock(pos, state, 3);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (state.getValue(BROKEN) && stack.is(RNItems.WINDING_KEY.get())) {
            if (level instanceof ServerLevel serverLevel) {
                repairKey(serverLevel, state, pos, player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(COOLING_DOWN)) {
            for (int i = 0; i < 4; i++) {
                double ox = (random.nextDouble() - 0.5) * 0.6;
                double oz = (random.nextDouble() - 0.5) * 0.6;
                level.addParticle(ParticleTypes.LARGE_SMOKE,
                        pos.getX() + 0.5 + ox, pos.getY() + 1.0, pos.getZ() + 0.5 + oz,
                        0.0, 0.03, 0.0);
            }
        } else if (state.getValue(LIT)) {
            switch (state.getValue(FACING)) {
                case NORTH, SOUTH -> {
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() - 0.2,
                            0.0, 0.02D, -0.01);
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 1.2,
                            0.0, 0.02D, 0.01);
                }
                case WEST, EAST -> {
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            pos.getX() - 0.2, pos.getY() + 0.5, pos.getZ() + 0.5,
                            -0.01, 0.02D, 0.0);
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            pos.getX() + 1.2, pos.getY() + 0.5, pos.getZ() + 0.5,
                            0.01, 0.02D, 0.0);
                }
            }
        }
        super.animateTick(state, level, pos, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (state.getValue(BROKEN)) {
            if (!level.isClientSide()) {
                level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, 0.3F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level instanceof ServerLevel serverLevel && isCrankable(state) && !isPeaceful(level)) {
            increaseCrankLevel(serverLevel, state, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private boolean isCrankable(BlockState state) {
        return !state.getValue(LIT) && !state.getValue(COOLING_DOWN) && !state.getValue(BROKEN);
    }

    public int getIdleTicks() {
        return BronzeWinderBlock.idleTicks(getAge());
    }

    public int getUnwindTicks() {
        return BronzeWinderBlock.unwindTicks(getAge());
    }

    private void increaseCrankLevel(ServerLevel level, BlockState state, BlockPos pos) {
        int next = Mth.clamp(state.getValue(CRANK_LEVEL) + 1, 0, MAX_CRANK);
        state = state.setValue(CRANK_LEVEL, next);
        level.setBlock(pos, state, 3);
        level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level.getBlockEntity(pos) instanceof GearboxBlockEntity be) {
            be.setLastInput(level.getGameTime());
        }
        if (next >= MAX_CRANK) {
            fireLit(level, state, pos);
        } else if (getUnwindTicks() > 0 && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, getIdleTicks());
        }
    }

    private void unwindCrank(ServerLevel level, BlockState state, BlockPos pos) {
        int unwindTicks = getUnwindTicks();
        if (unwindTicks <= 0) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof GearboxBlockEntity be) {
            long now = level.getGameTime();
            long lastInput = be.getLastInput();
            if (lastInput < 0 || lastInput > now) {
                lastInput = now;
                be.setLastInput(now);
            }
            long remaining = lastInput + getIdleTicks() - now;
            if (remaining > 0) {
                level.scheduleTick(pos, this, (int) remaining);
                return;
            }
        }
        int next = Mth.clamp(state.getValue(CRANK_LEVEL) - 1, 0, MAX_CRANK);
        level.setBlock(pos, state.setValue(CRANK_LEVEL, next), 3);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (next > 0) {
            level.scheduleTick(pos, this, unwindTicks);
        }
    }

    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        if (level instanceof ServerLevel serverlevel) {
            this.checkAndFlip(state, serverlevel, pos);
        }
    }

    public void checkAndFlip(BlockState state, ServerLevel level, BlockPos pos) {
        boolean flag = level.hasNeighborSignal(pos);
        if (flag != state.getValue(POWERED)) {
            if (flag && !state.getValue(LIT) && !state.getValue(COOLING_DOWN) && !state.getValue(BROKEN) && !isPeaceful(level)) {
                fireLit(level, state.setValue(POWERED, true), pos);
            } else {
                level.setBlock(pos, state.setValue(POWERED, flag), 3);
            }
        }
    }

    public static boolean noViewBlocking(BlockState _1, BlockGetter _2, BlockPos _3) {
        return false;
    }
}