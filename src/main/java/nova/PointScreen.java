package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PointScreen extends Screen {
    private final String[] draft = new String[4];
    private String error = "";

    PointScreen() { super(Component.literal("Coordinate Finder")); }

    @Override
    protected void init() {
        if (draft[0] == null) {
            var p = minecraft.player;
            draft[0] = "";
            draft[1] = String.valueOf(p.getBlockX());
            draft[2] = String.valueOf(p.getBlockY());
            draft[3] = String.valueOf(p.getBlockZ());
        }
        int x = width / 2 - 150;
        String[] hints = {"Название", "X", "Y", "Z"};
        int[] xs = {0, 124, 184, 244}, ws = {120, 56, 56, 56};
        for (int i = 0; i < 4; i++) {
            final int n = i;
            EditBox box = new EditBox(font, x + xs[i], 40, ws[i], 20, Component.literal(hints[i]));
            box.setMaxLength(i == 0 ? 24 : 10);
            box.setValue(draft[i]);
            box.setResponder(s -> draft[n] = s);
            addRenderableWidget(box);
        }
        addRenderableWidget(Button.builder(Component.literal("Сохранить точку"), b -> save()).bounds(x, 64, 300, 20).build());
        int y = 100;
        for (Data.Point pt : Data.INSTANCE.points) {
            addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                Data.INSTANCE.points.remove(pt);
                Data.save();
                rebuildWidgets();
            }).bounds(x + 280, y, 20, 18).build());
            y += 20;
        }
    }

    private void save() {
        if (draft[0].isBlank()) { error = "Введите название"; return; }
        if (Data.INSTANCE.points.size() >= 6) { error = "Максимум 6 точек"; return; }
        try {
            Data.INSTANCE.points.add(new Data.Point(draft[0].trim(),
                    minecraft.level.dimension().identifier().toString(),
                    Integer.parseInt(draft[1].trim()), Integer.parseInt(draft[2].trim()), Integer.parseInt(draft[3].trim())));
        } catch (NumberFormatException e) { error = "X, Y, Z должны быть целыми числами"; return; }
        Data.save();
        draft[0] = "";
        error = "";
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, title, width / 2, 14, Nova.COLORS[Nova.color]);
        g.drawString(font, "Название / X / Y / Z", width / 2 - 150, 29, 0xFFAAAAAA, true);
        g.drawCenteredString(font, error, width / 2, 88, 0xFFFF8A8A);
        int y = 105;
        for (Data.Point p : Data.INSTANCE.points) {
            g.drawString(font, p.name + ": " + p.x + " " + p.y + " " + p.z, width / 2 - 150, y, 0xFFFFFFFF, true);
            y += 20;
        }
    }
}
