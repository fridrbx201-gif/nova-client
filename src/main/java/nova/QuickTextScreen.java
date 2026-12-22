package nova;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class QuickTextScreen extends Screen {
    private EditBox text;
    private String draft = "";
    private int key = GLFW.GLFW_KEY_F6;
    private boolean waiting;

    QuickTextScreen() { super(Component.literal("Quick Text")); }

    private static String keyName(int k) {
        return InputConstants.Type.KEYSYM.getOrCreate(k).getDisplayName().getString();
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        text = new EditBox(font, x, 30, 180, 20, Component.literal("Текст"));
        text.setMaxLength(256);
        text.setValue(draft);
        text.setResponder(s -> draft = s);
        addRenderableWidget(text);
        addRenderableWidget(Button.builder(Component.literal(waiting ? "Нажмите..." : "Клавиша: " + keyName(key)),
                b -> { waiting = true; rebuildWidgets(); }).bounds(x + 184, 30, 116, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Сохранить"), b -> {
            if (draft.isBlank() || Data.INSTANCE.macros.size() >= 8) return;
            Data.INSTANCE.macros.add(new Data.Macro(draft.trim(), key));
            Data.save();
            draft = "";
            rebuildWidgets();
        }).bounds(x, 54, 300, 20).build());
        int y = 80;
        for (Data.Macro m : Data.INSTANCE.macros) {
            addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                Data.INSTANCE.macros.remove(m);
                Data.save();
                rebuildWidgets();
            }).bounds(x + 280, y, 20, 18).build());
            y += 20;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (waiting) {
            if (e.key() != GLFW.GLFW_KEY_ESCAPE && e.key() != GLFW.GLFW_KEY_UNKNOWN) key = e.key();
            waiting = false;
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, title, width / 2, 14, Nova.COLORS[Nova.color]);
        int y = 85;
        for (Data.Macro m : Data.INSTANCE.macros) {
            g.drawString(font, font.plainSubstrByWidth("[" + keyName(m.key) + "] " + m.text, 270), width / 2 - 150, y, 0xFFFFFFFF, true);
            y += 20;
        }
    }
}
