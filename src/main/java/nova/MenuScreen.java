package nova;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Combat", "Movement", "Visuals", "Player", "World", "Utility", "Settings"};
    private static final String[] SETTINGS = {"Настройки функций", "Theme Editor", "HUD Editor", "Друзья",
            "Quick Text", "Waypoints", "Assistant", "Главная", "Светлая / тёмная"};
    private static final int SIDE = 78, CARD = 20, GAP = 4;
    private static int tab;

    private final long opened = System.currentTimeMillis();
    private Nova.Module binding;
    private String query = "";
    private int scroll;

    MenuScreen() { super(Component.literal("NOVA")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private int panelW() { return Math.min(width - 16, 420); }
    private int panelH() { return Math.min(height - 16, 240); }
    private int px() { return (width - panelW()) / 2; }
    private int py() { return (height - panelH()) / 2; }
    private int cols() { return (panelW() - SIDE - 12) >= 300 ? 3 : 2; }
    private int cardW() { return (panelW() - SIDE - 8 - cols() * GAP) / cols(); }
    private int rows() { return (panelH() - 46) / (CARD + GAP); }

    @Override
    protected void init() {
        var box = new EditBox(font, px() + SIDE + 4, py() + 6, panelW() - SIDE - 12, 16, Component.literal("Поиск"));
        box.setHint(Component.literal("Поиск модулей..."));
        box.setValue(query);
        box.setResponder(s -> { query = s; scroll = 0; });
        addRenderableWidget(box);
    }

    private static String tabOf(String category) {
        return switch (category) {
            case "Combat", "Fight", "HitFX", "Alerts", "Stats" -> "Combat";
            case "Movement" -> "Movement";
            case "Visuals", "Effects", "Style", "Aura", "Ambient" -> "Visuals";
            case "Player", "Items", "Status" -> "Player";
            case "World", "Place", "Travel" -> "World";
            default -> "Utility";
        };
    }

    private List<Nova.Module> modules() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Nova.Module> list = new ArrayList<>();
        for (var m : Nova.MODULES.values())
            if (q.isEmpty() ? tabOf(m.category).equals(TABS[tab]) : m.name.toLowerCase(Locale.ROOT).contains(q)) list.add(m);
        list.sort(Comparator.comparing(m -> !Data.INSTANCE.favorites.contains(m.name)));
        return list;
    }

    private boolean settingsTab() { return query.isBlank() && TABS[tab].equals("Settings"); }

    /** Screen position of the card with this index, or null when it is scrolled out. */
    private int[] card(int i) {
        int row = i / cols() - (settingsTab() ? 0 : scroll);
        if (row < 0 || row >= rows()) return null;
        return new int[]{px() + SIDE + 4 + i % cols() * (cardW() + GAP), py() + 28 + row * (CARD + GAP)};
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        int slide = (int) ((1f - t) * (1f - t) * 24);
        int accent = Nova.COLORS[Nova.color];
        int text = Nova.light ? 0xFF202028 : 0xFFFFFFFF;
        int bg = Nova.light ? 0xF0E8E8EE : Data.INSTANCE.background;
        int card = Nova.light ? 0xFFD6D6E0 : 0xFF26252E;

        g.pose().pushMatrix();
        g.pose().translate(0f, (float) slide);
        g.fill(px(), py(), px() + panelW(), py() + panelH(), bg);
        g.fill(px() + SIDE, py(), px() + SIDE + 1, py() + panelH(), 0x40FFFFFF);
        g.drawCenteredString(font, "NOVA", px() + SIDE / 2, py() + 10, accent);
        for (int i = 0; i < TABS.length; i++) {
            int y = py() + 28 + i * 20;
            if (i == tab) g.fill(px() + 4, y, px() + SIDE - 4, y + 18, card);
            if (i == tab) g.fill(px() + 4, y, px() + 6, y + 18, accent);
            g.drawString(font, TABS[i], px() + 12, y + 5, i == tab ? text : 0xFF808088, false);
        }

        if (settingsTab()) {
            for (int i = 0; i < SETTINGS.length; i++) {
                int[] c = card(i);
                if (c == null) continue;
                g.fill(c[0], c[1], c[0] + cardW(), c[1] + CARD, inside(mx, my, c[0], c[1], cardW(), CARD) ? accent & 0x80FFFFFF : card);
                g.drawCenteredString(font, font.plainSubstrByWidth(SETTINGS[i], cardW() - 4), c[0] + cardW() / 2, c[1] + 6, text);
            }
        } else {
            var list = modules();
            for (int i = 0; i < list.size(); i++) {
                int[] c = card(i);
                if (c == null) continue;
                var m = list.get(i);
                boolean on = m.on && !(m.soloOnly && !Nova.solo());
                int x = c[0], y = c[1], w = cardW();
                g.fill(x, y, x + w, y + CARD, card);
                String name = (Data.INSTANCE.favorites.contains(m.name) ? "★" : "") + m.name;
                g.drawString(font, font.plainSubstrByWidth(name, w - 24), x + 4, y + 6, on ? text : 0xFF808088, false);
                g.fill(x + w - 19, y + 6, x + w - 4, y + 14, on ? accent : 0xFF45444D);
                int knob = on ? x + w - 11 : x + w - 18;
                g.fill(knob, y + 7, knob + 6, y + 13, 0xFFFFFFFF);
            }
        }
        String hint = binding != null ? "Клавиша для " + binding.name + " (Esc - убрать)"
                : "ЛКМ: вкл  ПКМ: клавиша  СКМ: избранное  колесо: листать";
        g.drawCenteredString(font, font.plainSubstrByWidth(hint, panelW() - SIDE - 8),
                px() + SIDE + (panelW() - SIDE) / 2, py() + panelH() - 12, 0xFF9090A0);
        super.render(g, mx, my, delta);
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int hidden = Math.max(0, (modules().size() + cols() - 1) / cols() - rows());
        scroll = Math.clamp(scroll - (int) Math.signum(sy), 0, hidden);
        return true;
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
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, px() + 4, py() + 28 + i * 20, SIDE - 8, 18)) {
                tab = i;
                scroll = 0;
                return true;
            }
        }
        if (settingsTab()) {
            for (int i = 0; i < SETTINGS.length; i++) {
                int[] c = card(i);
                if (c != null && inside(mx, my, c[0], c[1], cardW(), CARD)) { open(i); return true; }
            }
            return false;
        }
        var list = modules();
        for (int i = 0; i < list.size(); i++) {
            int[] c = card(i);
            if (c == null || !inside(mx, my, c[0], c[1], cardW(), CARD)) continue;
            var m = list.get(i);
            if (e.button() == 2) {
                if (!Data.INSTANCE.favorites.remove(m.name)) Data.INSTANCE.favorites.add(m.name);
                Data.save();
            } else if (e.button() == 1) binding = m;
            else Nova.toggle(m);
            return true;
        }
        return false;
    }

    private void open(int i) {
        switch (i) {
            case 0 -> minecraft.setScreen(new SettingsScreen(this));
            case 1 -> minecraft.setScreen(new ThemeScreen(this));
            case 2 -> minecraft.setScreen(new EditorScreen());
            case 3 -> minecraft.setScreen(new FriendScreen(this));
            case 4 -> minecraft.setScreen(new QuickTextScreen());
            case 5 -> minecraft.setScreen(new PointScreen());
            case 6 -> minecraft.setScreen(new AssistantScreen());
            case 7 -> minecraft.setScreen(new DashboardScreen());
            default -> {
                Nova.light = Data.INSTANCE.light = !Nova.light;
                Data.save();
            }
        }
    }
}
