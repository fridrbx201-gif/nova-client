package nova;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class Dashboard {
    private static long lastSecond, shotsRead;
    private static int unsaved;
    private static List<String> shots = List.of();

    /** Called every tick while in a world. */
    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now - lastSecond < 1000) return;
        lastSecond = now;
        Data d = Data.INSTANCE;
        var p = mc.player;
        d.playSeconds++;
        d.lastPos = p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
        var server = mc.getCurrentServer();
        if (server != null) d.lastServer = server.ip;
        var net = mc.getConnection();
        var info = net == null ? null : net.getPlayerInfo(p.getUUID());
        if (info != null) d.lastPing = info.getLatency();
        if (++unsaved >= 15) { unsaved = 0; Data.save(); }
    }

    private static void readShots(Minecraft mc) {
        if (System.currentTimeMillis() - shotsRead < 5000) return;
        shotsRead = System.currentTimeMillis();
        var dir = mc.gameDirectory.toPath().resolve("screenshots");
        if (!Files.isDirectory(dir)) return;
        try (var files = Files.list(dir)) {
            shots = files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".png"))
                    .sorted(Comparator.reverseOrder()).limit(3).toList();
        } catch (IOException e) {
            System.err.println("[Nova] screenshots not read: " + e);
        }
    }

    static void draw(GuiGraphics g, int x, int y, int width) {
        Minecraft mc = Minecraft.getInstance();
        readShots(mc);
        Data d = Data.INSTANCE;
        List<String> lines = new ArrayList<>();
        lines.add("NOVA CLIENT");
        lines.add("В игре: " + d.playSeconds / 3600 + " ч " + d.playSeconds / 60 % 60 + " мин");
        lines.add("Сервер: " + d.lastServer);
        lines.add("Координаты: " + d.lastPos);
        lines.add("FPS: " + mc.getFps() + "  Ping: " + (d.lastPing < 0 ? "-" : d.lastPing + " ms"));
        lines.add("Модули:");
        List<String> active = Nova.MODULES.values().stream().filter(m -> m.on).map(m -> m.name).toList();
        for (String name : active.subList(0, Math.min(5, active.size()))) lines.add("  " + name);
        if (active.isEmpty()) lines.add("  нет");
        if (active.size() > 5) lines.add("  и ещё " + (active.size() - 5));
        lines.add("Скриншоты:");
        for (String s : shots) lines.add("  " + s.replace(".png", ""));
        if (shots.isEmpty()) lines.add("  нет");

        g.fill(x, y, x + width, y + lines.size() * 10 + 8, 0xC0000000);
        int row = y + 4;
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, mc.font.plainSubstrByWidth(lines.get(i), width - 8), x + 4, row,
                    i == 0 ? Nova.COLORS[Nova.color] : 0xFFFFFFFF, true);
            row += 10;
        }
    }
}
