package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FriendScreen extends Screen {
    private final Screen parent;
    private String draft = "", error = "";

    FriendScreen(Screen parent) {
        super(Component.literal("Друзья"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 110;
        var box = new EditBox(font, x, 34, 150, 20, Component.literal("Ник"));
        box.setMaxLength(16);
        box.setValue(draft);
        box.setResponder(s -> draft = s);
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("Добавить"), b -> {
            String name = draft.trim();
            if (!name.matches("[A-Za-z0-9_]{3,16}")) error = "Ник: 3-16 латинских букв, цифр или _";
            else if (Data.INSTANCE.friends.size() >= 10) error = "Максимум 10 друзей";
            else {
                Data.INSTANCE.friends.add(name);
                Data.save();
                draft = error = "";
                rebuildWidgets();
            }
        }).bounds(x + 154, 34, 66, 20).build());
        int y = 76;
        for (String name : Data.INSTANCE.friends) {
            addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                Data.INSTANCE.friends.remove(name);
                Data.save();
                rebuildWidgets();
            }).bounds(x + 200, y, 20, 14).build());
            y += 16;
        }
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, title, width / 2, 16, Nova.COLORS[Nova.color]);
        g.drawCenteredString(font, error, width / 2, 60, 0xFFFF8A8A);
        int y = 79;
        var net = minecraft.getConnection();
        for (String name : Data.INSTANCE.friends) {
            boolean online = net != null && net.getOnlinePlayers().stream().anyMatch(i -> i.getProfile().name().equalsIgnoreCase(name));
            g.drawString(font, name + (online ? "  - в сети" : ""), width / 2 - 110, y, online ? 0xFF6EE7A0 : 0xFFAAAAAA, true);
            y += 16;
        }
    }
}
