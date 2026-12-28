package pl.kopiarka;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.text.Text;

public class PriceScreen extends Screen {
    PriceScreen() { super(Text.literal("Ceny itemów")); }
    String item() { return client.player.getMainHandStack().getName().getString(); }

    protected void init() {
        TextFieldWidget f = new TextFieldWidget(textRenderer, width / 2 - 60, height / 2, 120, 18, Text.literal("Cena"));
        f.setTextPredicate(s -> s.matches("\\d{0,6}"));
        f.setText("" + Kopiarka.prices.getOrDefault(item(), 0));
        addDrawableChild(f);
        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz"), b -> {
            Kopiarka.prices.put(item(), f.getText().isEmpty() ? 0 : Integer.parseInt(f.getText()));
            client.setScreen(new MenuScreen());
        }).dimensions(width / 2 - 60, height / 2 + 24, 120, 20).build());
    }

    public void render(DrawContext c, int mx, int my, float d) {
        super.render(c, mx, my, d);
        c.drawCenteredTextWithShadow(textRenderer, "Cena za 1 szt.: " + item(), width / 2, height / 2 - 16, 0xFFFFFF);
    }
}
