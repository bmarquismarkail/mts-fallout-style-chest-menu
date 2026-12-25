package playtime.quickloot;

import java.util.Objects;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "playtime_quickloot", value = Dist.CLIENT)
public final class LootOverlay {
    private static final String CATEGORY = "key.categories.playtime_quickloot";
    private static final KeyMapping TAKE = new KeyMapping("key.playtime_quickloot.take", GLFW.GLFW_KEY_F9, CATEGORY);
    private static final KeyMapping ALL = new KeyMapping("key.playtime_quickloot.all", GLFW.GLFW_KEY_F10, CATEGORY);
    private static final int VISIBLE_ROWS = 5;
    private static final int ROW_HEIGHT = 19;
    private static BlockPos focus;
    private static ContainerAccess.Preview preview;
    private static boolean waiting;
    private static int ticks;
    private static int selected;
    private static int generation;

    @EventBusSubscriber(modid = "playtime_quickloot", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Bindings {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(TAKE);
            event.register(ALL);
        }
    }

    private static BlockPos focus(Minecraft game) {
        if (game.screen != null || game.options.hideGui || game.player == null
                || game.player.isSpectator() || game.getSingleplayerServer() == null
                || !(game.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        var block = game.level.getBlockState(hit.getBlockPos()).getBlock();
        return ContainerAccess.supported(block) ? hit.getBlockPos() : null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        BlockPos position = focus(game);
        boolean changed = !Objects.equals(position, focus);
        if (changed) {
            focus = position;
            preview = null;
            selected = 0;
            generation++;
        }
        boolean take = TAKE.consumeClick();
        boolean all = ALL.consumeClick();
        while (TAKE.consumeClick()) {}
        while (ALL.consumeClick()) {}
        if (position == null || waiting) return;
        boolean requested = (take || all) && preview != null;
        if (!requested && !changed && ++ticks < 4) return;
        ticks = 0;
        var server = game.getSingleplayerServer();
        var uuid = game.player.getUUID();
        var dimension = game.level.dimension();
        var shown = preview;
        var row = shown == null || shown.rows().isEmpty() ? null : shown.rows().get(selected);
        int ticket = generation;
        waiting = true;
        server.execute(() -> {
            ContainerAccess.Preview result = null;
            try {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player != null && player.level().dimension().equals(dimension)) {
                    if (requested) ContainerAccess.take(player, position, shown, row, all);
                    result = ContainerAccess.preview(player, position);
                }
            } finally {
                var next = result;
                game.execute(() -> {
                    waiting = false;
                    if (ticket != generation || game.getSingleplayerServer() != server) return;
                    preview = next;
                    selected = next == null ? 0 : Math.min(selected, Math.max(0, next.rows().size() - 1));
                });
            }
        });
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (preview == null || preview.rows().isEmpty() || Screen.hasAltDown()
                || !Objects.equals(focus, focus(Minecraft.getInstance())) || event.getScrollDeltaY() == 0) return;
        selected = Math.floorMod(selected + (event.getScrollDeltaY() > 0 ? -1 : 1), preview.rows().size());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (preview == null || !Objects.equals(focus, focus(game))) return;
        var graphics = event.getGuiGraphics();
        int width = Math.min(175, graphics.guiWidth() / 2 - 25);
        if (width < 90) return;
        int start = Math.max(0, selected - VISIBLE_ROWS + 1);
        int end = Math.min(preview.rows().size(), start + VISIBLE_ROWS);
        int height = 38 + ROW_HEIGHT * Math.max(1, end - start);
        int x = graphics.guiWidth() / 2 + 19;
        int y = Math.max(8, graphics.guiHeight() / 2 - height / 2);
        graphics.fill(x, y, x + width, y + height, 0xE6172028);
        graphics.fill(x, y, x + 2, y + height, 0xFF66D5C0);
        graphics.drawString(game.font, game.font.plainSubstrByWidth(preview.name(), width - 16),
                x + 8, y + 7, 0xFFCAFAED);
        if (preview.sealed() || preview.rows().isEmpty()) {
            String status = preview.sealed() ? "Press " + TAKE.getTranslatedKeyMessage().getString() + " to reveal loot" : "Empty";
            graphics.drawString(game.font, status, x + 8, y + 22, 0xFFCCD4DB);
        }
        int line = y + 20;
        for (int i = start; i < end; i++, line += ROW_HEIGHT) {
            var stack = preview.rows().get(i).stack();
            if (i == selected) graphics.fill(x + 4, line, x + width - 4, line + 18, 0xFF304B55);
            graphics.renderItem(stack, x + 7, line + 1);
            String quantity = Integer.toString(stack.getCount());
            int quantityWidth = game.font.width(quantity);
            String label = game.font.plainSubstrByWidth(stack.getHoverName().getString(), width - 40 - quantityWidth);
            graphics.drawString(game.font, label, x + 27, line + 5, 0xFFF2F6F8);
            graphics.drawString(game.font, quantity, x + width - 8 - quantityWidth, line + 5, 0xFFCAFAED);
        }
        if (!preview.rows().isEmpty()) {
            String controls = TAKE.getTranslatedKeyMessage().getString() + " Take  "
                    + ALL.getTranslatedKeyMessage().getString() + " All";
            graphics.drawString(game.font, game.font.plainSubstrByWidth(controls, width - 12),
                    x + 8, y + height - 13, 0xFFAAC4CC);
        }
    }
}
