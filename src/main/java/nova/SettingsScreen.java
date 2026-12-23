package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    private final Screen parent;

    SettingsScreen(Screen parent) {
        super(Component.literal("Настройки функций"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Data d = Data.INSTANCE;
        int x = width / 2 - 110;
        addRenderableWidget(new Slider(x, 36, 220, "Прицел: форма", 0, 3, d.crossShape, v -> d.crossShape = v));
        addRenderableWidget(new Slider(x, 60, 220, "Прицел: размер", 2, 9, d.crossSize, v -> d.crossSize = v));
        addRenderableWidget(new Slider(x, 84, 220, "Миникарта: блоков на точку", 1, 4, d.mapStep, v -> d.mapStep = v));
        addRenderableWidget(new Slider(x, 108, 220, "Item Finder: радиус", 8, 64, d.itemRadius, v -> d.itemRadius = v));
        addRenderableWidget(new Slider(x, 132, 220, "Частицы убийства", 10, 150, d.killParticles, v -> d.killParticles = v));
        addRenderableWidget(new Slider(x, 156, 220, "Радиус ауры x10", 5, 30, d.auraRadius, v -> d.auraRadius = v));
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose()).bounds(x, 184, 220, 20).build());
    }

    @Override
    public void onClose() {
        Data.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.drawCenteredString(font, title, width / 2, 16, Nova.COLORS[Nova.color]);
        super.render(g, mx, my, delta);
    }
}
