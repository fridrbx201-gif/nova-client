package nova;

import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class Nova implements ClientModInitializer {
    public static volatile boolean xray;
    static final class Module {
        final String category, name; final boolean soloOnly; boolean on;
        Module(String c, String n, boolean s) { category = c; name = n; soloOnly = s; }
    }
    static final Map<String, Module> MODULES = new LinkedHashMap<>();
    static final int[] COLORS = {0xFFB4A0FF, 0xFF5AD1FF, 0xFF6EE7A0, 0xFFFF8A8A, 0xFFFFC857};
    static int color = 0;
    static boolean light = false;

    private final Deque<Long> clicks = new ArrayDeque<>();
    private boolean wasMouse, eating, sneaking, gaveVision;
    private int ticks;
    private final Set<Data.Macro> held = new HashSet<>();
    private long lastSent;

    static void add(String c, String n, boolean solo) { MODULES.put(n, new Module(c, n, solo)); }

    static boolean solo() {
        Minecraft mc = Minecraft.getInstance();
        return mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null
                && !mc.getSingleplayerServer().isPublished();
    }

    static boolean on(String n) {
        Module m = MODULES.get(n);
        return m.on && (!m.soloOnly || solo());
    }

    @Override
    public void onInitializeClient() {
        add("Combat", "KillAura", true);
        add("Combat", "AutoClicker", true);
        add("Movement", "Sprint", false);
        add("Movement", "AutoJump", true);
        add("Movement", "SafeWalk", true);
        add("Player", "Fullbright", false);
        add("Player", "AutoEat", true);
        add("Player", "AntiAFK", true);
        add("Player", "AutoRespawn", false);
        add("Visuals", "X-Ray", true);
        add("Visuals", "XYZ", false);
        add("Visuals", "FPS", false);
        add("Visuals", "CPS", false);
        add("Visuals", "Keystrokes", false);
        add("Visuals", "ArmorHUD", false);

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nova", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nova.menu", GLFW.GLFW_KEY_P, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) mc.setScreen(new MenuScreen());
            boolean want = mc.level != null && on("X-Ray");
            if (want != xray) {
                xray = want;
                mc.smartCull = !want;
                if (mc.level != null) mc.levelRenderer.allChanged();
            }
            if (mc.player != null && mc.level != null && mc.gameMode != null) tick(mc);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nova", "hud"), (g, delta) -> hud(g));
    }

    private void tick(Minecraft mc) {
        var p = mc.player;
        ticks++;
        for (Data.Macro m : Data.INSTANCE.macros) {
            boolean down = GLFW.glfwGetKey(mc.getWindow().handle(), m.key) == GLFW.GLFW_PRESS;
            if (!down) { held.remove(m); continue; }
            if (held.add(m) && mc.screen == null && System.currentTimeMillis() - lastSent >= 1000) {
                lastSent = System.currentTimeMillis();
                if (m.text.startsWith("/")) p.connection.sendCommand(m.text.substring(1));
                else p.connection.sendChat(m.text);
            }
        }
        if (on("AutoRespawn") && mc.screen instanceof DeathScreen) { p.respawn(); mc.setScreen(null); }

        if (on("Fullbright") || xray) {
            if (!p.hasEffect(MobEffects.NIGHT_VISION) || gaveVision) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
                gaveVision = true;
            }
        } else if (gaveVision) { p.removeEffect(MobEffects.NIGHT_VISION); gaveVision = false; }

        if (on("Sprint") && mc.options.keyUp.isDown()) p.setSprinting(true);
        if (on("AutoJump") && p.onGround() && p.horizontalCollision) p.jumpFromGround();

        boolean edge = false;
        if (on("SafeWalk") && p.onGround()) {
            var v = p.getDeltaMovement();
            edge = mc.level.getBlockState(BlockPos.containing(p.getX() + v.x * 3, p.getY() - 0.5, p.getZ() + v.z * 3)).isAir();
        }
        if (edge) { mc.options.keyShift.setDown(true); sneaking = true; }
        else if (sneaking) { mc.options.keyShift.setDown(false); sneaking = false; }

        if (on("AutoEat") && p.getFoodData().getFoodLevel() <= 14) {
            for (int i = 0; i < 9; i++) {
                if (p.getInventory().getItem(i).has(DataComponents.FOOD)) {
                    p.getInventory().setSelectedSlot(i);
                    mc.options.keyUse.setDown(true);
                    eating = true;
                    break;
                }
            }
        } else if (eating) { mc.options.keyUse.setDown(false); eating = false; }

        if (on("AntiAFK") && ticks % 600 == 0 && p.onGround()) p.jumpFromGround();

        if (mc.screen != null) return;
        if (on("AutoClicker") && mc.options.keyAttack.isDown() && ticks % 3 == 0
                && mc.hitResult instanceof EntityHitResult hit) attack(mc, hit.getEntity());
        if (on("KillAura") && !eating && p.getAttackStrengthScale(0) >= 1f) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof Enemy && e.isAlive() && p.distanceTo(e) <= 3.2f) { attack(mc, e); break; }
            }
        }
    }

    private void attack(Minecraft mc, Entity e) {
        mc.gameMode.attack(mc.player, e);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hideGui) return;

        boolean mouse = GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (mouse && !wasMouse && mc.screen == null) clicks.add(now);
        wasMouse = mouse;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

        int y = 4;
        if (on("FPS")) y = line(g, "FPS: " + mc.getFps(), y);
        if (on("CPS")) y = line(g, "CPS: " + clicks.size(), y);
        if (on("XYZ")) y = line(g, String.format("XYZ: %.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ()), y);

        String dim = mc.level.dimension().identifier().toString();
        for (Data.Point pt : Data.INSTANCE.points) {
            if (!pt.dim.equals(dim)) continue;
            double dx = pt.x + 0.5 - p.getX(), dy = pt.y - p.getY(), dz = pt.z + 0.5 - p.getZ();
            float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(dz, dx)) - 90f - p.getYRot());
            String arrow = String.valueOf("↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(turn / 45f), 8)));
            y = line(g, arrow + " " + pt.name + ": " + Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz)) + " м", y);
        }

        if (on("Keystrokes")) {
            var o = mc.options;
            key(g, "W", 26, y + 4, 20, o.keyUp.isDown());
            key(g, "A", 4, y + 26, 20, o.keyLeft.isDown());
            key(g, "S", 26, y + 26, 20, o.keyDown.isDown());
            key(g, "D", 48, y + 26, 20, o.keyRight.isDown());
            key(g, "SPACE", 4, y + 48, 64, o.keyJump.isDown());
        }
        if (on("ArmorHUD")) {
            int x = g.guiWidth() / 2 + 10;
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack it = p.getItemBySlot(s);
                if (it.isEmpty()) continue;
                g.renderItem(it, x, g.guiHeight() - 58);
                g.renderItemDecorations(mc.font, it, x, g.guiHeight() - 58);
                x += 18;
            }
        }
    }

    private int line(GuiGraphics g, String s, int y) {
        g.drawString(Minecraft.getInstance().font, s, 4, y, COLORS[color], true);
        return y + 11;
    }

    private void key(GuiGraphics g, String s, int x, int y, int w, boolean down) {
        g.fill(x, y, x + w, y + 20, down ? COLORS[color] : 0x90000000);
        g.drawCenteredString(Minecraft.getInstance().font, s, x + w / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF);
    }
}
