package earth.terrarium.adastra.multiplayer.mixin;

import earth.terrarium.adastra.common.utils.ModUtils;
import earth.terrarium.adastra.multiplayer.PassengerHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModUtils.class)
public abstract class ModUtilsMixin {

    @Inject(method = "land", at = @At("HEAD"), cancellable = true, remap = false)
    private static void adastra_mr$land(ServerPlayer player, ServerLevel targetLevel, Vec3 pos, CallbackInfo ci) {
        PassengerHelper.performMultiPassengerLanding(player, targetLevel, pos);
        ci.cancel();
    }
}
