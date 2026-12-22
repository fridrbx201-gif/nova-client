package nova;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** 25 information modules shown on the second menu page. */
final class Extras {
    static final String[][] PAGE = {
        {"Info", "Ping", "Clock", "Session", "Memory", "Online"},
        {"Place", "Facing", "Speedometer", "Biome", "Light", "Chunk"},
        {"Travel", "NetherXYZ", "Day", "GameTime", "Distance", "DeathPoint"},
        {"Status", "Health", "Food", "XP", "Effects", "LookingAt"},
        {"Items", "Durability", "LowHPWarn", "Arrows", "Totems", "FreeSlots"}};

    private static final long START = System.currentTimeMillis();
    private static double travelled, speed, lastX, lastZ;
    private static boolean wasDead;

    static void tick(Minecraft mc) {
        var p = mc.player;
        double step = Math.hypot(p.getX() - lastX, p.getZ() - lastZ);
        lastX = p.getX();
        lastZ = p.getZ();
        if (step < 10) { speed = step * 20; travelled += step; } else speed = 0;

        boolean dead = p.isDeadOrDying();
        if (dead && !wasDead && Nova.on("DeathPoint")) {
            Data.INSTANCE.points.removeIf(pt -> pt.name.equals("Смерть"));
            Data.INSTANCE.points.add(new Data.Point("Смерть", mc.level.dimension().identifier().toString(),
                    p.getBlockX(), p.getBlockY(), p.getBlockZ()));
            Data.save();
        }
        wasDead = dead;
    }

    private static int count(Minecraft mc, Item item) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }

    static void hud(Minecraft mc, Consumer<String> out) {
        var p = mc.player;
        BlockPos pos = p.blockPosition();
        var net = mc.getConnection();
        if (Nova.on("Ping") && net != null) {
            var info = net.getPlayerInfo(p.getUUID());
            if (info != null) out.accept("Ping: " + info.getLatency() + " ms");
        }
        if (Nova.on("Clock")) out.accept("Время: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (Nova.on("Session")) {
            long s = (System.currentTimeMillis() - START) / 1000;
            out.accept(String.format("Сессия: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }
        if (Nova.on("Memory")) {
            Runtime r = Runtime.getRuntime();
            out.accept("Память: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
        }
        if (Nova.on("Online") && net != null) out.accept("Игроков: " + net.getOnlinePlayers().size());
        if (Nova.on("Facing")) out.accept("Смотрю: " + p.getDirection().getName());
        if (Nova.on("Speedometer")) out.accept(String.format("Скорость: %.1f б/с", speed));
        if (Nova.on("Biome")) out.accept("Биом: " + mc.level.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath()).orElse("?"));
        if (Nova.on("Light")) out.accept("Свет: " + mc.level.getMaxLocalRawBrightness(pos));
        if (Nova.on("Chunk")) out.accept("Чанк: " + (pos.getX() >> 4) + " " + (pos.getZ() >> 4));
        if (Nova.on("NetherXYZ")) {
            String d = mc.level.dimension().identifier().getPath();
            if (d.equals("overworld")) out.accept("В аду: " + Math.floorDiv(pos.getX(), 8) + " " + Math.floorDiv(pos.getZ(), 8));
            if (d.equals("the_nether")) out.accept("В обычном мире: " + pos.getX() * 8 + " " + pos.getZ() * 8);
        }
        long time = mc.level.getDayTime();
        if (Nova.on("Day")) out.accept("День: " + time / 24000);
        if (Nova.on("GameTime")) out.accept(String.format("В игре: %02d:%02d", (time / 1000 + 6) % 24, time % 1000 * 60 / 1000));
        if (Nova.on("Distance")) out.accept("Пройдено: " + Math.round(travelled) + " м");
        if (Nova.on("Health")) out.accept(String.format("HP: %.1f  Броня: %d", p.getHealth(), p.getArmorValue()));
        if (Nova.on("Food")) out.accept(String.format("Еда: %d  Насыщение: %.1f", p.getFoodData().getFoodLevel(), p.getFoodData().getSaturationLevel()));
        if (Nova.on("XP")) out.accept("Уровень: " + p.experienceLevel);
        if (Nova.on("Effects"))
            for (var e : p.getActiveEffects())
                out.accept(e.getEffect().value().getDisplayName().getString() + " " + (e.isInfiniteDuration() ? "∞" : e.getDuration() / 20 + " с"));
        if (Nova.on("LookingAt") && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK)
            out.accept("Блок: " + mc.level.getBlockState(hit.getBlockPos()).getBlock().getName().getString());
        var held = p.getMainHandItem();
        if (Nova.on("Durability") && held.isDamageableItem())
            out.accept("Прочность: " + (held.getMaxDamage() - held.getDamageValue()) + " / " + held.getMaxDamage());
        if (Nova.on("LowHPWarn") && p.getHealth() <= 6) out.accept("ВНИМАНИЕ: мало здоровья!");
        if (Nova.on("Arrows")) out.accept("Стрелы: " + count(mc, Items.ARROW));
        if (Nova.on("Totems")) out.accept("Тотемы: " + count(mc, Items.TOTEM_OF_UNDYING));
        if (Nova.on("FreeSlots")) {
            int free = 0;
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) free++;
            out.accept("Свободно слотов: " + free);
        }
    }
}
