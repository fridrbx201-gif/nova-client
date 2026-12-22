package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DashboardScreen extends Screen {
    DashboardScreen() { super(Component.literal("NOVA")); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Dashboard.draw(g, width / 2 - 110, 10, 220);
    }
}
