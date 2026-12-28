package earth.terrarium.adastra.multiplayer.mixin;

import earth.terrarium.adastra.common.entities.vehicles.Vehicle;
import earth.terrarium.adastra.common.network.packets.ServerboundVehicleControlPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(targets = "earth.terrarium.adastra.common.network.packets.ServerboundVehicleControlPacket$Type")
public abstract class ServerboundVehicleControlPacketTypeMixin {

    @Inject(
        method = "handle(Learth/terrarium/adastra/common/network/packets/ServerboundVehicleControlPacket;)Ljava/util/function/Consumer;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void adastra_mr$handleOnlyPilot(
        ServerboundVehicleControlPacket packet,
        CallbackInfoReturnable<Consumer<Player>> cir
    ) {
        cir.setReturnValue(player -> {
            if (player.getVehicle() instanceof Vehicle vehicle
                && vehicle.getControllingPassenger() == player) {
                vehicle.updateInput(
                    Mth.clamp(packet.xxa(), -1.0f, 1.0f),
                    Mth.clamp(packet.zza(), -1.0f, 1.0f)
                );
            }
        });
    }
}
