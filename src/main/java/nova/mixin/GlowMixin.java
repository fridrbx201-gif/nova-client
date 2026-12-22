package nova.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import nova.Nova;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class GlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void nova$mobEsp(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (e == nova.Fight.glow) cir.setReturnValue(true);
        else if (Nova.mobEsp && e instanceof LivingEntity && !(e instanceof Player)) cir.setReturnValue(true);
    }
}
