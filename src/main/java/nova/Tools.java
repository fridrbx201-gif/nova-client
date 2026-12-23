package nova;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class Tools {
    static final int[] BASE = Nova.COLORS.clone();
    private static final List<Vec3> route = new ArrayList<>();
    private static final Deque<String> history = new ArrayDeque<>();
    private static Map<String, Integer> lastItems;
    private static Set<String> lastPlayers;
    private static Object lastLevel;
    private static boolean recording, walking;
    private static int ticks, step;

    private static void say(Minecraft mc, String s) {
        mc.player.displayClientMessage(Component.literal("[Nova] " + s), false);
    }

    static void tick(Minecraft mc) {
        var p = mc.player;
        ticks++;
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            route.clear();
            lastItems = null;
            lastPlayers = null;
            recording = false;
        }

        System.arraycopy(BASE, 0, Nova.COLORS, 0, BASE.length);
        if (Nova.on("RGB"))
            Nova.COLORS[Nova.color] = 0xFF000000 | java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 6000 / 6000f, 0.55f, 1f);

        if (Nova.on("RouteRecord")) {
            if (!recording) { route.clear(); recording = true; }
            if (ticks % 5 == 0 && route.size() < 5000
                    && (route.isEmpty() || route.get(route.size() - 1).distanceTo(p.position()) > 1)) route.add(p.position());
        } else recording = false;

        replay(mc);
        if (Nova.on("VillageFinder")) findVillage(mc);
        if (ticks % 10 == 0) inventory(mc);
        if (ticks % 20 == 0) players(mc);
    }

    private static void replay(Minecraft mc) {
        var p = mc.player;
        boolean active = Nova.on("RouteReplay") && mc.screen == null;
        if (active && !walking) {
            step = 0;
            if (route.isEmpty() || p.position().distanceTo(route.get(0)) > 5) {
                say(mc, route.isEmpty() ? "Сначала запишите маршрут" : "Встаньте в начало маршрута");
                Nova.toggle(Nova.MODULES.get("RouteReplay"));
                return;
            }
            walking = true;
        }
        if (!active) {
            if (walking) { mc.options.keyUp.setDown(false); walking = false; }
            return;
        }
        while (step < route.size() && Math.hypot(route.get(step).x - p.getX(), route.get(step).z - p.getZ()) < 0.8) step++;
        if (step >= route.size()) {
            say(mc, "Маршрут пройден");
            Nova.toggle(Nova.MODULES.get("RouteReplay"));
            mc.options.keyUp.setDown(false);
            walking = false;
            return;
        }
        Vec3 t = route.get(step);
        p.setYRot((float) Math.toDegrees(Math.atan2(t.z - p.getZ(), t.x - p.getX())) - 90f);
        mc.options.keyUp.setDown(true);
        if (p.onGround() && p.horizontalCollision) p.jumpFromGround();
    }

    private static void findVillage(Minecraft mc) {
        Nova.toggle(Nova.MODULES.get("VillageFinder"));
        var server = mc.getSingleplayerServer();
        var dim = mc.level.dimension();
        BlockPos from = mc.player.blockPosition();
        say(mc, "Ищу деревню...");
        server.execute(() -> {
            BlockPos found = server.getLevel(dim).findNearestMapStructure(StructureTags.VILLAGE, from, 100, false);
            mc.execute(() -> {
                if (mc.player == null) return;
                if (found == null) { say(mc, "Деревня не найдена"); return; }
                Data.INSTANCE.points.removeIf(pt -> pt.name.equals("Деревня"));
                Data.INSTANCE.points.add(new Data.Point("Деревня", dim.identifier().toString(), found.getX(), from.getY(), found.getZ()));
                Data.save();
                say(mc, "Деревня: " + found.getX() + " " + found.getZ());
            });
        });
    }

    private static void inventory(Minecraft mc) {
        Map<String, Integer> now = new HashMap<>();
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) now.merge(s.getHoverName().getString(), s.getCount(), Integer::sum);
        }
        if (lastItems != null) {
            Set<String> names = new HashSet<>(now.keySet());
            names.addAll(lastItems.keySet());
            for (String n : names) {
                int diff = now.getOrDefault(n, 0) - lastItems.getOrDefault(n, 0);
                if (diff != 0) history.addFirst((diff > 0 ? "+" : "") + diff + " " + n);
            }
            while (history.size() > 4) history.removeLast();
        }
        lastItems = now;
    }

    private static void players(Minecraft mc) {
        if (mc.getConnection() == null) return;
        Set<String> now = new HashSet<>();
        for (var info : mc.getConnection().getOnlinePlayers()) now.add(info.getProfile().name());
        if (lastPlayers != null)
            for (String n : now) {
                if (lastPlayers.contains(n)) continue;
                if (Data.INSTANCE.friends.stream().anyMatch(n::equalsIgnoreCase)) say(mc, "Друг " + n + " в сети");
                else if (Nova.on("JoinNotify")) say(mc, n + " вошёл в игру");
            }
        lastPlayers = now;
    }

    static void hud(Minecraft mc, Consumer<String> out) {
        var held = mc.player.getMainHandItem();
        if (Nova.on("StackCounter") && !held.isEmpty()) {
            var inv = mc.player.getInventory();
            int total = 0, size = held.getMaxStackSize();
            for (int i = 0; i < inv.getContainerSize(); i++)
                if (inv.getItem(i).is(held.getItem())) total += inv.getItem(i).getCount();
            out.accept("Всего: " + total + " (" + total / size + " ст. + " + total % size + ")");
        }
        if (Nova.on("InvHistory")) history.forEach(out);
        if (Nova.on("RouteRecord")) out.accept("Запись маршрута: " + route.size() + " точек");
    }
}
