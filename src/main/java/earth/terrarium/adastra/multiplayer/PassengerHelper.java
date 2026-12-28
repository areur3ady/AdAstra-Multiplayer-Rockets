package earth.terrarium.adastra.multiplayer;

import earth.terrarium.adastra.common.entities.vehicles.Lander;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.entities.vehicles.Vehicle;
import earth.terrarium.adastra.common.handlers.LaunchingDimensionHandler;
import earth.terrarium.adastra.common.registry.ModEntityTypes;
import earth.terrarium.adastra.common.registry.ModSoundEvents;
import earth.terrarium.adastra.common.utils.ModUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class PassengerHelper {

    private PassengerHelper() {}

    public static boolean isTamedPet(Entity entity) {
        if (entity instanceof TamableAnimal tamable) {
            return tamable.isTame();
        }
        if (entity instanceof AbstractHorse horse) {
            return horse.isTamed();
        }
        if (entity instanceof OwnableEntity ownable) {
            return ownable.getOwnerUUID() != null;
        }
        return false;
    }

    public static boolean isOwnedBy(Entity entity, UUID playerUuid) {
        if (entity instanceof OwnableEntity ownable) {
            return playerUuid.equals(ownable.getOwnerUUID());
        }
        return false;
    }

    public static boolean canBoardAsNonPlayer(Entity candidate) {
        if (!(candidate instanceof LivingEntity) || candidate instanceof Player) {
            return false;
        }
        AddonConfig cfg = AddonConfig.get();
        if (cfg.allowAnyMobWithLead) {
            return true;
        }
        return cfg.allowTamedPets && isTamedPet(candidate);
    }

    public static boolean canRideSpaceVehicle(Vehicle vehicle, Entity candidate) {
        AddonConfig cfg = AddonConfig.get();
        if (vehicle.getPassengers().size() >= cfg.maxPassengers) {
            return false;
        }
        if (candidate instanceof Player) {
            return true;
        }
        return canBoardAsNonPlayer(candidate);
    }

    public static boolean shouldProtectFromSpace(Entity entity) {
        // Never bypass space suit oxygen/temperature mechanics for players
        if (entity instanceof Player) {
            return false;
        }
        AddonConfig cfg = AddonConfig.get();
        if (cfg.protectPassengersInVehicles
            && (entity.getVehicle() instanceof Rocket || entity.getVehicle() instanceof Lander)) {
            return true;
        }
        return cfg.protectTamedPetsInSpace && isTamedPet(entity);
    }

    @Nullable
    public static LivingEntity findSpaceVehiclePilot(Vehicle vehicle) {
        for (Entity passenger : vehicle.getPassengers()) {
            if (passenger instanceof Player player) {
                return player;
            }
        }
        return null;
    }

    public static void notifyActionBar(Player player, Component message) {
        if (AddonConfig.get().showPassengerStatusMessages) {
            player.displayClientMessage(message, true);
        }
    }

    /**
     * Boards living entities currently leashed by the interacting player into the rocket.
     * Returns true if any leashed entities were detected (handled interaction).
     */
    public static boolean tryBoardLeashedEntities(Rocket rocket, Player player) {
        AddonConfig cfg = AddonConfig.get();
        List<LivingEntity> leashed = rocket.level().getEntitiesOfClass(
            LivingEntity.class,
            player.getBoundingBox().inflate(12.0),
            e -> e.isAlive()
                && !e.isPassenger()
                && e instanceof Leashable leashable
                && leashable.isLeashed()
                && player.equals(leashable.getLeashHolder())
        );

        if (leashed.isEmpty()) {
            return false;
        }

        // Prioritize tamed pets owned by the player
        leashed.sort(Comparator.comparingInt(e -> isOwnedBy(e, player.getUUID()) ? 0 : (isTamedPet(e) ? 1 : 2)));

        int boarded = 0;
        boolean hadDisallowed = false;
        boolean hitFull = false;

        for (LivingEntity mob : leashed) {
            if (!canBoardAsNonPlayer(mob)) {
                hadDisallowed = true;
                continue;
            }
            if (rocket.getPassengers().size() >= cfg.maxPassengers) {
                hitFull = true;
                break;
            }
            if (mob instanceof Leashable leashable && leashable.isLeashed()) {
                leashable.dropLeash();
            }
            if (mob instanceof TamableAnimal tamable) {
                tamable.setOrderedToSit(false);
            }
            if (mob.startRiding(rocket, true)) {
                boarded++;
            }
        }

        if (boarded > 0) {
            notifyActionBar(player, Component.translatable(
                "message.adastra_multiplayer_rockets.boarded_pets",
                boarded,
                rocket.getPassengers().size(),
                cfg.maxPassengers
            ));
        } else if (hitFull) {
            notifyActionBar(player, Component.translatable(
                "message.adastra_multiplayer_rockets.rocket_full",
                rocket.getPassengers().size(),
                cfg.maxPassengers
            ));
        } else if (hadDisallowed) {
            notifyActionBar(player, Component.translatable(
                "message.adastra_multiplayer_rockets.cannot_board_mob"
            ));
        }

        return true;
    }

    /**
     * Unloads one non-player passenger from a grounded vehicle (e.g. using a lead on a Rocket or right-clicking a landed Lander).
     */
    public static boolean tryUnloadOneNonPlayerPassenger(Vehicle vehicle, Player player, ItemStack handStack) {
        List<Entity> passengers = vehicle.getPassengers();
        Entity target = null;
        // Prefer the player's own pet first, then any non-player passenger
        for (int i = passengers.size() - 1; i >= 0; i--) {
            Entity p = passengers.get(i);
            if (!(p instanceof Player) && isOwnedBy(p, player.getUUID())) {
                target = p;
                break;
            }
        }
        if (target == null) {
            for (int i = passengers.size() - 1; i >= 0; i--) {
                Entity p = passengers.get(i);
                if (!(p instanceof Player)) {
                    target = p;
                    break;
                }
            }
        }
        if (target == null) {
            return false;
        }

        target.stopRiding();
        Vec3 exitPos = player.position().add(0, 0.25, 0);
        target.moveTo(exitPos.x, exitPos.y, exitPos.z, target.getYRot(), target.getXRot());
        target.fallDistance = 0;

        if (handStack.is(Items.LEAD) && target instanceof Leashable leashable && leashable.canBeLeashed()) {
            leashable.setLeashedTo(player, true);
            if (!player.getAbilities().instabuild) {
                handStack.shrink(1);
            }
        }

        notifyActionBar(player, Component.translatable(
            "message.adastra_multiplayer_rockets.unloaded_pet",
            target.getDisplayName()
        ));
        return true;
    }

    /**
     * Automatically boards nearby standing (non-sitting) tamed pets owned by any player currently inside the rocket.
     */
    public static void autoBoardFollowingPets(Rocket rocket) {
        if (rocket.level().isClientSide()) return;
        AddonConfig cfg = AddonConfig.get();
        if (!cfg.autoBoardFollowingPets || !cfg.allowTamedPets) return;
        if (rocket.getPassengers().size() >= cfg.maxPassengers) return;

        Set<UUID> playerUuids = new HashSet<>();
        List<Player> onboardPlayers = new ArrayList<>();
        for (Entity passenger : rocket.getPassengers()) {
            if (passenger instanceof Player player) {
                playerUuids.add(player.getUUID());
                onboardPlayers.add(player);
            }
        }
        if (playerUuids.isEmpty()) return;

        List<LivingEntity> candidates = rocket.level().getEntitiesOfClass(
            LivingEntity.class,
            rocket.getBoundingBox().inflate(cfg.autoBoardPetRadius),
            e -> e.isAlive()
                && !e.isPassenger()
                && isTamedPet(e)
                && isOwnedByAny(e, playerUuids)
                && !isSittingPet(e)
        );

        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(rocket)));

        int boarded = 0;
        for (LivingEntity pet : candidates) {
            if (rocket.getPassengers().size() >= cfg.maxPassengers) {
                break;
            }
            if (pet instanceof Leashable leashable && leashable.isLeashed()) {
                leashable.dropLeash();
            }
            if (pet.startRiding(rocket, true)) {
                boarded++;
            }
        }

        if (boarded > 0) {
            Component msg = Component.translatable(
                "message.adastra_multiplayer_rockets.auto_boarded_pets",
                boarded,
                rocket.getPassengers().size(),
                cfg.maxPassengers
            );
            for (Player p : onboardPlayers) {
                notifyActionBar(p, msg);
            }
        }
    }

    private static boolean isOwnedByAny(Entity entity, Set<UUID> uuids) {
        if (entity instanceof OwnableEntity ownable) {
            UUID owner = ownable.getOwnerUUID();
            return owner != null && uuids.contains(owner);
        }
        return false;
    }

    private static boolean isSittingPet(Entity entity) {
        if (entity instanceof TamableAnimal tamable) {
            return tamable.isOrderedToSit() || tamable.isInSittingPose();
        }
        return false;
    }

    public static Vec3 computeRocketSeatOffset(Rocket rocket, Entity passenger) {
        List<Entity> passengers = rocket.getPassengers();
        int count = passengers.size();
        if (count <= 1) {
            return Vec3.ZERO;
        }
        int idx = passengers.indexOf(passenger);
        if (idx < 0) {
            return Vec3.ZERO;
        }

        double angle = (2.0 * Math.PI * idx) / count;
        double radius = (passenger instanceof Player) ? 0.35 : 0.28;
        double yOffset = (passenger instanceof Player) ? 0.0 : -0.15;

        double localX = Math.cos(angle) * radius;
        double localZ = Math.sin(angle) * radius;
        float yawRad = -rocket.getYRot() * (float) (Math.PI / 180.0);
        return new Vec3(localX, yOffset, localZ).yRot(yawRad);
    }

    public static Vec3 computeDismountSpread(Vehicle vehicle, LivingEntity passenger, Vec3 baseLocation) {
        List<Entity> passengers = vehicle.getPassengers();
        if (passengers.size() <= 1) {
            return baseLocation;
        }
        int idx = passengers.indexOf(passenger);
        if (idx < 0) {
            idx = Math.abs(passenger.getUUID().hashCode()) % Math.max(2, passengers.size());
        }
        double angle = (2.0 * Math.PI * idx) / Math.max(2, passengers.size());
        double spread = 0.75;
        return baseLocation.add(Math.cos(angle) * spread, 0.0, Math.sin(angle) * spread);
    }

    public static void dismountOwnedPetsFromLander(Lander lander, Player player) {
        if (!AddonConfig.get().autoDismountPetsOnLanding) return;
        if (lander.level().isClientSide() || !lander.onGround()) return;

        boolean anyPlayerLeft = false;
        for (Entity p : lander.getPassengers()) {
            if (p instanceof Player) {
                anyPlayerLeft = true;
                break;
            }
        }

        List<Entity> toDismount = new ArrayList<>();
        for (Entity p : List.copyOf(lander.getPassengers())) {
            if (p instanceof Player) continue;
            if (isOwnedBy(p, player.getUUID()) || !anyPlayerLeft) {
                toDismount.add(p);
            }
        }

        if (toDismount.isEmpty()) return;

        int released = 0;
        for (int i = 0; i < toDismount.size(); i++) {
            Entity pet = toDismount.get(i);
            pet.stopRiding();
            double angle = (2.0 * Math.PI * i) / Math.max(1, toDismount.size());
            double dx = Math.cos(angle) * 1.1;
            double dz = Math.sin(angle) * 1.1;
            pet.moveTo(player.getX() + dx, player.getY() + 0.25, player.getZ() + dz, pet.getYRot(), pet.getXRot());
            pet.fallDistance = 0;
            released++;
        }

        if (released > 0) {
            notifyActionBar(player, Component.translatable(
                "message.adastra_multiplayer_rockets.pets_dismounted",
                released
            ));
        }
    }

    public static void stopRocketSoundForPlayer(ServerPlayer player) {
        var soundKey = BuiltInRegistries.SOUND_EVENT.getKey(ModSoundEvents.ROCKET.get());
        if (soundKey != null) {
            player.connection.send(new ClientboundStopSoundPacket(soundKey, SoundSource.AMBIENT));
        }
    }

    /**
     * Multi-passenger + pet aware replacement for ModUtils.land(ServerPlayer, ServerLevel, Vec3).
     */
    public static void performMultiPassengerLanding(ServerPlayer pilot, ServerLevel targetLevel, Vec3 pos) {
        Entity vehicle = pilot.getVehicle();

        if (!(vehicle instanceof Rocket rocket)) {
            pilot.stopRiding();
            pilot.moveTo(pos);
            ModUtils.teleportToDimension(pilot, targetLevel);
            return;
        }

        ServerLevel sourceLevel = (ServerLevel) rocket.level();
        List<Entity> rawPassengers = new ArrayList<>(rocket.getPassengers());
        if (!rawPassengers.contains(pilot)) {
            rawPassengers.add(0, pilot);
        }

        // Order: pilot first -> other players -> pets/mobs so pilot keeps controlling seat in Lander
        List<Entity> orderedPassengers = new ArrayList<>(rawPassengers.size());
        orderedPassengers.add(pilot);
        for (Entity e : rawPassengers) {
            if (e != pilot && e instanceof Player) {
                orderedPassengers.add(e);
            }
        }
        for (Entity e : rawPassengers) {
            if (e != pilot && !(e instanceof Player)) {
                orderedPassengers.add(e);
            }
        }

        // Record launch locations for all players and dismount everyone from the rocket
        for (Entity passenger : orderedPassengers) {
            if (passenger instanceof Player p && p != pilot) {
                LaunchingDimensionHandler.addSpawnLocation(p, sourceLevel);
            }
            passenger.stopRiding();
        }

        // Teleport all passengers to targetLevel BEFORE spawning the Lander so clients track it properly
        List<Entity> teleportedPassengers = new ArrayList<>(orderedPassengers.size());
        for (Entity passenger : orderedPassengers) {
            TeleportTransition transition = new TeleportTransition(
                targetLevel,
                pos,
                Vec3.ZERO,
                passenger.getYRot(),
                passenger.getXRot(),
                TeleportTransition.DO_NOTHING
            );
            Entity teleported = passenger.teleport(transition);
            if (teleported != null) {
                teleported.fallDistance = 0;
                if (teleported instanceof ServerPlayer sp) {
                    stopRocketSoundForPlayer(sp);
                }
                teleportedPassengers.add(teleported);
            }
        }

        // Create and populate the Lander in targetLevel
        Lander lander = ModEntityTypes.LANDER.get().create(targetLevel, EntitySpawnReason.LOAD);
        if (lander != null) {
            lander.setPos(pos);
            var rocketInventory = rocket.inventory();
            var landerInventory = lander.inventory();
            for (int i = 0; i < rocketInventory.getContainerSize(); i++) {
                landerInventory.setItem(i + 1, rocketInventory.getItem(i));
            }
            landerInventory.setItem(0, rocket.getDropStack());
            targetLevel.addFreshEntity(lander);

            for (Entity teleported : teleportedPassengers) {
                teleported.startRiding(lander, true);
            }
        }

        rocket.discard();
    }
}
