package nova;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** Combat information and effects. Nothing here attacks or aims. */
public final class Fight {
    static final String[][] PAGE = {
        {"Fight", "ComboCounter", "KillCounter", "CombatTimer", "AttackIndicator", "ReachDisplay"},
        {"HitFX", "HitSound", "HitParticles", "CritParticles", "HitColor", "TargetMarker"},
        {"Alerts", "TotemAlert", "ArmorAlert", "PotionAlert", "ShieldHUD", "WeaponHUD"},
        {"Stats", "AttackStats", "CombatHistory"}};

    public static volatile LivingEntity glow;

    private static final Deque<String> history = new ArrayDeque<>();
    private static int attacks, hits, combo, kills, hurtBefore;
    private static long lastHit, fightStart, fightLast;
    private static double distance;

    static void attack(Minecraft mc, LivingEntity target, boolean crit) {
        attacks++;
        distance = mc.player.distanceTo(target);
        engage();
        var r = mc.level.getRandom();
        double y = target.getY() + target.getBbHeight() * 0.6;
        if (Nova.on("HitSound")) mc.player.playSound(SoundEvents.ARROW_HIT_PLAYER, 0.5f, 1.4f);
        for (int i = 0; i < 12; i++) {
            double vx = r.nextDouble() - 0.5, vy = r.nextDouble() * 0.5, vz = r.nextDouble() - 0.5;
            if (Nova.on("HitParticles")) mc.level.addParticle(ParticleTypes.END_ROD, target.getX(), y, target.getZ(), vx * 0.3, vy * 0.3, vz * 0.3);
            if (crit && Nova.on("CritParticles")) mc.level.addParticle(ParticleTypes.ENCHANTED_HIT, target.getX(), y, target.getZ(), vx, vy, vz);
        }
    }

    static void damaged(LivingEntity target, float amount) {
        hits++;
        combo = System.currentTimeMillis() - lastHit > 3000 ? 1 : combo + 1;
        lastHit = System.currentTimeMillis();
        log(target.getName().getString() + " -" + String.format("%.1f", amount));
    }

    static void killed(String name) {
        kills++;
        log("Побеждён: " + name);
    }

    private static void log(String s) {
        history.addFirst(s);
        while (history.size() > 4) history.removeLast();
    }

    private static void engage() {
        long now = System.currentTimeMillis();
        if (now - fightLast > 8000) fightStart = now;
        fightLast = now;
    }

    static void tick(Minecraft mc, LivingEntity target) {
        int hurt = mc.player.hurtTime;
        if (hurt > hurtBefore) { combo = 0; engage(); }
        hurtBefore = hurt;
        // The glow is visible through walls, so it is for single-player only.
        glow = Nova.on("TargetGlow") ? target : null;
        if (Nova.on("TargetMarker") && target != null && !(target instanceof Player) && mc.level.getGameTime() % 3 == 0)
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() + 0.4, target.getZ(), 0, 0, 0);
    }

    static void hud(Minecraft mc, GuiGraphics g) {
        var p = mc.player;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (Nova.on("HitColor") && System.currentTimeMillis() - lastHit < 150)
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x22000000 | (Nova.COLORS[Nova.color] & 0xFFFFFF));
        float charge = p.getAttackStrengthScale(0);
        if (Nova.on("AttackIndicator") && charge < 1f) {
            g.fill(cx - 12, cy + 12, cx + 12, cy + 15, 0xA0000000);
            g.fill(cx - 12, cy + 12, cx - 12 + (int) (24 * charge), cy + 15, Nova.COLORS[Nova.color]);
        }
    }

    static void lines(Minecraft mc, Consumer<String> out) {
        var p = mc.player;
        long now = System.currentTimeMillis();
        boolean fighting = now - fightLast < 8000;
        if (Nova.on("ComboCounter") && combo > 1 && now - lastHit < 3000) out.accept("Комбо: " + combo);
        if (Nova.on("KillCounter")) out.accept("Побед: " + kills);
        if (Nova.on("CombatTimer") && fighting) out.accept("Бой: " + (now - fightStart) / 1000 + " с");
        if (Nova.on("ReachDisplay") && fighting) out.accept(String.format("Дистанция удара: %.2f", distance));
        if (Nova.on("AttackStats")) out.accept("Ударов: " + attacks + ", попаданий: " + hits);
        if (Nova.on("CombatHistory")) history.forEach(out);
        if (Nova.on("TotemAlert") && fighting && !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                && !p.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) out.accept("ВНИМАНИЕ: нет тотема в руке!");
        if (Nova.on("ArmorAlert")) {
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var it = p.getItemBySlot(s);
                if (it.isDamageableItem() && it.getMaxDamage() - it.getDamageValue() < it.getMaxDamage() / 10)
                    out.accept("Ломается: " + it.getHoverName().getString());
            }
        }
        if (Nova.on("PotionAlert"))
            for (var e : p.getActiveEffects())
                if (!e.isInfiniteDuration() && e.getDuration() < 200)
                    out.accept("Заканчивается: " + e.getEffect().value().getDisplayName().getString());
        if (Nova.on("ShieldHUD")) {
            var shield = p.getOffhandItem().is(Items.SHIELD) ? p.getOffhandItem() : p.getMainHandItem();
            if (shield.is(Items.SHIELD))
                out.accept("Щит: " + (shield.getMaxDamage() - shield.getDamageValue())
                        + (p.getCooldowns().isOnCooldown(shield) ? " (перезарядка)" : " (готов)"));
        }
        if (Nova.on("WeaponHUD") && !p.getMainHandItem().isEmpty()) out.accept("В руке: " + p.getMainHandItem().getHoverName().getString());
    }
}
