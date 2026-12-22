package nova;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class AssistantScreen extends Screen {
    private EditBox input;
    private String answer = "Примеры: включи fps, выключи minimap, где я, помощь";

    AssistantScreen() { super(Component.literal("NOVA Assistant")); }

    @Override
    protected void init() {
        input = new EditBox(font, width / 2 - 150, 40, 300, 20, Component.literal("Команда"));
        input.setMaxLength(64);
        addRenderableWidget(input);
        setInitialFocus(input);
    }

    private String run(String raw) {
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.equals("где я")) {
            var p = minecraft.player;
            return "Вы на " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
        }
        boolean enable = s.startsWith("включи ");
        if (enable || s.startsWith("выключи ")) {
            String name = s.substring(s.indexOf(' ') + 1).replace(" ", "");
            for (var m : Nova.MODULES.values()) {
                if (!m.name.toLowerCase(Locale.ROOT).equals(name)) continue;
                if (m.on != enable) Nova.toggle(m);
                if (enable && m.soloOnly && !Nova.solo()) return m.name + " работает только в одиночном мире";
                return m.name + (enable ? " включено" : " выключено");
            }
            return "Нет такой функции: " + name;
        }
        return "Команды: включи <функция>, выключи <функция>, где я";
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == 257 || e.key() == 335) {
            answer = run(input.getValue());
            input.setValue("");
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, title, width / 2, 20, Nova.COLORS[Nova.color]);
        g.drawCenteredString(font, answer, width / 2, 72, 0xFFFFFFFF);
    }
}
