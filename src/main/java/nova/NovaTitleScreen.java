package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class NovaTitleScreen extends Screen {
    private static final String[] LABELS = {"Одиночная игра", "Сетевая игра", "Настройки", "Обычное меню", "Выйти из игры"};
    private static final int W = 180, H = 22, GAP = 5;

    private final long opened = System.currentTimeMillis();
    private final float[] hover = new float[LABELS.length];

    NovaTitleScreen() { super(Component.literal("NOVA Client")); }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    private int top(int i) { return height / 2 - 40 + i * (H + GAP); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF0B0914, 0xFF24164A);
        long t = System.currentTimeMillis();
        for (int i = 0; i < 90; i++) {
            int x = Math.floorMod(i * 7919 + (int) (t / (60 + i % 5 * 25)), width);
            int y = Math.floorMod(i * 6151, height);
            int size = i % 9 == 0 ? 2 : 1;
            g.fill(x, y, x + size, y + size, i % 3 == 0 ? 0xC0B4A0FF : 0x80FFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        int accent = Nova.COLORS[Nova.color];
        float intro = Math.min(1f, (System.currentTimeMillis() - opened) / 500f);
        float ease = 1f - (1f - intro) * (1f - intro);

        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 75);
        g.pose().scale(3f, 3f);
        g.drawCenteredString(font, "NOVA", 0, 0, accent);
        g.pose().popMatrix();
        g.drawCenteredString(font, "C L I E N T", width / 2, height / 2 - 52, 0xFFFFFFFF);

        for (int i = 0; i < LABELS.length; i++) {
            int x = width / 2 - W / 2, y = top(i) + (int) ((1f - ease) * (30 + i * 10));
            boolean over = mx >= x && mx < x + W && my >= top(i) && my < top(i) + H;
            hover[i] = Math.clamp(hover[i] + (over ? delta : -delta) * 0.25f, 0f, 1f);
            int grow = (int) (hover[i] * 6);
            g.fill(x - grow, y, x + W + grow, y + H, over ? 0xE03A2A70 : 0xC01B1A26);
            g.fill(x - grow, y, x - grow + 2, y + H, accent);
            g.drawCenteredString(font, LABELS[i], width / 2, y + 7, over ? 0xFFFFFFFF : 0xFFCCCCD8);
        }
        if (width >= 480) Dashboard.draw(g, 4, 4, 130);
        g.drawString(font, "Minecraft 1.21.11", 4, height - 12, 0xFF808090, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (e.button() != 0) return false;
        for (int i = 0; i < LABELS.length; i++) {
            int x = width / 2 - W / 2;
            if (e.x() < x || e.x() >= x + W || e.y() < top(i) || e.y() >= top(i) + H) continue;
            switch (i) {
                case 0 -> minecraft.setScreen(new SelectWorldScreen(this));
                case 1 -> minecraft.setScreen(new JoinMultiplayerScreen(this));
                case 2 -> minecraft.setScreen(new OptionsScreen(this, minecraft.options));
                case 3 -> {
                    Data.INSTANCE.vanillaMenu = true;
                    Data.save();
                    minecraft.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                }
                default -> minecraft.stop();
            }
            return true;
        }
        return false;
    }
}
