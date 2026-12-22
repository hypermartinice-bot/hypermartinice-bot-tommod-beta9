package de.tommod.mixin;

import de.tommod.duck.ArmState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements ArmState {
    @Unique
    private boolean tommod$right;
    @Unique
    private boolean tommod$left;

    @Override
    public boolean tommod$right() {
        return tommod$right;
    }

    @Override
    public boolean tommod$left() {
        return tommod$left;
    }

    @Override
    public void tommod$set(boolean right, boolean left) {
        tommod$right = right;
        tommod$left = left;
    }
}
