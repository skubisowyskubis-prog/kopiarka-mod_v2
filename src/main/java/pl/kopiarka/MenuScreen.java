package pl.kopiarka;

import static pl.kopiarka.Kopiarka.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    static final int W = 260, ROW = 17;
    static final String[] NAMES = {"Postaw / przenieś maszynę", "Usuń maszynę", "Czas kopiowania",
        "Licznik na ekranie", "Powiadomienia", "Zielony obrys maszyny", "Pasek i napisy nad maszyną",
        "Kopie trafiają do", "Zeruj licznik po wyjściu", "Ceny itemów", "Wyzeruj licznik", "Wyczyść kopie"};

    MenuScreen() { super(Text.literal("Kopiarka")); }
    int left() { return (width - W) / 2; }
    int top() { return (height - ROW * NAMES.length - 30) / 2; }
    public boolean shouldPause() { return false; }
    public void renderBackground(DrawContext c, int x, int y, float d) {}

    static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 3, y, x + w - 3, y + h, color);
        c.fill(x + 1, y + 1, x + 3, y + h - 1, color);
        c.fill(x + w - 3, y + 1, x + w - 1, y + h - 1, color);
        c.fill(x, y + 3, x + 1, y + h - 3, color);
        c.fill(x + w - 1, y + 3, x + w, y + h - 3, color);
    }

    public void render(DrawContext c, int mx, int my, float d) {
        int x = left(), y = top();
        round(c, x, y, W, ROW * NAMES.length + 30, 0xF2161618);
        c.drawCenteredTextWithShadow(textRenderer, "§lKopiarka", width / 2, y + 9, 0xFFFFFF);
        for (int i = 0; i < NAMES.length; i++) {
            int ry = y + 26 + i * ROW;
            if (mx > x && mx < x + W && my >= ry && my < ry + ROW) round(c, x + 6, ry, W - 12, ROW, 0xFF2A2A2D);
            c.drawText(textRenderer, NAMES[i], x + 14, ry + 5, 0xFFFFFF, false);
            Boolean on = switch (i) { case 3 -> hud; case 4 -> notify; case 5 -> outline; case 6 -> bar; case 8 -> resetOnLeave; default -> null; };
            if (on != null) {
                round(c, x + W - 40, ry + 2, 26, 13, on ? 0xFF34C759 : 0xFF48484A);
                round(c, x + W - (on ? 26 : 39), ry + 3, 11, 11, 0xFFFFFFFF);
                continue;
            }
            String v = switch (i) { case 0 -> "postaw"; case 1 -> "usuń"; case 2 -> "-  " + seconds + " s  +";
                case 7 -> toChest ? "skrzyni" : "ekwipunku"; case 9 -> "otwórz"; case 10 -> money + " $";
                default -> "" + (chest.size() + ghosts.size()); };
            c.drawText(textRenderer, v, x + W - 14 - textRenderer.getWidth(v), ry + 5, 0x8E8E93, false);
        }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int i = (int) Math.floor((my - top() - 26) / ROW);
        if (mx < left() || mx > left() + W || i < 0 || i >= NAMES.length) return false;
        switch (i) {
            case 0 -> { place(); close(); }
            case 1 -> Kopiarka.remove();
            case 2 -> {
                String v = "-  " + seconds + " s  +";
                boolean minus = mx < left() + W - 14 - textRenderer.getWidth(v) / 2.0;
                if (ticks < 0) seconds = Math.max(1, Math.min(60, seconds + (minus ? -1 : 1)));
            }
            case 3 -> hud = !hud;
            case 4 -> notify = !notify;
            case 5 -> outline = !outline;
            case 6 -> bar = !bar;
            case 7 -> toChest = !toChest;
            case 8 -> resetOnLeave = !resetOnLeave;
            case 9 -> client.setScreen(new PriceScreen());
            case 10 -> money = 0;
            case 11 -> {
                chest.clear();
                ghosts.keySet().forEach(s -> client.player.getInventory().removeStack(s));
                ghosts.clear();
            }
        }
        return true;
    }
}
