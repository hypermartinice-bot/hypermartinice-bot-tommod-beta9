package de.tommod.mixin;

import de.tommod.TotemHold;
import de.tommod.duck.ArmState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Liest für jedes Wesen aus, in welcher Hand ein Totem liegt. */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void tommod$totem(LivingEntity entity, LivingEntityRenderState state, float partialTick,
                              CallbackInfo info) {
        boolean[] arms = TotemHold.arms(entity);
        ((ArmState) (Object) state).tommod$set(arms[0], arms[1]);
    }
}
