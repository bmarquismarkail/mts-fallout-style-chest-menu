package playtime.quickloot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.LockCode;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;

final class ContainerAccess {
    record Row(int slot, ItemStack stack) {}
    record Preview(String name, boolean sealed, List<Row> rows) {}
    interface SlotCheck {
        boolean matches(Slot slot, int index);
    }

    record Storage(Object identity, int size, IntFunction<ItemStack> stack, SlotCheck slotCheck, IntConsumer directMove) {
        static Storage of(Container container) {
            return container == null ? null : new Storage(container, container.getContainerSize(), container::getItem,
                    (slot, index) -> slot.getSlotIndex() == index
                            && (slot.container == container || container instanceof net.minecraft.world.CompoundContainer), null);
        }
    }

    record Target(BlockHitResult hit, Storage inventory, MenuProvider provider, String name,
                  boolean sealed, Runnable lootrOpen) {}

    static boolean supported(Block block) {
        return block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST || block == Blocks.BARREL
                || block instanceof ShulkerBoxBlock || isQuarkChest(block) || isLootr(block) || isBackpack(block);
    }

    private static boolean isQuarkChest(Block block) {
        return block instanceof ChestBlock && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("quark");
    }

    private static boolean isBackpack(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("travelersbackpack")
                && BackpackAccess.supports(block);
    }

    private static boolean isLootr(Block block) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        if (isQuarkChest(block)) {
            return id.getPath().startsWith("lootr_") || id.getPath().startsWith("trapped_lootr_");
        }
        if (!id.getNamespace().equals("lootr")) return false;
        return switch (id.getPath()) {
            case "lootr_chest", "lootr_trapped_chest", "lootr_barrel" -> true;
            default -> false;
        };
    }

    static Preview preview(ServerPlayer player, BlockPos position) {
        Target target = target(player, position);
        if (target == null) return null;
        List<Row> rows = new ArrayList<>();
        if (!target.sealed()) {
            for (int slot = 0; slot < target.inventory().size(); slot++) {
                ItemStack stack = target.inventory().stack().apply(slot);
                if (!stack.isEmpty()) rows.add(new Row(slot, stack.copy()));
            }
        }
        return new Preview(target.name(), target.sealed(), List.copyOf(rows));
    }

    static void take(ServerPlayer player, BlockPos position, Preview shown, Row selection, boolean all) {
        Target target = target(player, position);
        if (target == null || target.sealed() != shown.sealed()) return;
        var event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, position, target.hit());
        if (event.isCanceled() || event.getUseBlock() == TriState.FALSE) return;
        target = target(player, position);
        if (target == null || target.sealed() != shown.sealed()) return;
        if (!target.sealed() && !all && (selection == null || selection.slot() >= target.inventory().size()
                || !ItemStack.matches(selection.stack(), target.inventory().stack().apply(selection.slot())))) return;
        if (target.lootrOpen() != null) {
            var inventory = target.inventory() == null ? null : target.inventory().identity();
            target.lootrOpen().run();
            target = target(player, position);
            if (target == null || shown.sealed() || target.inventory() == null || target.inventory().identity() != inventory) return;
        }
        if (target.inventory() != null && target.inventory().directMove() != null) {
            if (all) {
                for (int slot = 0; slot < target.inventory().size(); slot++) {
                    target.inventory().directMove().accept(slot);
                }
            } else {
                target.inventory().directMove().accept(selection.slot());
            }
            player.inventoryMenu.broadcastChanges();
            return;
        }
        var menu = target.provider().createMenu(player.inventoryMenu.containerId, player.getInventory(), player);
        if (menu == null) return;
        try {
            if (shown.sealed()) return;
            if (all) {
                for (int slot = 0; slot < target.inventory().size(); slot++) {
                    move(player, target.inventory(), menu, slot);
                }
            } else {
                move(player, target.inventory(), menu, selection.slot());
            }
        } finally {
            menu.removed(player);
            player.inventoryMenu.broadcastChanges();
        }
    }

    private static void move(ServerPlayer player, Storage inventory, AbstractContainerMenu menu, int index) {
        if (index >= menu.slots.size()) return;
        Slot slot = menu.getSlot(index);
        if (inventory.slotCheck().matches(slot, index) && slot.hasItem() && slot.mayPickup(player)) {
            menu.quickMoveStack(player, index);
        }
    }

    private static Target target(ServerPlayer player, BlockPos position) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return null;
        var level = player.serverLevel();
        if (!level.hasChunkAt(position) || !player.mayInteract(level, position)) return null;
        if (!(player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(position)) return null;
        var state = level.getBlockState(position);
        var block = state.getBlock();
        if (!supported(block)) return null;
        var entity = level.getBlockEntity(position);
        if (isBackpack(block)) return BackpackAccess.target(player, entity, hit);
        if (!(entity instanceof BaseContainerBlockEntity first) || locked(first, player)) return null;
        if (isLootr(block)) return LootrAccess.target(player, position, state, hit);
        if (first instanceof ShulkerBoxBlockEntity shulker
                && shulker.getAnimationStatus() == ShulkerBoxBlockEntity.AnimationStatus.CLOSED
                && !level.noCollision(Shulker.getProgressDeltaAabb(1.0F, state.getValue(ShulkerBoxBlock.FACING), 0, 0.5F)
                        .move(position).deflate(1.0E-6))) return null;
        Container inventory = first;
        boolean sealed = hasLootTable(first);
        if (block instanceof ChestBlock chest) {
            inventory = ChestBlock.getContainer(chest, state, level, position, false);
            if (inventory == null) return null;
            if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = position.relative(ChestBlock.getConnectedDirection(state));
                if (!player.mayInteract(level, other)
                        || !(level.getBlockEntity(other) instanceof BaseContainerBlockEntity second)
                        || locked(second, player)) return null;
                sealed |= hasLootTable(second);
            }
        }
        MenuProvider provider = state.getMenuProvider(level, position);
        return provider == null ? null : new Target(hit, Storage.of(inventory), provider, provider.getDisplayName().getString(), sealed, null);
    }

    private static boolean hasLootTable(BaseContainerBlockEntity container) {
        return container instanceof RandomizableContainer random && random.getLootTable() != null;
    }

    private static boolean locked(BaseContainerBlockEntity container, ServerPlayer player) {
        return !container.saveCustomOnly(player.registryAccess()).getString(LockCode.TAG_LOCK).isEmpty();
    }
}
