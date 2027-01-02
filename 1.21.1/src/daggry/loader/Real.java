package daggry.loader;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

class Real extends Block implements Body.Made, Fallable {
    private final Body body;

    Real(Properties properties) {
        super(properties);
        body = Body.making;
    }

    @Override
    public Body body() {
        return body == null ? Body.making : body;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public MapCodec codec() {
        return null;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> to) {
        super.createBlockStateDefinition(to);
        if (body().states != null) to.add(body().states);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos at, Player player, BlockHitResult hit) {
        if (!Spots.used(state, level, at, player)) return super.useWithoutItem(state, level, at, player, hit);
        BlockState now = level.getBlockState(at);
        InteractionResult normal = now.getBlock() == this ? super.useWithoutItem(now, level, at, player, hit) : InteractionResult.PASS;
        return normal == InteractionResult.PASS ? InteractionResult.sidedSuccess(level.isClientSide()) : normal;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos at, BlockState state, Player by) {
        Spots.mining(state, level, at, by);
        return super.playerWillDestroy(level, at, state, by);
    }

    @Override
    public void onBrokenAfterFall(Level level, BlockPos at, FallingBlockEntity what) {
        Spots.broke(level, at, what.getBlockState());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos at) {
        return body().block.has("falls") || super.canSurvive(state, level, at);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState next, LevelAccessor level, BlockPos at, BlockPos from) {
        return body().shape.equals("torch") && !canSurvive(state, level, at) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(state, side, next, level, at, from);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos at, CollisionContext who) {
        return body().ghost ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getCollisionShape(state, level, at, who);
    }

    @Override
    public void stepOn(Level level, BlockPos at, BlockState state, Entity who) {
        super.stepOn(level, at, state, who);
        Spots.touched(state, level, at, who, true);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos at, Entity who) {
        super.entityInside(state, level, at, who);
        Spots.touched(state, level, at, who, false);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos at, Block by, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, at, by, from, moved);
        Spots.around(state, level, at);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos at, RandomSource random) {
        super.tick(state, level, at, random);
        Spots.fall(state, level, at);
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return body().block.powers() || super.isSignalSource(state);
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos at, Direction to) {
        return body().block.powers() ? body().block.power(Body.state(state)) : super.getSignal(state, level, at, to);
    }

    @Override
    public float getFriction() {
        return body().block.get("slippery") != null ? Body.ICE : super.getFriction();
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos at, Entity who, float distance) {
        if (!body().block.has("bouncy") || who.isSuppressingBounce()) super.fallOn(level, state, at, who, distance);
        else who.causeFallDamage(distance, 0, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity who) {
        Vec3 speed = who.getDeltaMovement();
        if (!body().block.has("bouncy") || who.isSuppressingBounce() || speed.y >= 0) super.updateEntityAfterFallOn(level, who);
        else who.setDeltaMovement(speed.x, speed.y * (who instanceof LivingEntity ? -1 : -0.8), speed.z);
    }

    @Override
    public float getExplosionResistance() {
        return explosionResistance;
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState next, Direction side) {
        return Body.hides(state, next, side) || super.skipRendering(state, next, side);
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos at, CollisionContext who) {
        return body().clear ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getVisualShape(state, level, at, who);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos at) {
        return body().clear ? 1 : super.getShadeBrightness(state, level, at);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos at) {
        return body().clear && state.getFluidState().isEmpty() || super.propagatesSkylightDown(state, level, at);
    }
}
