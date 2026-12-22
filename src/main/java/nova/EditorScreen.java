package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class EditorScreen extends Screen {
    private static final String[] IDS = {"text", "keys", "armor", "map"};
    private static final String[] NAMES = {"Текст", "Keystrokes", "Armor HUD", "Minimap"};
    private String dragging;
    private double grabX, grabY;

    EditorScreen() { super(Component.literal("NOVA Overlay Editor")); }

    @Override
    protected void init() {
        String[] shapes = {"крест", "крест с точкой", "точка", "квадрат"};
        addRenderableWidget(Button.builder(Component.literal("Прицел: " + shapes[Data.INSTANCE.crossShape]), b -> {
            Data.INSTANCE.crossShape = (Data.INSTANCE.crossShape + 1) % shapes.length;
            Data.save();
            rebuildWidgets();
        }).bounds(width / 2 - 100, height / 2 + 14, 130, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Размер: " + Data.INSTANCE.crossSize), b -> {
            Data.INSTANCE.crossSize = Data.INSTANCE.crossSize % 8 + 2;
            Data.save();
            rebuildWidgets();
        }).bounds(width / 2 + 34, height / 2 + 14, 66, 20).build());
    }

    private int[] box(int i) {
        int[] base = Nova.anchor(IDS[i], width, height);
        int[] o = Data.INSTANCE.offset(IDS[i]);
        float s = Data.INSTANCE.scale(IDS[i]);
        return new int[]{base[0] + o[0], base[1] + o[1], (int) (base[2] * s), (int) (base[3] * s)};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, "Тяните - двигать, колесо - размер, ПКМ - скрыть, Esc - выход", width / 2, height / 2, 0xFFFFFFFF);
        for (int i = 0; i < IDS.length; i++) {
            int[] b = box(i);
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x80000000 | (Nova.COLORS[Nova.color] & 0xFFFFFF));
            g.drawString(font, NAMES[i] + (Data.INSTANCE.hidden.contains(IDS[i]) ? " (скрыт)" : ""), b[0] + 2, b[1] + 2, 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (super.mouseClicked(e, doubled)) return true;
        for (int i = 0; i < IDS.length; i++) {
            int[] b = box(i);
            if (e.x() >= b[0] && e.x() < b[0] + b[2] && e.y() >= b[1] && e.y() < b[1] + b[3]) {
                if (e.button() == 1) {
                    if (!Data.INSTANCE.hidden.remove(IDS[i])) Data.INSTANCE.hidden.add(IDS[i]);
                    Data.save();
                    return true;
                }
                dragging = IDS[i];
                int[] o = Data.INSTANCE.offset(dragging);
                grabX = e.x() - o[0];
                grabY = e.y() - o[1];
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        for (int i = 0; i < IDS.length; i++) {
            int[] b = box(i);
            if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
                float s = Math.clamp(Data.INSTANCE.scale(IDS[i]) + (float) sy * 0.1f, 0.5f, 2f);
                Data.INSTANCE.scales.put(IDS[i], s);
                Data.save();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return false;
        int[] o = Data.INSTANCE.offset(dragging);
        o[0] = (int) (e.x() - grabX);
        o[1] = (int) (e.y() - grabY);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        Data.save();
        return true;
    }
}
