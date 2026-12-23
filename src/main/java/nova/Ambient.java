package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Auras, camera and client-side sky and weather. Visual only. */
final class Ambient {
    static final String[] AURAS = {"FlameAura", "HeartAura", "EnchantAura", "SnowAura"};
    static final String[] NAMES = {"CinemaCam", "Rain", "ClearSky", "AlwaysDay", "AlwaysNight", "BetterRain", "BlockOverlay"};

    private static int ticks;
    private static boolean camera, wasSmooth;

    static void tick(Minecraft mc) {
        ticks++;
        var p = mc.player;
        var level = mc.level;

        boolean want = Nova.on("CinemaCam");
        if (want && !camera) wasSmooth = mc.options.smoothCamera;
        if (want) mc.options.smoothCamera = true;
        else if (camera) mc.options.smoothCamera = wasSmooth;
        camera = want;

        // Client-side only: the server's weather and time do not change.
        if (Nova.on("ClearSky")) level.setRainLevel(0f);
        else if (Nova.on("Rain")) level.setRainLevel(1f);
        if (Nova.on("AlwaysDay")) level.getLevelData().setDayTime(6000);
        else if (Nova.on("AlwaysNight")) level.getLevelData().setDayTime(18000);

        double angle = ticks * 0.35;
        if (Nova.on("FlameAura")) orbit(mc, ParticleTypes.FLAME, angle, 0.2);
        if (Nova.on("HeartAura") && ticks % 6 == 0) orbit(mc, ParticleTypes.HEART, angle, 1.8);
        if (Nova.on("EnchantAura")) orbit(mc, ParticleTypes.ENCHANT, angle + 2, 1.6);
        if (Nova.on("SnowAura")) orbit(mc, ParticleTypes.SNOWFLAKE, angle + 4, 1.0);

        var r = level.getRandom();
        if (Nova.on("BetterRain") && level.isRaining()) {
            for (int i = 0; i < 20; i++) {
                double x = p.getX() + r.nextDouble() * 16 - 8, z = p.getZ() + r.nextDouble() * 16 - 8;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                level.addParticle(ParticleTypes.SPLASH, x, y + 0.1, z, 0, 0, 0);
            }
        }

        if (Nova.on("BlockOverlay") && ticks % 4 == 0
                && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var b = hit.getBlockPos();
            for (int i = 0; i <= 4; i++) {
                double t = i / 4.0;
                for (int a = 0; a <= 1; a++) {
                    for (int c = 0; c <= 1; c++) {
                        dot(mc, b.getX() + t, b.getY() + a, b.getZ() + c);
                        dot(mc, b.getX() + a, b.getY() + t, b.getZ() + c);
                        dot(mc, b.getX() + a, b.getY() + c, b.getZ() + t);
                    }
                }
            }
        }
    }

    private static void orbit(Minecraft mc, ParticleOptions type, double angle, double height) {
        var p = mc.player;
        mc.level.addParticle(type, p.getX() + Math.cos(angle) * Data.INSTANCE.auraRadius / 10.0, p.getY() + height,
                p.getZ() + Math.sin(angle) * Data.INSTANCE.auraRadius / 10.0, 0, 0, 0);
    }

    private static void dot(Minecraft mc, double x, double y, double z) {
        mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0, 0);
    }
}
