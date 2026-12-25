package playtime.quickloot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;

final class LootrAccess {
    static ContainerAccess.Target target(ServerPlayer player, BlockPos position, BlockState state, BlockHitResult hit) {
        var level = player.serverLevel();
        if (state.getBlock() instanceof ChestBlock && ChestBlock.isChestBlockedAt(level, position)) return null;
        var provider = ILootrInfoProvider.of(position, level);
        if (provider == null || !provider.canPlayerOpen(player)
                || (provider.canDecay() && LootrAPI.isDecayed(provider))) return null;

        // Fetch only an existing inventory through Lootr's player/team lookup.
        // Its normal open path creates loot, records the opener, and handles refresh.
        var data = LootrAPI.getData(provider);
        var inventory = data == null || (provider.canRefresh() && LootrAPI.isRefreshed(provider))
                ? null : data.getInventory(player);
        return new ContainerAccess.Target(hit, ContainerAccess.Storage.of(inventory), inventory, provider.getInfoDisplayName().getString(),
                inventory == null, () -> LootrAPI.INSTANCE.handleProviderOpen(provider, player, null, true));
    }
}
