package nova;

import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class Nova implements ClientModInitializer {
    public static volatile boolean xray;
    public static volatile boolean mobEsp;
    static final class Module {
        final String category, name; final boolean soloOnly; boolean on;
        Module(String c, String n, boolean s) { category = c; name = n; soloOnly = s; }
    }
    static final Map<String, Module> MODULES = new LinkedHashMap<>();
    static final int[] COLORS = {0xFFB4A0FF, 0xFF5AD1FF, 0xFF6EE7A0, 0xFFFF8A8A, 0xFFFFC857, 0xFF9B6BFF};
    static int color = 0;
    static boolean light = false;

    private final Deque<Long> clicks = new ArrayDeque<>();
    private boolean wasMouse, eating, sneaking, gaveVision;
    private int ticks;
    private final Set<Data.Macro> held = new HashSet<>();
    private long lastSent;
    private final Set<String> heldBinds = new HashSet<>();
    private final int[] map = new int[32 * 32];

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
        add("Combat", "AimAssist", true);
        add("Combat", "Reach", true);
        add("Movement", "Sprint", false);
        add("Movement", "AutoJump", true);
        add("Movement", "SafeWalk", true);
        add("Movement", "Speed", true);
        add("Player", "Fullbright", false);
        add("Player", "AutoEat", true);
        add("Player", "AntiAFK", true);
        add("Player", "AutoRespawn", false);
        add("Visuals", "XYZ", false);
        add("Visuals", "FPS", false);
        add("Visuals", "CPS", false);
        add("Visuals", "Keystrokes", false);
        add("Visuals", "ArmorHUD", false);
        add("World", "X-Ray", true);
        add("World", "ItemFinder", true);
        add("World", "Minimap", false);
        add("World", "MobESP", true);
        for (String[] col : Extras.PAGE)
            for (int i = 1; i < col.length; i++) add(col[0], col[i], false);
        add("Info", "JoinNotify", false);
        add("Place", "VillageFinder", true);
        add("Travel", "RouteRecord", false);
        add("Travel", "RouteReplay", true);
        add("Status", "RGB", false);
        add("Items", "StackCounter", false);
        add("Items", "InvHistory", false);
        for (String name : Effects.NAMES) add("Effects", name, false);
        Effects.init();
        for (String[] col : Fight.PAGE)
            for (int i = 1; i < col.length; i++) add(col[0], col[i], false);
        add("Stats", "TargetGlow", true);
        for (String name : Ambient.AURAS) add("Aura", name, false);
        for (String name : Ambient.NAMES) add("Ambient", name, false);
        for (String name : Style.NAMES) add("Style", name, false);
        for (Module mod : MODULES.values()) mod.on = Data.INSTANCE.enabled.contains(mod.name);
        COLORS[5] = Data.INSTANCE.accent;
        color = Math.floorMod(Data.INSTANCE.color, COLORS.length);
        light = Data.INSTANCE.light;

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nova", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nova.menu", GLFW.GLFW_KEY_P, cat));

        KeyMapping openShift = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nova.menu_shift", GLFW.GLFW_KEY_RIGHT_SHIFT, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!Data.INSTANCE.vanillaMenu && mc.screen instanceof TitleScreen) mc.setScreen(new NovaTitleScreen());
            while (openShift.consumeClick()) mc.setScreen(new MenuScreen());
            while (open.consumeClick()) mc.setScreen(new MenuScreen());
            mobEsp = mc.level != null && on("MobESP");
            boolean want = mc.level != null && on("X-Ray");
            if (want != xray) {
                xray = want;
                mc.smartCull = !want;
                if (mc.level != null) mc.levelRenderer.allChanged();
            }
            if (mc.player != null && mc.level != null && mc.gameMode != null) tick(mc);
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof TitleScreen) || !Data.INSTANCE.vanillaMenu) return;
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> Dashboard.draw(g, 4, 4, Math.min(150, w / 2 - 108)));
            Screens.getButtons(screen).add(Button.builder(Component.literal("NOVA меню"), b -> {
                Data.INSTANCE.vanillaMenu = false;
                Data.save();
            }).bounds(w - 84, 4, 80, 20).build());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nova", "hud"), (g, delta) -> hud(g));
    }

    private void tick(Minecraft mc) {
        var p = mc.player;
        ticks++;
        Extras.tick(mc);
        Effects.tick(mc);
        Style.tick(mc);
        Ambient.tick(mc);
        Dashboard.tick(mc);
        Tools.tick(mc);
        for (var bind : Data.INSTANCE.binds.entrySet()) {
            boolean down = GLFW.glfwGetKey(mc.getWindow().handle(), bind.getValue()) == GLFW.GLFW_PRESS;
            if (!down) { heldBinds.remove(bind.getKey()); continue; }
            Module mod = MODULES.get(bind.getKey());
            if (heldBinds.add(bind.getKey()) && mc.screen == null && mod != null) toggle(mod);
        }
        if (mc.hasSingleplayerServer() && ticks % 10 == 0) attributes(mc);
        if (on("Minimap") && ticks % 10 == 0) scan(mc);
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
        if (on("AimAssist") && mc.options.keyAttack.isDown()) aim(mc);
        if (on("AutoClicker") && mc.options.keyAttack.isDown() && ticks % 3 == 0
                && mc.hitResult instanceof EntityHitResult hit) attack(mc, hit.getEntity());
        if (on("KillAura") && !eating && p.getAttackStrengthScale(0) >= 1f) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof Enemy && e.isAlive() && p.distanceTo(e) <= (on("Reach") ? 4.5f : 3.2f)) { attack(mc, e); break; }
            }
        }
    }

    static void toggle(Module mod) {
        mod.on = !mod.on;
        if (mod.on) Data.INSTANCE.enabled.add(mod.name); else Data.INSTANCE.enabled.remove(mod.name);
        Data.save();
    }

    private void attributes(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        boolean reach = on("Reach"), speed = on("Speed");
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;
            modify(sp.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), "reach", 1.5, reach);
            modify(sp.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), "block_reach", 1.5, reach);
            modify(sp.getAttribute(Attributes.MOVEMENT_SPEED), "speed", 0.05, speed);
        });
    }

    private static void modify(AttributeInstance a, String name, double amount, boolean enabled) {
        if (a == null) return;
        Identifier key = Identifier.fromNamespaceAndPath("nova", name);
        if (enabled) a.addOrUpdateTransientModifier(new AttributeModifier(key, amount, AttributeModifier.Operation.ADD_VALUE));
        else a.removeModifier(key);
    }

    private void aim(Minecraft mc) {
        var p = mc.player;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Enemy) || !e.isAlive() || p.distanceTo(e) > 4.5f || !p.hasLineOfSight(e)) continue;
            double dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ();
            double dy = e.getY() + e.getBbHeight() * 0.6 - p.getEyeY();
            float yaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(dz, dx)) - 90f - p.getYRot());
            if (Math.abs(yaw) > 40f) continue;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))) - p.getXRot();
            p.setYRot(p.getYRot() + yaw * 0.25f);
            p.setXRot(p.getXRot() + pitch * 0.25f);
            break;
        }
    }

    private void scan(Minecraft mc) {
        var pos = new BlockPos.MutableBlockPos();
        for (int ix = 0; ix < 32; ix++) {
            for (int iz = 0; iz < 32; iz++) {
                int x = mc.player.getBlockX() + (ix - 16) * Data.INSTANCE.mapStep, z = mc.player.getBlockZ() + (iz - 16) * Data.INSTANCE.mapStep;
                pos.set(x, mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                map[ix * 32 + iz] = 0xFF000000 | mc.level.getBlockState(pos).getMapColor(mc.level, pos).col;
            }
        }
    }

    private static String arrow(Minecraft mc, double dx, double dz) {
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(dz, dx)) - 90f - mc.player.getYRot());
        return String.valueOf("↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(turn / 45f), 8)));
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

        Effects.hud(mc, g);
        Fight.hud(mc, g);
        Style.hud(mc, g);

        move(g, "text");
        int[] row = {4};
        if (on("MobESP") && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity mob)
            row[0] = line(g, mob.getName().getString() + ": " + Math.round(mob.getHealth()) + " HP, в руке: "
                    + mob.getMainHandItem().getHoverName().getString(), row[0]);
        Extras.hud(mc, s -> row[0] = line(g, s, row[0]));
        Fight.lines(mc, s -> row[0] = line(g, s, row[0]));
        Tools.hud(mc, s -> row[0] = line(g, s, row[0]));
        int y = row[0];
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

        if (on("ItemFinder")) {
            List<ItemEntity> items = new ArrayList<>();
            for (Entity e : mc.level.entitiesForRendering())
                if (e instanceof ItemEntity item && p.distanceTo(e) <= Data.INSTANCE.itemRadius) items.add(item);
            items.sort(Comparator.comparingDouble(p::distanceTo));
            for (ItemEntity item : items.subList(0, Math.min(4, items.size())))
                y = line(g, arrow(mc, item.getX() - p.getX(), item.getZ() - p.getZ()) + " "
                        + item.getItem().getHoverName().getString() + ": " + Math.round(p.distanceTo(item)) + " м", y);
        }

        g.pose().popMatrix();

        move(g, "map");
        if (on("Minimap")) {
            int left = g.guiWidth() - 68, top = 4;
            g.fill(left - 2, top - 2, left + 66, top + 66, 0xC0000000);
            for (int ix = 0; ix < 32; ix++)
                for (int iz = 0; iz < 32; iz++)
                    g.fill(left + ix * 2, top + iz * 2, left + ix * 2 + 2, top + iz * 2 + 2, map[ix * 32 + iz]);
            g.fill(left + 31, top + 31, left + 34, top + 34, COLORS[color]);
            g.drawCenteredString(mc.font, "N " + arrow(mc, 0, -1), left + 32, top + 70, 0xFFFFFFFF);
        }

        g.pose().popMatrix();

        move(g, "keys");
        if (on("Keystrokes")) {
            var o = mc.options;
            y = g.guiHeight() - 84;
            key(g, "W", 26, y + 4, 20, o.keyUp.isDown());
            key(g, "A", 4, y + 26, 20, o.keyLeft.isDown());
            key(g, "S", 26, y + 26, 20, o.keyDown.isDown());
            key(g, "D", 48, y + 26, 20, o.keyRight.isDown());
            key(g, "SPACE", 4, y + 48, 64, o.keyJump.isDown());
        }
        g.pose().popMatrix();

        move(g, "armor");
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
        g.pose().popMatrix();
    }

    /** Default position and size of a movable HUD element: x, y, width, height. */
    static int[] anchor(String id, int w, int h) {
        return switch (id) {
            case "text" -> new int[]{4, 4, 90, 40};
            case "keys" -> new int[]{4, h - 80, 64, 68};
            case "armor" -> new int[]{w / 2 + 10, h - 58, 72, 16};
            default -> new int[]{w - 68, 4, 64, 64};
        };
    }

    private static void move(GuiGraphics g, String id) {
        int[] o = Data.INSTANCE.offset(id);
        int[] a = anchor(id, g.guiWidth(), g.guiHeight());
        float s = Data.INSTANCE.hidden.contains(id) ? 0f : Data.INSTANCE.scale(id);
        g.pose().pushMatrix();
        g.pose().translate((float) (a[0] + o[0]), (float) (a[1] + o[1]));
        g.pose().scale(s, s);
        g.pose().translate((float) -a[0], (float) -a[1]);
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
