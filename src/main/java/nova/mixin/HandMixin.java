package nova.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import nova.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Unique private boolean nova$pushed;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void nova$before(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
            ItemStack item, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        nova$pushed = Style.handSpin || Style.lowHand;
        if (!nova$pushed) return;
        pose.pushPose();
        if (Style.lowHand) pose.translate(0f, -0.15f, 0f);
        if (Style.handSpin && swing > 0 && hand == InteractionHand.MAIN_HAND) {
            pose.translate(0.56f, -0.52f, -0.72f);
            pose.mulPose(Axis.ZP.rotationDegrees(swing * 360f));
            pose.translate(-0.56f, 0.52f, 0.72f);
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void nova$after(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
            ItemStack item, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        if (nova$pushed) pose.popPose();
        nova$pushed = false;
    }
}
