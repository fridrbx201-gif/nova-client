package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ThemeScreen extends Screen {
    private static final int CUSTOM = 5;
    private final Screen parent;

    ThemeScreen(Screen parent) {
        super(Component.literal("Theme Editor"));
        this.parent = parent;
    }

    private void accent(int shift, int v) {
        Data d = Data.INSTANCE;
        d.accent = d.accent & ~(0xFF << shift) | v << shift | 0xFF000000;
        Nova.COLORS[CUSTOM] = Tools.BASE[CUSTOM] = d.accent;
        Nova.color = d.color = CUSTOM;
    }

    private void background(int shift, int v) {
        Data d = Data.INSTANCE;
        d.background = d.background & ~(0xFF << shift) | v << shift;
    }

    @Override
    protected void init() {
        Data d = Data.INSTANCE;
        int left = width / 2 - 155, right = width / 2 + 5;
        String[] names = {"красный", "зелёный", "синий"};
        for (int i = 0; i < 3; i++) {
            int shift = 16 - i * 8;
            addRenderableWidget(new Slider(left, 50 + i * 24, 150, "Акцент " + names[i], 0, 255, d.accent >> shift & 255, v -> accent(shift, v)));
            addRenderableWidget(new Slider(right, 50 + i * 24, 150, "Фон " + names[i], 0, 255, d.background >> shift & 255, v -> background(shift, v)));
        }
        addRenderableWidget(new Slider(left, 122, 310, "Прозрачность фона", 80, 255, d.background >>> 24, v -> background(24, v)));
        addRenderableWidget(Button.builder(Component.literal("Готовый цвет"), b -> {
            Nova.color = d.color = (Nova.color + 1) % Nova.COLORS.length;
        }).bounds(left, 150, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Сбросить фон"), b -> {
            d.background = 0xF01B1A20;
            rebuildWidgets();
        }).bounds(right, 150, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose()).bounds(left, 176, 310, 20).build());
    }

    @Override
    public void onClose() {
        Data.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(width / 2 - 165, 20, width / 2 + 165, 204, Data.INSTANCE.background);
        g.drawCenteredString(font, title, width / 2, 30, Nova.COLORS[Nova.color]);
        super.render(g, mx, my, delta);
    }
}
