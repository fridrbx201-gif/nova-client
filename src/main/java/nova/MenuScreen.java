package nova;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private Nova.Module binding;
    private static int page;
    private String query = "";

    @Override
    protected void init() {
        var box = new EditBox(font, width / 2 - 80, 3, 160, 14, Component.literal("Поиск"));
        box.setHint(Component.literal("Поиск модулей..."));
        box.setValue(query);
        box.setResponder(s -> query = s);
        addRenderableWidget(box);
    }
    private static final int W = 88, ROW = 18, GAP = 4;

    MenuScreen() { super(Component.literal("Nova")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private Map<String, List<Nova.Module>> columns() {
        Map<String, List<Nova.Module>> m = new LinkedHashMap<>();
        Set<String> second = new HashSet<>();
        for (String[] col : Extras.PAGE) second.add(col[0]);
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            for (var mod : Nova.MODULES.values())
                if (pageOf(mod.category, second) == page) m.computeIfAbsent(mod.category, k -> new ArrayList<>()).add(mod);
        } else {
            int n = 0;
            for (var mod : Nova.MODULES.values()) {
                if (!mod.name.toLowerCase(Locale.ROOT).contains(q) || n >= 35) continue;
                m.computeIfAbsent("Найдено " + (n++ / 7 + 1), k -> new ArrayList<>()).add(mod);
            }
        }
        for (var list : m.values()) list.sort(Comparator.comparing(mod -> !Data.INSTANCE.favorites.contains(mod.name)));
        return m;
    }

    private static int pageOf(String category, Set<String> second) {
        for (String[] col : Fight.PAGE) if (col[0].equals(category)) return 3;
        if (Set.of("Effects", "Style", "Aura", "Ambient").contains(category)) return 2;
        return second.contains(category) ? 1 : 0;
    }

    private int left() { return (width - (columns().size() * (W + GAP) - GAP)) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int bg = Nova.light ? 0xF0E8E8EE : 0xF01B1A20;
        int text = Nova.light ? 0xFF202028 : 0xFFFFFFFF;
        int accent = Nova.COLORS[Nova.color];
        int x = left();
        for (var col : columns().entrySet()) {
            int y = 30;
            g.fill(x, y, x + W, y + 22 + col.getValue().size() * ROW, bg);
            g.drawCenteredString(font, col.getKey(), x + W / 2, y + 7, accent);
            y += 22;
            for (var m : col.getValue()) {
                boolean locked = m.soloOnly && !Nova.solo();
                g.drawString(font, (Data.INSTANCE.favorites.contains(m.name) ? "★" : "") + m.name, x + 4, y + 5, locked || !m.on ? 0xFF808088 : text, false);
                g.fill(x + W - 16, y + 5, x + W - 6, y + 13, m.on && !locked ? accent : 0xFF45444D);
                y += ROW;
            }
            x += W + GAP;
        }
        String hint = binding != null ? "Клавиша для " + binding.name + " (Esc - убрать)" : "ПКМ: клавиша, колесо: избранное";
        g.drawCenteredString(font, hint, width / 2, 20, 0xFFFFFFFF);
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, "[ Страница " + (page + 1) + " / 4 ]     [ Главная ]", width / 2, height - 60, accent);
        g.drawCenteredString(font, "[ Assistant ]     [ HUD Editor ]", width / 2, height - 12, accent);
        g.drawCenteredString(font, "[ Quick Text ]     [ Coordinates ]", width / 2, height - 42, accent);
        g.drawCenteredString(font, "[ Color ]     [ Theme ]", width / 2, height - 24, accent);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (binding == null) return super.keyPressed(e);
        if (e.key() == 256) Data.INSTANCE.binds.remove(binding.name);
        else Data.INSTANCE.binds.put(binding.name, e.key());
        Data.save();
        binding = null;
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (super.mouseClicked(e, doubled)) return true;
        double mx = e.x(), my = e.y();
        if (my >= height - 64 && my < height - 48) {
            if (mx < width / 2.0) page = (page + 1) % 4;
            else minecraft.setScreen(new DashboardScreen());
            return true;
        }
        if (my >= height - 15) {
            minecraft.setScreen(mx < width / 2.0 ? new AssistantScreen() : new EditorScreen());
            return true;
        }
        if (my >= height - 48 && my < height - 30) {
            minecraft.setScreen(mx < width / 2.0 ? new QuickTextScreen() : new PointScreen());
            return true;
        }
        if (my >= height - 30 && my < height - 15) {
            if (mx < width / 2.0) Nova.color = (Nova.color + 1) % Nova.COLORS.length;
            else Nova.light = !Nova.light;
            Data.INSTANCE.color = Nova.color;
            Data.INSTANCE.light = Nova.light;
            Data.save();
            return true;
        }
        int x = left();
        for (var col : columns().values()) {
            int y = 52;
            for (var m : col) {
                if (mx >= x && mx < x + W && my >= y && my < y + ROW) {
                    if (e.button() == 2) {
                        if (!Data.INSTANCE.favorites.remove(m.name)) Data.INSTANCE.favorites.add(m.name);
                        Data.save();
                    } else if (e.button() == 1) binding = m;
                    else Nova.toggle(m);
                    return true;
                }
                y += ROW;
            }
            x += W + GAP;
        }
        return false;
    }
}
