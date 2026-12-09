package com.bta.zipline;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.util.TomlConfigHandler;
import turniplabs.halplibe.util.toml.Toml;

import java.io.File;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

public class ZiplineConfig {
    public static final Logger LOGGER = LoggerFactory.getLogger(ZiplineMod.MOD_ID);

    private static TomlConfigHandler cfg;
    private static final String CAT_IDS = "general";
    private static final String CAT_AUDIO = "audio";
    private static final String CAT_GAMEPLAY = "gameplay";
    private static final String CAT_PHYSICS = "physics";

    private static int blockIDStart = 4200;
    private static int itemIDStart = 31000;
    private static int nextBlockId = 4200;
    private static int nextItemId = 31000;

    // Audio & UI
    public static boolean soundEnabled = true;
    public static double soundVolume = 0.75;
    public static boolean chatMessages = true;
    public static boolean particlesEnabled = true;

    // Gameplay
    public static boolean allowHandSlide = true;
    public static boolean handSlideDamage = true;
    public static boolean impactDamage = false;
    public static boolean pulleyDurability = false;
    public static boolean wrenchDurability = false;
    public static int maxParkedCargo = 3;
    public static int maxTotalCargoPerCable = 6;
    public static boolean allowStackedCargo = true;
    public static int maxCargoItemStack = 64;
    public static boolean trolleySidestep = true;
    public static int derailChance = 0; // 0 = Off, 1 = Rare, 2 = Moderate, 3 = Risky
    public static boolean derailDropsPulley = true;
    public static boolean derailAffectsCargo = false;
    public static int stopMode = 1; // 0 = Never, 1 = Gentle Slopes Only, 2 = Always
    public static boolean rotatePulleyWithPlayer = true;
    public static boolean showRiderHands = true;
    public static int riderEndAction = 0; // 0 = Auto-Dismount, 1 = Stop at End
    public static int mountStartMode = 0; // 0 = Auto-Start, 1 = Hold Still
    public static int stoppedRiderDismount = 1; // 0 = Coast, 1 = Stay
    public static int cargoArrivalMode = 0; // 0 = Join Queue, 1 = Pass to Anchor
    public static int riderArrivalMode = 0; // 0 = Pass to Anchor, 1 = Stop at Queue
    public static int pullPassingMode = 0; // 0 = Pass Through, 1 = Push Along
    public static int pulleyReleaseMode = 0; // 0 = Snap to Queue, 1 = Stop Anywhere

    // Physics
    public static boolean realisticPhysics = true;
    public static boolean fourSideAnchors = true;
    public static int maxCableLength = 96;
    public static double minSpeed = 0.28;
    public static double maxSpeed = 0.95;
    public static double gravityAccel = 0.045;
    public static double cableSagFactor = 0.035;
    public static int maxLinksPerAnchor = 6;

    public static void setup() {
        Toml props = new Toml("BTA Zipline Configuration");
        props.addCategory(CAT_IDS)
            .addEntry("blockIDStart", blockIDStart)
            .addEntry("itemIDStart", itemIDStart);
        props.addCategory(CAT_AUDIO)
            .addEntry("soundEnabled", soundEnabled)
            .addEntry("soundVolume", soundVolume)
            .addEntry("chatMessages", chatMessages)
            .addEntry("particlesEnabled", particlesEnabled);
        props.addCategory(CAT_GAMEPLAY)
            .addEntry("allowHandSlide", allowHandSlide)
            .addEntry("handSlideDamage", handSlideDamage)
            .addEntry("impactDamage", impactDamage)
            .addEntry("pulleyDurability", pulleyDurability)
            .addEntry("wrenchDurability", wrenchDurability)
            .addEntry("maxParkedCargo", maxParkedCargo)
            .addEntry("maxTotalCargoPerCable", maxTotalCargoPerCable)
            .addEntry("allowStackedCargo", allowStackedCargo)
            .addEntry("maxCargoItemStack", maxCargoItemStack)
            .addEntry("trolleySidestep", trolleySidestep)
            .addEntry("derailChance", derailChance)
            .addEntry("derailDropsPulley", derailDropsPulley)
            .addEntry("derailAffectsCargo", derailAffectsCargo)
            .addEntry("stopMode", stopMode)
            .addEntry("mountStartMode", mountStartMode)
            .addEntry("riderEndAction", riderEndAction)
            .addEntry("stoppedRiderDismount", stoppedRiderDismount)
            .addEntry("cargoArrivalMode", cargoArrivalMode)
            .addEntry("riderArrivalMode", riderArrivalMode)
            .addEntry("pullPassingMode", pullPassingMode)
            .addEntry("pulleyReleaseMode", pulleyReleaseMode)
            .addEntry("rotatePulleyWithPlayer", rotatePulleyWithPlayer)
            .addEntry("showRiderHands", showRiderHands);
        props.addCategory(CAT_PHYSICS)
            .addEntry("realisticPhysics", realisticPhysics)
            .addEntry("fourSideAnchors", fourSideAnchors)
            .addEntry("maxCableLength", maxCableLength)
            .addEntry("minSpeed", minSpeed)
            .addEntry("maxSpeed", maxSpeed)
            .addEntry("gravityAccel", gravityAccel)
            .addEntry("cableSagFactor", cableSagFactor)
            .addEntry("maxLinksPerAnchor", maxLinksPerAnchor);

        cfg = new TomlConfigHandler(ZiplineMod.MOD_ID, props);
        if (cfg.getConfigFile().exists()) {
            cfg.loadConfig();
        } else {
            try {
                if (cfg.getConfigFile().getParentFile() != null) {
                    cfg.getConfigFile().getParentFile().mkdirs();
                }
                cfg.getConfigFile().createNewFile();
            } catch (Exception e) {
                throw new RuntimeException("Failed to create bta_zipline config", e);
            }
            cfg.writeConfig();
        }

        blockIDStart = getInt(CAT_IDS + ".blockIDStart", 4200);
        itemIDStart = getInt(CAT_IDS + ".itemIDStart", 31000);
        nextBlockId = blockIDStart;
        nextItemId = itemIDStart;

        soundEnabled = getBoolean(CAT_AUDIO + ".soundEnabled", true);
        soundVolume = Math.max(0.0, Math.min(1.0, getDouble(CAT_AUDIO + ".soundVolume", 0.75)));
        chatMessages = getBoolean(CAT_AUDIO + ".chatMessages", true);
        particlesEnabled = getBoolean(CAT_AUDIO + ".particlesEnabled", true);

        allowHandSlide = getBoolean(CAT_GAMEPLAY + ".allowHandSlide", true);
        handSlideDamage = getBoolean(CAT_GAMEPLAY + ".handSlideDamage", true);
        impactDamage = getBoolean(CAT_GAMEPLAY + ".impactDamage", false);
        pulleyDurability = getBoolean(CAT_GAMEPLAY + ".pulleyDurability", false);
        wrenchDurability = getBoolean(CAT_GAMEPLAY + ".wrenchDurability", false);
        maxParkedCargo = Math.max(1, Math.min(5, getInt(CAT_GAMEPLAY + ".maxParkedCargo", 3)));
        maxTotalCargoPerCable = Math.max(1, Math.min(12, getInt(CAT_GAMEPLAY + ".maxTotalCargoPerCable", 6)));
        allowStackedCargo = getBoolean(CAT_GAMEPLAY + ".allowStackedCargo", true);
        maxCargoItemStack = Math.max(1, Math.min(64, getInt(CAT_GAMEPLAY + ".maxCargoItemStack", 64)));
        trolleySidestep = getBoolean(CAT_GAMEPLAY + ".trolleySidestep", true);
        derailChance = Math.max(0, Math.min(3, getInt(CAT_GAMEPLAY + ".derailChance", 0)));
        derailDropsPulley = getBoolean(CAT_GAMEPLAY + ".derailDropsPulley", true);
        derailAffectsCargo = getBoolean(CAT_GAMEPLAY + ".derailAffectsCargo", false);
        stopMode = Math.max(0, Math.min(2, getInt(CAT_GAMEPLAY + ".stopMode", 1)));
        mountStartMode = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".mountStartMode", 0)));
        riderEndAction = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".riderEndAction", 0)));
        stoppedRiderDismount = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".stoppedRiderDismount", 1)));
        cargoArrivalMode = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".cargoArrivalMode", 0)));
        riderArrivalMode = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".riderArrivalMode", 0)));
        pullPassingMode = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".pullPassingMode", 0)));
        pulleyReleaseMode = Math.max(0, Math.min(1, getInt(CAT_GAMEPLAY + ".pulleyReleaseMode", 0)));
        rotatePulleyWithPlayer = getBoolean(CAT_GAMEPLAY + ".rotatePulleyWithPlayer", true);
        showRiderHands = getBoolean(CAT_GAMEPLAY + ".showRiderHands", true);

        realisticPhysics = getBoolean(CAT_PHYSICS + ".realisticPhysics", true);
        fourSideAnchors = getBoolean(CAT_PHYSICS + ".fourSideAnchors", true);
        maxCableLength = Math.max(16, Math.min(124, getInt(CAT_PHYSICS + ".maxCableLength", 96)));
        minSpeed = Math.max(0.10, Math.min(0.60, getDouble(CAT_PHYSICS + ".minSpeed", 0.28)));
        maxSpeed = Math.max(Math.max(0.50, minSpeed), Math.min(1.50, getDouble(CAT_PHYSICS + ".maxSpeed", 0.95)));
        gravityAccel = Math.max(0.01, Math.min(0.15, getDouble(CAT_PHYSICS + ".gravityAccel", 0.045)));
        cableSagFactor = Math.max(0.0, Math.min(0.07, getDouble(CAT_PHYSICS + ".cableSagFactor", 0.035)));
        maxLinksPerAnchor = Math.max(1, Math.min(12, getInt(CAT_PHYSICS + ".maxLinksPerAnchor", 6)));
    }

    public static synchronized void save() {
        if (cfg == null || cfg.getConfigFile() == null) {
            return;
        }
        File file = cfg.getConfigFile();
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("# BTA Zipline Configuration\n\n");
        sb.append("[general]\n");
        sb.append("blockIDStart = ").append(blockIDStart).append('\n');
        sb.append("itemIDStart = ").append(itemIDStart).append("\n\n");

        sb.append("[audio]\n");
        sb.append("soundEnabled = ").append(soundEnabled).append('\n');
        sb.append(String.format(Locale.ROOT, "soundVolume = %.3f%n", soundVolume));
        sb.append("chatMessages = ").append(chatMessages).append('\n');
        sb.append("particlesEnabled = ").append(particlesEnabled).append("\n\n");

        sb.append("[gameplay]\n");
        sb.append("allowHandSlide = ").append(allowHandSlide).append('\n');
        sb.append("handSlideDamage = ").append(handSlideDamage).append('\n');
        sb.append("impactDamage = ").append(impactDamage).append('\n');
        sb.append("pulleyDurability = ").append(pulleyDurability).append('\n');
        sb.append("wrenchDurability = ").append(wrenchDurability).append('\n');
        sb.append("maxParkedCargo = ").append(maxParkedCargo).append('\n');
        sb.append("maxTotalCargoPerCable = ").append(maxTotalCargoPerCable).append('\n');
        sb.append("allowStackedCargo = ").append(allowStackedCargo).append('\n');
        sb.append("maxCargoItemStack = ").append(maxCargoItemStack).append('\n');
        sb.append("trolleySidestep = ").append(trolleySidestep).append('\n');
        sb.append("derailChance = ").append(derailChance).append('\n');
        sb.append("derailDropsPulley = ").append(derailDropsPulley).append('\n');
        sb.append("derailAffectsCargo = ").append(derailAffectsCargo).append('\n');
        sb.append("stopMode = ").append(stopMode).append('\n');
        sb.append("mountStartMode = ").append(mountStartMode).append('\n');
        sb.append("riderEndAction = ").append(riderEndAction).append('\n');
        sb.append("stoppedRiderDismount = ").append(stoppedRiderDismount).append('\n');
        sb.append("cargoArrivalMode = ").append(cargoArrivalMode).append('\n');
        sb.append("riderArrivalMode = ").append(riderArrivalMode).append('\n');
        sb.append("pullPassingMode = ").append(pullPassingMode).append('\n');
        sb.append("pulleyReleaseMode = ").append(pulleyReleaseMode).append('\n');
        sb.append("rotatePulleyWithPlayer = ").append(rotatePulleyWithPlayer).append('\n');
        sb.append("showRiderHands = ").append(showRiderHands).append("\n\n");

        sb.append("[physics]\n");
        sb.append("realisticPhysics = ").append(realisticPhysics).append('\n');
        sb.append("fourSideAnchors = ").append(fourSideAnchors).append('\n');
        sb.append("maxCableLength = ").append(maxCableLength).append('\n');
        sb.append(String.format(Locale.ROOT, "minSpeed = %.3f%n", minSpeed));
        sb.append(String.format(Locale.ROOT, "maxSpeed = %.3f%n", maxSpeed));
        sb.append(String.format(Locale.ROOT, "gravityAccel = %.3f%n", gravityAccel));
        sb.append(String.format(Locale.ROOT, "cableSagFactor = %.4f%n", cableSagFactor));
        sb.append("maxLinksPerAnchor = ").append(maxLinksPerAnchor).append('\n');

        try (Writer writer = new OutputStreamWriter(Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8)) {
            writer.write(sb.toString());
        } catch (Exception e) {
            LOGGER.warn("Failed to save bta_zipline config", e);
        }
    }

    public static float getEffectiveVolume(float baseVolume) {
        if (!soundEnabled || soundVolume <= 0.001) {
            return 0.0f;
        }
        return (float) (baseVolume * soundVolume);
    }

    public static int nextBlockId() {
        return nextBlockId++;
    }

    public static int nextItemId() {
        return nextItemId++;
    }

    private static int getInt(String key, int def) {
        try {
            return cfg.getInt(key);
        } catch (Exception ignored) {
            return def;
        }
    }

    private static double getDouble(String key, double def) {
        try {
            return cfg.getDouble(key);
        } catch (Exception ignored) {
            return def;
        }
    }

    private static boolean getBoolean(String key, boolean def) {
        try {
            return cfg.getBoolean(key);
        } catch (Exception ignored) {
            return def;
        }
    }
}
