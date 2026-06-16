package com.gregarious.core.item;

import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.block.SpreadingBlock;
import com.gregarious.core.blockentity.ColonyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DebugToolItem extends Item {
    public DebugToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            BlockPos clickedPos = context.getClickedPos();
            BlockState clickedState = level.getBlockState(clickedPos);
            Player player = context.getPlayer();

            if (player != null) {
                if (clickedState.getBlock() instanceof ColonyBlock || clickedState.getBlock() instanceof SpreadingBlock) {
                    ColonyBlockEntity colonyBE = findParentColony(level, clickedPos);
                    if (colonyBE != null) {
                        int fuel = colonyBE.getFuelTicks();
                        int size = colonyBE.getNetworkSize();
                        int max = colonyBE.getMaxBlocks();
                        BlockPos colonyPos = colonyBE.getBlockPos();

                        player.sendSystemMessage(
                                Component.literal("§6--- Colony Stats ---"));
                        player.sendSystemMessage(Component.literal("§eColony Position: §f" + colonyPos.getX() + ", " + colonyPos.getY() + ", " + colonyPos.getZ()));
                        player.sendSystemMessage(Component.literal("§eStatus: §f" + (fuel > 0 ? "§aActive" : "§cInactive (No Fuel)")));
                        player.sendSystemMessage(Component.literal("§eFuel Remaining: §f" + fuel + " ticks (" + (fuel / 20) + "s)"));
                        player.sendSystemMessage(Component.literal("§eNetwork Size: §f" + size + " / " + max + " blocks"));
                        player.sendSystemMessage(
                                Component.literal("§6--------------------"));
                        return InteractionResult.SUCCESS;
                    } else {
                        player.sendSystemMessage(Component.literal("§cThis block is not connected to any colony."));
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private ColonyBlockEntity findParentColony(Level level, BlockPos pos) {
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        java.util.Queue<BlockPos> queue = new java.util.LinkedList<>();
        queue.add(pos);
        visited.add(pos);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            BlockState state = level.getBlockState(current);
            if (state.getBlock() instanceof ColonyBlock) {
                BlockEntity be = level.getBlockEntity(current);
                if (be instanceof ColonyBlockEntity colonyBE) {
                    return colonyBE;
                }
            }
            if (state.getBlock() instanceof SpreadingBlock || state.getBlock() instanceof ColonyBlock) {
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    BlockPos neighbor = current.relative(dir);
                    if (!visited.contains(neighbor)) {
                        visited.add(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }
        return null;
    }
}
