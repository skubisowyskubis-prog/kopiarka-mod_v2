package pl.kopiarka;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public class ChestScreen extends Screen {
    ChestScreen() { super(Text.literal("Skrzynia")); }
    public boolean shouldPause() { return false; }
    int left() { return width / 2 - 81; }
    int top() { return height / 2 - 27; }

    public void render(DrawContext c, int mx, int my, float d) {
        super.render(c, mx, my, d);
        c.drawTextWithShadow(textRenderer, title, left(), top() - 12, 0xFFFFFF);
        ItemStack hover = ItemStack.EMPTY;
        for (int i = 0; i < 27; i++) {
            int x = left() + i % 9 * 18, y = top() + i / 9 * 18;
            c.fill(x, y, x + 17, y + 17, 0xFF8B8B8B);
            if (i >= Kopiarka.chest.size()) continue;
            ItemStack s = Kopiarka.chest.get(i);
            c.drawItem(s, x, y);
            c.drawStackOverlay(textRenderer, s, x, y);
            if (mx >= x && mx < x + 18 && my >= y && my < y + 18) hover = s;
        }
        if (!hover.isEmpty()) c.drawItemTooltip(textRenderer, hover, mx, my);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int col = (int) Math.floor((mx - left()) / 18), row = (int) Math.floor((my - top()) / 18);
        int i = row * 9 + col;
        if (col < 0 || col > 8 || row < 0 || i >= Kopiarka.chest.size()) return false;
        if (Kopiarka.give(Kopiarka.chest.get(i))) Kopiarka.chest.remove(i);
        return true;
    }
}
