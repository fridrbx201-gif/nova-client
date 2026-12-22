package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class EditorScreen extends Screen {
    private static final String[] IDS = {"text", "keys", "armor", "map"};
    private static final String[] NAMES = {"Текст", "Keystrokes", "Armor HUD", "Minimap"};
    private String dragging;
    private double grabX, grabY;

    EditorScreen() { super(Component.literal("NOVA Overlay Editor")); }

    private int[] box(int i) {
        int[][] base = {{4, 4, 90, 40}, {4, height - 80, 64, 68}, {width / 2 + 10, height - 58, 72, 16}, {width - 68, 4, 64, 64}};
        int[] o = Data.INSTANCE.offset(IDS[i]);
        return new int[]{base[i][0] + o[0], base[i][1] + o[1], base[i][2], base[i][3]};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.drawCenteredString(font, "Перетащите блоки мышкой, Esc - выход", width / 2, height / 2, 0xFFFFFFFF);
        for (int i = 0; i < IDS.length; i++) {
            int[] b = box(i);
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x80000000 | (Nova.COLORS[Nova.color] & 0xFFFFFF));
            g.drawString(font, NAMES[i], b[0] + 2, b[1] + 2, 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        for (int i = 0; i < IDS.length; i++) {
            int[] b = box(i);
            if (e.x() >= b[0] && e.x() < b[0] + b[2] && e.y() >= b[1] && e.y() < b[1] + b[3]) {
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
