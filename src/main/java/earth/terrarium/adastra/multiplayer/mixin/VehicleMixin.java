package earth.terrarium.adastra.multiplayer.mixin;

import earth.terrarium.adastra.common.entities.vehicles.Lander;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.entities.vehicles.Vehicle;
import earth.terrarium.adastra.multiplayer.PassengerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Vehicle.class)
public abstract class VehicleMixin {

    @Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
    private void adastra_mr$getControllingPassenger(CallbackInfoReturnable<LivingEntity> cir) {
        Object self = this;
        if (self instanceof Rocket || self instanceof Lander) {
            cir.setReturnValue(PassengerHelper.findSpaceVehiclePilot((Vehicle) self));
        }
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void adastra_mr$interactLander(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Object self = this;
        if (!(self instanceof Lander lander)) {
            return;
        }
        if (lander.hasPassenger(player)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (player.isSecondaryUseActive()) {
            return;
        }
        if (lander.onGround()) {
            boolean hasNonPlayer = lander.getPassengers().stream().anyMatch(p -> !(p instanceof Player));
            ItemStack handStack = player.getItemInHand(hand);
            if (hasNonPlayer && (handStack.is(Items.LEAD) || lander.getPassengers().stream().noneMatch(p -> p instanceof Player))) {
                if (!lander.level().isClientSide()) {
                    PassengerHelper.tryUnloadOneNonPlayerPassenger(lander, player, handStack);
                }
                cir.setReturnValue(InteractionResult.SUCCESS);
            }
        }
    }
}
