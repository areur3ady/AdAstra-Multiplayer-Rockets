package earth.terrarium.adastra.multiplayer;

import earth.terrarium.adastra.api.events.AdAstraEvents;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AdAstraMultiplayerRockets implements ModInitializer {

    public static final String MOD_ID = "adastra_multiplayer_rockets";
    public static final Logger LOGGER = LoggerFactory.getLogger("AdAstraMultiplayerRockets");

    @Override
    public void onInitialize() {
        AddonConfig.load();

        AdAstraEvents.EntityOxygenEvent.register((entity, hasOxygen) -> {
            if (hasOxygen) return true;
            return PassengerHelper.shouldProtectFromSpace(entity);
        });

        AdAstraEvents.HotTemperatureTickEvent.register((level, entity) ->
            !PassengerHelper.shouldProtectFromSpace(entity)
        );

        AdAstraEvents.ColdTemperatureTickEvent.register((level, entity) ->
            !PassengerHelper.shouldProtectFromSpace(entity)
        );

        AdAstraEvents.AcidRainTickEvent.register((level, entity) ->
            !PassengerHelper.shouldProtectFromSpace(entity)
        );

        LOGGER.info("Ad Astra: Multiplayer Rockets initialized (maxPassengers={}, allowTamedPets={}, protectTamedPetsInSpace={})",
            AddonConfig.get().maxPassengers,
            AddonConfig.get().allowTamedPets,
            AddonConfig.get().protectTamedPetsInSpace);
    }
}
