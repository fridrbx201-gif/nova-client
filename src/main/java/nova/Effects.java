package nova;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Cosmetic feedback for hits and kills. Nothing here changes gameplay. */
final class Effects {
    static final String[] NAMES = {"HitMarker", "DamageNumbers", "KillEffect", "KillSound", "KillBanner", "TargetHUD", "DamageParticles"};

    private record Damage(float amount, long time) {}

    private static final List<Damage> damage = new ArrayList<>();
    private static LivingEntity target;
    private static float lastHealth;
    private static long hitAt, markerAt, killAt;
    private static int kills;
    private static String victim = "";

    static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide() && entity instanceof LivingEntity living && living.isAlive()) {
                if (living != target) lastHealth = living.getHealth();
                target = living;
                hitAt = markerAt = System.currentTimeMillis();
                Fight.attack(Minecraft.getInstance(), living, player.fallDistance > 0 && !player.onGround());
            }
            return InteractionResult.PASS;
        });
    }

    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        damage.removeIf(d -> now - d.time() > 1000);
        Fight.tick(mc, target);
        if (target == null) return;
        if (target.level() != mc.level || now - hitAt > 5000) { target = null; return; }

        float health = target.getHealth();
        if (health < lastHealth) {
            damage.add(new Damage(lastHealth - health, now));
            Fight.damaged(target, lastHealth - health);
            if (Nova.on("DamageParticles")) {
                var r = mc.level.getRandom();
                for (int i = 0; i < 15; i++)
                    mc.level.addParticle(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                            (r.nextDouble() - 0.5), r.nextDouble() * 0.5, (r.nextDouble() - 0.5));
            }
        }
        lastHealth = health;
        if (!target.isDeadOrDying()) return;

        kills++;
        killAt = now;
        victim = target.getName().getString();
        Fight.killed(victim);
        if (Nova.on("KillEffect")) {
            for (int i = 0; i < Data.INSTANCE.killParticles; i++) {
                var r = mc.level.getRandom();
                mc.level.addParticle(ParticleTypes.TOTEM_OF_UNDYING, target.getX(), target.getY() + 1, target.getZ(),
                        (r.nextDouble() - 0.5) * 0.8, r.nextDouble() * 0.7, (r.nextDouble() - 0.5) * 0.8);
            }
        }
        if (Nova.on("KillSound")) mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.6f);
        target = null;
    }

    static void hud(Minecraft mc, GuiGraphics g) {
        long now = System.currentTimeMillis();
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int color = Nova.COLORS[Nova.color];

        if (Nova.on("HitMarker") && now - markerAt < 200) {
            for (int i = 4; i < 9; i++) {
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2)
                        g.fill(cx + sx * i, cy + sy * i, cx + sx * i + 1, cy + sy * i + 1, 0xFFFFFFFF);
            }
        }
        if (Nova.on("DamageNumbers")) {
            for (Damage d : damage) {
                int rise = (int) ((now - d.time()) / 40);
                g.drawString(mc.font, String.format("-%.1f", d.amount()), cx + 14, cy - 8 - rise, 0xFFFF6666, true);
            }
        }
        if (Nova.on("KillBanner") && now - killAt < 2000) {
            g.drawCenteredString(mc.font, "УБИТ: " + victim, cx, cy - 50, color);
            g.drawCenteredString(mc.font, "Убийств за сессию: " + kills, cx, cy - 38, 0xFFFFFFFF);
        }
        // Players are left out: tracking an opponent's health would be an advantage.
        if (Nova.on("TargetHUD") && target != null && !(target instanceof Player)) {
            int x = cx - 60, y = cy + 24;
            float part = Math.clamp(target.getHealth() / target.getMaxHealth(), 0f, 1f);
            g.fill(x, y, x + 120, y + 24, 0xC0000000);
            g.drawString(mc.font, target.getName().getString() + "  " + Math.round(target.getHealth()) + " HP", x + 4, y + 4, 0xFFFFFFFF, true);
            g.fill(x + 4, y + 16, x + 4 + (int) (112 * part), y + 20, color);
        }
    }
}
