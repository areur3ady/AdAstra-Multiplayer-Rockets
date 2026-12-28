package earth.terrarium.adastra.multiplayer.mixin;

import earth.terrarium.adastra.common.entities.vehicles.Lander;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.entities.vehicles.Vehicle;
import earth.terrarium.adastra.multiplayer.PassengerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "canAddPassenger", at = @At("HEAD"), cancellable = true)
    private void adastra_mr$canAddPassenger(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof Rocket || self instanceof Lander) {
            cir.setReturnValue(PassengerHelper.canRideSpaceVehicle((Vehicle) self, passenger));
        }
    }

    @Inject(method = "removePassenger", at = @At("TAIL"))
    private void adastra_mr$removePassenger(Entity passenger, CallbackInfo ci) {
        Object self = this;
        if (self instanceof Lander lander && passenger instanceof Player player) {
            PassengerHelper.dismountOwnedPetsFromLander(lander, player);
        }
    }
}
