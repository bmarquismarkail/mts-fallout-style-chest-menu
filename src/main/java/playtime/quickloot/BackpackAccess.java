package playtime.quickloot;

import com.tiviacz.travelersbackpack.blockentity.BackpackBlockEntity;
import com.tiviacz.travelersbackpack.blocks.TravelersBackpackBlock;
import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;

final class BackpackAccess {
    static boolean supports(Block block) {
        return block instanceof TravelersBackpackBlock;
    }

    static ContainerAccess.Target target(ServerPlayer player, BlockEntity entity, BlockHitResult hit) {
        if (!(entity instanceof BackpackBlockEntity backpack) || backpack.canOpenSettings(player)) return null;
        var wrapper = backpack.getWrapper();
        if (wrapper == BackpackWrapper.DUMMY || !wrapper.getPlayersUsing().isEmpty()) return null;
        // The automation capability does not expose settings or active menu users.
        var storage = player.serverLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                hit.getBlockPos(), hit.getDirection());
        if (storage == null || storage.getSlots() == 0) return null;
        var slots = new ContainerAccess.Storage(storage, storage.getSlots(),
                index -> storage.extractItem(index, Integer.MAX_VALUE, true),
                null, index -> move(player, storage, index));
        return new ContainerAccess.Target(hit, slots, backpack, backpack.getDisplayName().getString(), false, null);
    }

    private static void move(ServerPlayer player, IItemHandler storage, int slot) {
        var available = storage.extractItem(slot, Integer.MAX_VALUE, true);
        if (available.isEmpty()) return;
        var destination = new PlayerMainInvWrapper(player.getInventory());
        var excess = ItemHandlerHelper.insertItemStacked(destination, available.copy(), true);
        int count = available.getCount() - excess.getCount();
        if (count <= 0) return;

        // Only credit items actually returned by the capability.
        var extracted = storage.extractItem(slot, count, false);
        if (extracted.isEmpty()) return;
        var remainder = ItemHandlerHelper.insertItemStacked(destination, extracted, false);
        if (!remainder.isEmpty()) {
            // A mod may have changed capacity between simulation and commit.
            remainder = storage.insertItem(slot, remainder, false);
            if (!remainder.isEmpty()) player.drop(remainder, false);
        }
    }
}
