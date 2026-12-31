package earth.terrarium.adastra.multiplayer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AddonConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("AdAstraMultiplayerRockets");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
        .getConfigDir()
        .resolve("adastra_multiplayer_rockets.json");

    private static AddonConfig INSTANCE = new AddonConfig();

    /** Maximum number of passengers (players + pets/mobs) per Rocket / Lander (1..64). */
    public int maxPassengers = 4;

    /** Allow tamed pets (wolves, cats, parrots, tamed horses, etc.) to ride rockets & landers. */
    public boolean allowTamedPets = true;

    /** Allow boarding any leashed living mob into a rocket when right-clicking with a lead. */
    public boolean allowAnyMobWithLead = false;

    /** Automatically board nearby standing (non-sitting) tamed pets belonging to onboard players when launch starts. */
    public boolean autoBoardFollowingPets = true;

    /** Search radius in blocks for auto-boarding following pets at launch. */
    public double autoBoardPetRadius = 6.0;

    /** Automatically dismount a player's tamed pets when the player exits a landed Lander. */
    public boolean autoDismountPetsOnLanding = true;

    /** Protect non-player passengers inside Rockets and Landers from lack of oxygen, extreme temperature, and acid rain. */
    public boolean protectPassengersInVehicles = true;

    /** Protect tamed pets from oxygen, extreme temperature, and acid rain damage on space dimensions. */
    public boolean protectTamedPetsInSpace = true;

    /** Show actionbar status tips when boarding pets, hitting capacity, or waiting for the pilot. */
    public boolean showPassengerStatusMessages = true;

    public static AddonConfig get() {
        return INSTANCE;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                AddonConfig loaded = GSON.fromJson(reader, AddonConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                }
            } catch (Exception e) {
                LOGGER.error("Failed to read config {}, using defaults", CONFIG_PATH, e);
                INSTANCE = new AddonConfig();
            }
        }
        INSTANCE.sanitize();
        save();
    }

    private void sanitize() {
        this.maxPassengers = Mth.clamp(this.maxPassengers, 1, 64);
        this.autoBoardPetRadius = Mth.clamp(this.autoBoardPetRadius, 1.0, 24.0);
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save config {}", CONFIG_PATH, e);
        }
    }
}
