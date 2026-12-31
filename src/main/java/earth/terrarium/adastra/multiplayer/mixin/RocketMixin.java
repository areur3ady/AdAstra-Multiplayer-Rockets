package earth.terrarium.adastra.multiplayer.mixin;

import earth.terrarium.adastra.common.config.AdAstraConfig;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.menus.PlanetsMenu;
import earth.terrarium.adastra.common.registry.ModDamageSources;
import earth.terrarium.adastra.multiplayer.AddonConfig;
import earth.terrarium.adastra.multiplayer.PassengerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mixin(Rocket.class)
public abstract class RocketMixin {

    @Unique
    private final Set<UUID> adastra_mr$soundStoppedPassengers = new HashSet<>();

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void adastra_mr$interact(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Rocket rocket = (Rocket) (Object) this;
        if (rocket.hasPassenger(player)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (rocket.isLaunching() || rocket.hasLaunched()) {
            return;
        }

        ItemStack handStack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            // Shift + Right-Click with a Lead unloads one non-player passenger if any are onboard
            boolean hasNonPlayer = rocket.getPassengers().stream().anyMatch(p -> !(p instanceof Player));
            if (handStack.is(Items.LEAD) && hasNonPlayer) {
                if (!rocket.level().isClientSide()) {
                    PassengerHelper.tryUnloadOneNonPlayerPassenger(rocket, player, handStack);
                    cir.setReturnValue(InteractionResult.CONSUME);
                } else {
                    cir.setReturnValue(InteractionResult.SUCCESS);
                }
            }
            return;
        }

        if (!rocket.level().isClientSide()) {
            // 1. If the player is actively holding leashed mobs/pets, board them instead of boarding the player
            if (PassengerHelper.tryBoardLeashedEntities(rocket, player)) {
                cir.setReturnValue(InteractionResult.CONSUME);
                return;
            }

            // 2. Friendly full-capacity message; otherwise fall through so the player boards normally
            AddonConfig cfg = AddonConfig.get();
            if (rocket.getPassengers().size() >= cfg.maxPassengers) {
                PassengerHelper.notifyActionBar(player, Component.translatable(
                    "message.adastra_multiplayer_rockets.rocket_full",
                    rocket.getPassengers().size(),
                    cfg.maxPassengers
                ));
                cir.setReturnValue(InteractionResult.CONSUME);
            }
        }
    }

    @Inject(method = "initiateLaunchSequence", at = @At("HEAD"), remap = false)
    private void adastra_mr$initiateLaunchSequence(CallbackInfo ci) {
        Rocket rocket = (Rocket) (Object) this;
        PassengerHelper.autoBoardFollowingPets(rocket);
    }

    @Inject(method = "getPassengerAttachmentPoint", at = @At("RETURN"), cancellable = true)
    private void adastra_mr$getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float scale, CallbackInfoReturnable<Vec3> cir) {
        Rocket rocket = (Rocket) (Object) this;
        Vec3 offset = PassengerHelper.computeRocketSeatOffset(rocket, entity);
        if (!offset.equals(Vec3.ZERO)) {
            cir.setReturnValue(cir.getReturnValue().add(offset));
        }
    }

    @Inject(method = "getDismountLocationForPassenger", at = @At("RETURN"), cancellable = true)
    private void adastra_mr$getDismountLocation(LivingEntity passenger, CallbackInfoReturnable<Vec3> cir) {
        Rocket rocket = (Rocket) (Object) this;
        cir.setReturnValue(PassengerHelper.computeDismountSpread(rocket, passenger, cir.getReturnValue()));
    }

    @Inject(method = "burnEntitiesUnderRocket", at = @At("HEAD"), cancellable = true, remap = false)
    private void adastra_mr$burnEntitiesUnderRocket(CallbackInfo ci) {
        Rocket rocket = (Rocket) (Object) this;
        if (!rocket.level().isClientSide()) {
            for (var entity : rocket.level().getEntitiesOfClass(
                LivingEntity.class,
                rocket.getBoundingBox().inflate(2, 30, 2).move(0, -37, 0),
                e -> true
            )) {
                if (rocket.hasPassenger(entity)) continue;
                entity.setRemainingFireTicks(10 * 20);
                entity.hurt(ModDamageSources.create(rocket.level(), ModDamageSources.ROCKET_FLAMES), 10);
            }
        }
        ci.cancel();
    }

    @Inject(method = "flightTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void adastra_mr$flightTickAtmosphere(CallbackInfo ci) {
        Rocket rocket = (Rocket) (Object) this;
        if (!rocket.level().isClientSide() && rocket.getY() >= AdAstraConfig.atmosphereLeave) {
            LivingEntity controlling = rocket.getControllingPassenger();
            if (controlling instanceof ServerPlayer pilot) {
                if (!(pilot.containerMenu instanceof PlanetsMenu)) {
                    rocket.openPlanetsScreen(pilot);
                }

                for (Entity passenger : rocket.getPassengers()) {
                    if (passenger instanceof ServerPlayer otherPlayer && otherPlayer != pilot) {
                        if (adastra_mr$soundStoppedPassengers.add(otherPlayer.getUUID())) {
                            PassengerHelper.stopRocketSoundForPlayer(otherPlayer);
                        }
                        if (rocket.tickCount % 40 == 0) {
                            PassengerHelper.notifyActionBar(otherPlayer, Component.translatable(
                                "message.adastra_multiplayer_rockets.waiting_for_pilot",
                                pilot.getDisplayName()
                            ));
                        }
                    }
                }
            } else {
                rocket.explode();
            }
            ci.cancel();
        }
    }
}
