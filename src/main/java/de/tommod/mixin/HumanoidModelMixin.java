package de.tommod.mixin;

import de.tommod.TotemHold;
import de.tommod.duck.ArmState;
import de.tommod.duck.RaisedArm;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void tommod$totemArms(HumanoidRenderState state, CallbackInfo info) {
        TotemHold.SETUP.incrementAndGet();
        ArmState arms = (ArmState) (Object) state;
        if (arms.tommod$right() || arms.tommod$left()) {
            TotemHold.FLAGGED.incrementAndGet();
        }
        ((RaisedArm) (Object) rightArm).tommod$setRaised(arms.tommod$right());
        ((RaisedArm) (Object) leftArm).tommod$setRaised(arms.tommod$left());
    }
}
