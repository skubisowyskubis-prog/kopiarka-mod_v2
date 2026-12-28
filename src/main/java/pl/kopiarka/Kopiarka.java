package pl.kopiarka;

import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.block.*;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import org.lwjgl.glfw.GLFW;

public class Kopiarka implements ClientModInitializer {
    static int seconds = 9, money = 0, ticks = -1;
    static boolean hud = true, notify = true, outline = true, bar = true, resetOnLeave = true, toChest = true;
    static ItemStack input = ItemStack.EMPTY;
    static final List<ItemStack> chest = new ArrayList<>();
    static final Map<Integer, ItemStack> ghosts = new HashMap<>();
    static final Map<String, Integer> prices = new HashMap<>();
    static BlockPos shulker, hopper, box, lever;
    static final Map<BlockPos, BlockState> fake = new LinkedHashMap<>(), old = new HashMap<>();
    static final MinecraftClient mc = MinecraftClient.getInstance();

    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("Kopiarka", GLFW.GLFW_KEY_K, "Kopiarka"));
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (key.wasPressed()) c.setScreen(new MenuScreen());
            if (c.player != null && c.world != null) tick();
        });
        // FAIL = klikniecie nie jest wysylane na serwer
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> {
            if (!w.isClient) return ActionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            if (fake.containsKey(pos)) {
                if (hand == net.minecraft.util.Hand.MAIN_HAND) click(pos);
                return ActionResult.FAIL;
            }
            return ghosts.containsKey(slot(hand)) ? ActionResult.FAIL : ActionResult.PASS;
        });
        UseItemCallback.EVENT.register((p, w, hand) ->
            w.isClient && ghosts.containsKey(slot(hand)) ? ActionResult.FAIL : ActionResult.PASS);
        AttackBlockCallback.EVENT.register((p, w, hand, pos, dir) ->
            w.isClient && fake.containsKey(pos) ? ActionResult.FAIL : ActionResult.PASS);
        AttackEntityCallback.EVENT.register((p, w, hand, e, hit) ->
            w.isClient && ghosts.containsKey(slot(hand)) ? ActionResult.FAIL : ActionResult.PASS);
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            fake.clear(); old.clear(); ghosts.clear(); chest.clear(); input = ItemStack.EMPTY; ticks = -1;
            if (resetOnLeave) money = 0;
        });
        HudRenderCallback.EVENT.register((ctx, t) -> {
            if (hud && !mc.options.hudHidden)
                ctx.drawTextWithShadow(mc.textRenderer, "Skopiowane: " + money + " $", 6, 6, 0x55FF55);
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Kopiarka::render);
    }

    static int slot(net.minecraft.util.Hand hand) {
        return hand == net.minecraft.util.Hand.MAIN_HAND ? mc.player.getInventory().selectedSlot : 40;
    }

    static void msg(String s) {
        if (notify && mc.player != null) mc.player.sendMessage(Text.literal("§a[Kopiarka] §f" + s), true);
    }

    static void place() {
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || mc.world.getBlockState(hit.getBlockPos()).isAir()) {
            msg("Spójrz na ziemię"); return;
        }
        BlockPos base = hit.getBlockPos().up();
        Direction front = mc.player.getHorizontalFacing().getOpposite();
        Direction right = front.rotateYCounterclockwise();
        BlockPos h = base, c = base.offset(right), s = base.up(), l = base.offset(front);
        remove();
        for (BlockPos p : List.of(h, c, s, l))
            if (!mc.world.getBlockState(p).isReplaceable()) { msg("Za mało miejsca"); return; }
        hopper = h; box = c; shulker = s; lever = l;
        fake.put(h, Blocks.HOPPER.getDefaultState().with(HopperBlock.FACING, right));
        fake.put(c, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, front));
        fake.put(s, Blocks.SHULKER_BOX.getDefaultState());
        fake.put(l, Blocks.LEVER.getDefaultState().with(LeverBlock.FACE, BlockFace.WALL).with(LeverBlock.FACING, front));
        fake.keySet().forEach(p -> old.put(p, mc.world.getBlockState(p)));
    }

    static void remove() {
        if (mc.world != null) old.forEach((p, s) -> mc.world.setBlockState(p, s, 18));
        fake.clear(); old.clear(); ticks = -1;
    }

    static void click(BlockPos pos) {
        if (pos.equals(shulker)) {
            int sel = mc.player.getInventory().selectedSlot;
            if (ghosts.containsKey(sel)) { msg("Kopii nie można kopiować"); return; }
            input = mc.player.getMainHandStack().copy();
            msg(input.isEmpty() ? "Shulker pusty" : "Włożono: " + input.getName().getString());
        } else if (pos.equals(lever)) {
            if (input.isEmpty()) { msg("Najpierw włóż item do shulkera"); return; }
            if (ticks >= 0) return;
            fake.computeIfPresent(lever, (p, s) -> s.with(LeverBlock.POWERED, true));
            ticks = seconds * 20;
            mc.player.playSound(SoundEvents.BLOCK_LEVER_CLICK, 1, 0.6f);
        } else if (pos.equals(box)) mc.setScreen(new ChestScreen());
    }

    static boolean give(ItemStack stack) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++)
            if (inv.getStack(i).isEmpty() && !ghosts.containsKey(i)) { ghosts.put(i, stack); inv.setStack(i, stack); return true; }
        msg("Brak miejsca w ekwipunku");
        return false;
    }

    static void tick() {
        fake.forEach((p, s) -> { if (mc.world.getBlockState(p) != s) mc.world.setBlockState(p, s, 18); });
        var inv = mc.player.getInventory();
        // serwer czysci sloty, wiec przywracamy; prawdziwy item ma pierwszenstwo
        ghosts.entrySet().removeIf(e -> {
            ItemStack now = inv.getStack(e.getKey());
            if (now.isEmpty()) inv.setStack(e.getKey(), e.getValue());
            return !now.isEmpty() && now != e.getValue();
        });
        if (ticks < 0 || --ticks >= 0) return;
        fake.computeIfPresent(lever, (p, s) -> s.with(LeverBlock.POWERED, false));
        ItemStack copy = input.copy();
        if (toChest ? chest.size() >= 27 : !give(copy)) { msg("Brak miejsca"); return; }
        if (toChest) chest.add(copy);
        money += prices.getOrDefault(copy.getName().getString(), 0) * copy.getCount();
        msg("Skopiowano: " + copy.getName().getString());
    }

    static void render(WorldRenderContext ctx) {
        if (fake.isEmpty()) return;
        MatrixStack m = ctx.matrixStack();
        var cam = ctx.camera().getPos();
        if (outline) {
            VertexConsumer v = ctx.consumers().getBuffer(RenderLayer.getLines());
            for (BlockPos p : List.of(shulker, hopper, box))
                VertexRendering.drawBox(m, v, new Box(p).offset(-cam.x, -cam.y, -cam.z), 0.2f, 1, 0.3f, 1);
        }
        if (!bar) return;
        String line = "§aKopiarka";
        if (ticks >= 0) {
            int done = 20 - ticks * 20 / (seconds * 20);
            line = "§a" + "|".repeat(done) + "§7" + "|".repeat(20 - done) + " §f" + (ticks / 20 + 1) + " s";
        }
        m.push();
        m.translate(shulker.getX() + 0.5 - cam.x, shulker.getY() + 1.5 - cam.y, shulker.getZ() + 0.5 - cam.z);
        m.multiply(ctx.camera().getRotation());
        m.scale(0.025f, -0.025f, 0.025f);
        mc.textRenderer.draw(line, -mc.textRenderer.getWidth(line) / 2f, 0, 0xFFFFFFFF, false,
            m.peek().getPositionMatrix(), ctx.consumers(), TextRenderer.TextLayerType.SEE_THROUGH, 0x60000000, 0xF000F0);
        m.pop();
    }
}
