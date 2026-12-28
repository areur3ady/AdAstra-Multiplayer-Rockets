package earth.terrarium.adastra.multiplayer.mixin;

import earth.terrarium.adastra.common.entities.vehicles.Lander;
import earth.terrarium.adastra.multiplayer.PassengerHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Lander.class)
public abstract class LanderMixin {

    @Inject(method = "getDismountLocationForPassenger", at = @At("RETURN"), cancellable = true)
    private void adastra_mr$getDismountLocation(LivingEntity passenger, CallbackInfoReturnable<Vec3> cir) {
        Lander lander = (Lander) (Object) this;
        cir.setReturnValue(PassengerHelper.computeDismountSpread(lander, passenger, cir.getReturnValue()));
    }
}
