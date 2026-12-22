package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;

/** Cosmetic modules: crosshair, hand animations, particle trail, photo mode. */
public final class Style {
    static final String[] NAMES = {"Crosshair", "HandSpin", "LowHand", "Trail", "PhotoMode"};

    public static volatile boolean crosshair, handSpin, lowHand;
    private static boolean photo, guiWasHidden;
    private static int ticks;

    static void tick(Minecraft mc) {
        crosshair = Nova.on("Crosshair");
        handSpin = Nova.on("HandSpin");
        lowHand = Nova.on("LowHand");

        boolean want = Nova.on("PhotoMode");
        if (want && !photo) guiWasHidden = mc.options.hideGui;
        if (want) mc.options.hideGui = true;
        else if (photo) mc.options.hideGui = guiWasHidden;
        photo = want;

        var p = mc.player;
        if (Nova.on("Trail") && ++ticks % 2 == 0 && p.getDeltaMovement().horizontalDistanceSqr() > 0.004)
            mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0.01, 0);
    }

    static void hud(Minecraft mc, GuiGraphics g) {
        if (!crosshair || !mc.options.getCameraType().isFirstPerson()) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        int c = Nova.COLORS[Nova.color], s = Data.INSTANCE.crossSize;
        int shape = Data.INSTANCE.crossShape;
        if (shape == 0 || shape == 1) {
            g.fill(x - 2 - s, y, x - 2, y + 1, c);
            g.fill(x + 3, y, x + 3 + s, y + 1, c);
            g.fill(x, y - 2 - s, x + 1, y - 2, c);
            g.fill(x, y + 3, x + 1, y + 3 + s, c);
        }
        if (shape == 1 || shape == 2) g.fill(x - 1, y - 1, x + 2, y + 2, c);
        if (shape == 3) {
            g.fill(x - s, y - s, x + s + 1, y - s + 1, c);
            g.fill(x - s, y + s, x + s + 1, y + s + 1, c);
            g.fill(x - s, y - s, x - s + 1, y + s, c);
            g.fill(x + s, y - s, x + s + 1, y + s, c);
        }
    }
}
