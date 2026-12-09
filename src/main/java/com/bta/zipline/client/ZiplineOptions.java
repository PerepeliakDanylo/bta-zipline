package com.bta.zipline.client;

import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.client.DependentOptionComponents.DependentBooleanOptionComponent;
import com.bta.zipline.client.DependentOptionComponents.DependentFloatOptionComponent;
import com.bta.zipline.client.DependentOptionComponents.DependentToggleableOptionComponent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.options.components.BooleanOptionComponent;
import net.minecraft.client.gui.options.components.FloatOptionComponent;
import net.minecraft.client.gui.options.components.KeyBindingComponent;
import net.minecraft.client.gui.options.components.OptionsCategory;
import net.minecraft.client.gui.options.components.ToggleableOptionComponent;
import net.minecraft.client.gui.options.data.OptionsPage;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.client.option.OptionRange;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.lang.I18n;

@Environment(EnvType.CLIENT)
public final class ZiplineOptions {
    private static OptionsPage page;

    private ZiplineOptions() {
    }

    public static synchronized OptionsPage getOrCreatePage() {
        if (page != null) {
            return page;
        }

        GameSettings gs = Minecraft.getMinecraft().gameSettings;

        OptionBoolean soundEnabled = new OptionBoolean(gs, "bta_zipline.soundEnabled", true);
        soundEnabled.value = ZiplineConfig.soundEnabled;
        soundEnabled.addCallback(opt -> {
            ZiplineConfig.soundEnabled = opt.value;
            ZiplineConfig.save();
        });

        OptionFloat soundVolume = new OptionFloat(gs, "bta_zipline.soundVolume", 0.75f);
        soundVolume.value = (float) Math.max(0.0, Math.min(1.0, ZiplineConfig.soundVolume));
        soundVolume.addCallback(opt -> {
            ZiplineConfig.soundVolume = Math.max(0.0, Math.min(1.0, opt.value));
            ZiplineConfig.save();
        });

        OptionBoolean chatMessages = new OptionBoolean(gs, "bta_zipline.chatMessages", true);
        chatMessages.value = ZiplineConfig.chatMessages;
        chatMessages.addCallback(opt -> {
            ZiplineConfig.chatMessages = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean particlesEnabled = new OptionBoolean(gs, "bta_zipline.particlesEnabled", true);
        particlesEnabled.value = ZiplineConfig.particlesEnabled;
        particlesEnabled.addCallback(opt -> {
            ZiplineConfig.particlesEnabled = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean allowHandSlide = new OptionBoolean(gs, "bta_zipline.allowHandSlide", true);
        allowHandSlide.value = ZiplineConfig.allowHandSlide;
        allowHandSlide.addCallback(opt -> {
            ZiplineConfig.allowHandSlide = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean handSlideDamage = new OptionBoolean(gs, "bta_zipline.handSlideDamage", true);
        handSlideDamage.value = ZiplineConfig.handSlideDamage;
        handSlideDamage.addCallback(opt -> {
            ZiplineConfig.handSlideDamage = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean impactDamage = new OptionBoolean(gs, "bta_zipline.impactDamage", false);
        impactDamage.value = ZiplineConfig.impactDamage;
        impactDamage.addCallback(opt -> {
            ZiplineConfig.impactDamage = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean pulleyDurability = new OptionBoolean(gs, "bta_zipline.pulleyDurability", false);
        pulleyDurability.value = ZiplineConfig.pulleyDurability;
        pulleyDurability.addCallback(opt -> {
            ZiplineConfig.pulleyDurability = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean wrenchDurability = new OptionBoolean(gs, "bta_zipline.wrenchDurability", false);
        wrenchDurability.value = ZiplineConfig.wrenchDurability;
        wrenchDurability.addCallback(opt -> {
            ZiplineConfig.wrenchDurability = opt.value;
            ZiplineConfig.save();
        });

        int initMaxCargo = Math.max(1, Math.min(5, ZiplineConfig.maxParkedCargo));
        OptionRange maxParkedCargo = new OptionRange(gs, "bta_zipline.maxParkedCargo", 3, 1, 5);
        maxParkedCargo.value = initMaxCargo;
        maxParkedCargo.addCallback(opt -> {
            ZiplineConfig.maxParkedCargo = opt.value;
            ZiplineConfig.save();
        });

        int initMaxTotalCargo = Math.max(1, Math.min(12, ZiplineConfig.maxTotalCargoPerCable));
        OptionRange maxTotalCargoPerCable = new OptionRange(gs, "bta_zipline.maxTotalCargoPerCable", 6, 1, 12);
        maxTotalCargoPerCable.value = initMaxTotalCargo;
        maxTotalCargoPerCable.addCallback(opt -> {
            ZiplineConfig.maxTotalCargoPerCable = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean allowStackedCargo = new OptionBoolean(gs, "bta_zipline.allowStackedCargo", true);
        allowStackedCargo.value = ZiplineConfig.allowStackedCargo;
        allowStackedCargo.addCallback(opt -> {
            ZiplineConfig.allowStackedCargo = opt.value;
            ZiplineConfig.save();
        });

        int initMaxCargoStack = Math.max(1, Math.min(64, ZiplineConfig.maxCargoItemStack));
        OptionRange maxCargoItemStack = new OptionRange(gs, "bta_zipline.maxCargoItemStack", 64, 1, 64);
        maxCargoItemStack.value = initMaxCargoStack;
        maxCargoItemStack.addCallback(opt -> {
            ZiplineConfig.maxCargoItemStack = Math.max(1, Math.min(64, opt.value));
            ZiplineConfig.save();
        });

        int initMountStart = Math.max(0, Math.min(1, ZiplineConfig.mountStartMode));
        OptionRange mountStartMode = new OptionRange(gs, "bta_zipline.mountStartMode", 0, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.mountStartMode." + this.value);
            }
        };
        mountStartMode.value = initMountStart;
        mountStartMode.addCallback(opt -> {
            ZiplineConfig.mountStartMode = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        int initRiderEndAction = Math.max(0, Math.min(1, ZiplineConfig.riderEndAction));
        OptionRange riderEndAction = new OptionRange(gs, "bta_zipline.riderEndAction", 0, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.riderEndAction." + this.value);
            }
        };
        riderEndAction.value = initRiderEndAction;
        riderEndAction.addCallback(opt -> {
            ZiplineConfig.riderEndAction = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        int initCargoArrival = Math.max(0, Math.min(1, ZiplineConfig.cargoArrivalMode));
        OptionRange cargoArrivalMode = new OptionRange(gs, "bta_zipline.cargoArrivalMode", 0, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.cargoArrivalMode." + this.value);
            }
        };
        cargoArrivalMode.value = initCargoArrival;
        cargoArrivalMode.addCallback(opt -> {
            ZiplineConfig.cargoArrivalMode = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        int initRiderArrival = Math.max(0, Math.min(1, ZiplineConfig.riderArrivalMode));
        OptionRange riderArrivalMode = new OptionRange(gs, "bta_zipline.riderArrivalMode", 0, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.riderArrivalMode." + this.value);
            }
        };
        riderArrivalMode.value = initRiderArrival;
        riderArrivalMode.addCallback(opt -> {
            ZiplineConfig.riderArrivalMode = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        OptionBoolean trolleySidestep = new OptionBoolean(gs, "bta_zipline.trolleySidestep", true);
        trolleySidestep.value = ZiplineConfig.trolleySidestep;
        trolleySidestep.addCallback(opt -> {
            ZiplineConfig.trolleySidestep = opt.value;
            ZiplineConfig.save();
        });

        int initDerailChance = Math.max(0, Math.min(3, ZiplineConfig.derailChance));
        OptionRange derailChance = new OptionRange(gs, "bta_zipline.derailChance", 0, 0, 3) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.derailChance." + this.value);
            }
        };
        derailChance.value = initDerailChance;
        derailChance.addCallback(opt -> {
            ZiplineConfig.derailChance = Math.max(0, Math.min(3, opt.value));
            ZiplineConfig.save();
        });

        OptionBoolean derailDropsPulley = new OptionBoolean(gs, "bta_zipline.derailDropsPulley", true);
        derailDropsPulley.value = ZiplineConfig.derailDropsPulley;
        derailDropsPulley.addCallback(opt -> {
            ZiplineConfig.derailDropsPulley = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean derailAffectsCargo = new OptionBoolean(gs, "bta_zipline.derailAffectsCargo", false);
        derailAffectsCargo.value = ZiplineConfig.derailAffectsCargo;
        derailAffectsCargo.addCallback(opt -> {
            ZiplineConfig.derailAffectsCargo = opt.value;
            ZiplineConfig.save();
        });

        int initStopMode = Math.max(0, Math.min(2, ZiplineConfig.stopMode));
        OptionRange stopMode = new OptionRange(gs, "bta_zipline.stopMode", 1, 0, 2) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.stopMode." + this.value);
            }
        };
        stopMode.value = initStopMode;
        stopMode.addCallback(opt -> {
            ZiplineConfig.stopMode = Math.max(0, Math.min(2, opt.value));
            ZiplineConfig.save();
        });

        int initStoppedDismount = Math.max(0, Math.min(1, ZiplineConfig.stoppedRiderDismount));
        OptionRange stoppedRiderDismount = new OptionRange(gs, "bta_zipline.stoppedRiderDismount", 1, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.stoppedRiderDismount." + this.value);
            }
        };
        stoppedRiderDismount.value = initStoppedDismount;
        stoppedRiderDismount.addCallback(opt -> {
            ZiplineConfig.stoppedRiderDismount = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        int initPullPassing = Math.max(0, Math.min(1, ZiplineConfig.pullPassingMode));
        OptionRange pullPassingMode = new OptionRange(gs, "bta_zipline.pullPassingMode", 0, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.pullPassingMode." + this.value);
            }
        };
        pullPassingMode.value = initPullPassing;
        pullPassingMode.addCallback(opt -> {
            ZiplineConfig.pullPassingMode = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        int initPulleyRelease = Math.max(0, Math.min(1, ZiplineConfig.pulleyReleaseMode));
        OptionRange pulleyReleaseMode = new OptionRange(gs, "bta_zipline.pulleyReleaseMode", 0, 0, 1) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.pulleyReleaseMode." + this.value);
            }
        };
        pulleyReleaseMode.value = initPulleyRelease;
        pulleyReleaseMode.addCallback(opt -> {
            ZiplineConfig.pulleyReleaseMode = Math.max(0, Math.min(1, opt.value));
            ZiplineConfig.save();
        });

        OptionBoolean rotatePulleyWithPlayer = new OptionBoolean(gs, "bta_zipline.rotatePulleyWithPlayer", true);
        rotatePulleyWithPlayer.value = ZiplineConfig.rotatePulleyWithPlayer;
        rotatePulleyWithPlayer.addCallback(opt -> {
            ZiplineConfig.rotatePulleyWithPlayer = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean showRiderHands = new OptionBoolean(gs, "bta_zipline.showRiderHands", true);
        showRiderHands.value = ZiplineConfig.showRiderHands;
        showRiderHands.addCallback(opt -> {
            ZiplineConfig.showRiderHands = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean realisticPhysics = new OptionBoolean(gs, "bta_zipline.realisticPhysics", true);
        realisticPhysics.value = ZiplineConfig.realisticPhysics;
        realisticPhysics.addCallback(opt -> {
            ZiplineConfig.realisticPhysics = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean fourSideAnchors = new OptionBoolean(gs, "bta_zipline.fourSideAnchors", true);
        fourSideAnchors.value = ZiplineConfig.fourSideAnchors;
        fourSideAnchors.addCallback(opt -> {
            ZiplineConfig.fourSideAnchors = opt.value;
            ZiplineConfig.save();
        });

        int initHubMax = Math.max(1, Math.min(12, ZiplineConfig.maxLinksPerAnchor));
        OptionRange maxLinksPerAnchor = new OptionRange(gs, "bta_zipline.maxLinksPerAnchor", 6, 1, 12);
        maxLinksPerAnchor.value = initHubMax;
        maxLinksPerAnchor.addCallback(opt -> {
            ZiplineConfig.maxLinksPerAnchor = opt.value;
            ZiplineConfig.save();
        });

        float initSpeedSlider = (float) Math.max(0.0, Math.min(1.0, (ZiplineConfig.maxSpeed - 0.50) / 1.00));
        OptionFloat maxSpeed = new OptionFloat(gs, "bta_zipline.maxSpeed", 0.45f) {
            @Override
            public String getDisplayStringValue() {
                int pct = (int) Math.round((0.50 + this.value * 1.00) * 100.0);
                return pct + "%";
            }
        };
        maxSpeed.value = initSpeedSlider;
        maxSpeed.addCallback(opt -> {
            ZiplineConfig.maxSpeed = Math.max(ZiplineConfig.minSpeed, 0.50 + opt.value * 1.00);
            ZiplineConfig.save();
        });

        float initSagSlider = (float) Math.max(0.0, Math.min(1.0, ZiplineConfig.cableSagFactor / 0.07));
        OptionFloat cableSag = new OptionFloat(gs, "bta_zipline.cableSag", 0.5f) {
            @Override
            public String getDisplayStringValue() {
                int pct = (int) Math.round(this.value * 100.0);
                if (pct <= 0) {
                    return I18n.getInstance().translateKey("options.off");
                }
                return pct + "%";
            }
        };
        cableSag.value = initSagSlider;
        cableSag.addCallback(opt -> {
            ZiplineConfig.cableSagFactor = opt.value * 0.07;
            ZiplineConfig.save();
        });

        int initLen = Math.max(16, Math.min(124, ZiplineConfig.maxCableLength));
        OptionRange maxCableLength = new OptionRange(gs, "bta_zipline.maxCableLength", 96, 16, 124) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKeyAndFormat("options.bta_zipline.blocks", this.value);
            }
        };
        maxCableLength.value = initLen;
        maxCableLength.addCallback(opt -> {
            ZiplineConfig.maxCableLength = opt.value;
            ZiplineConfig.save();
        });

        page = new OptionsPage("options.bta_zipline.title", new ItemStack(ZiplineMod.ZIPLINE_PULLEY))
            .withComponent(
                new OptionsCategory("options.bta_zipline.category.general")
                    .withComponent(new BooleanOptionComponent(soundEnabled))
                    .withComponent(new DependentFloatOptionComponent(soundVolume, () -> ZiplineConfig.soundEnabled))
                    .withComponent(new BooleanOptionComponent(chatMessages))
                    .withComponent(new BooleanOptionComponent(particlesEnabled))
                    .withComponent(new KeyBindingComponent(ZiplineKeybinds.getOrCreatePullKey()))
            )
            .withComponent(
                new OptionsCategory("options.bta_zipline.category.gameplay")
                    .withComponent(new BooleanOptionComponent(allowHandSlide))
                    .withComponent(new DependentBooleanOptionComponent(handSlideDamage, () -> ZiplineConfig.allowHandSlide))
                    .withComponent(new BooleanOptionComponent(impactDamage))
                    .withComponent(new BooleanOptionComponent(pulleyDurability))
                    .withComponent(new BooleanOptionComponent(wrenchDurability))
                    .withComponent(new ToggleableOptionComponent<>(maxParkedCargo))
                    .withComponent(new ToggleableOptionComponent<>(maxTotalCargoPerCable))
                    .withComponent(new BooleanOptionComponent(allowStackedCargo))
                    .withComponent(new DependentToggleableOptionComponent<>(maxCargoItemStack, () -> ZiplineConfig.allowStackedCargo))
                    .withComponent(new ToggleableOptionComponent<>(cargoArrivalMode))
                    .withComponent(new ToggleableOptionComponent<>(riderArrivalMode))
                    .withComponent(new ToggleableOptionComponent<>(mountStartMode))
                    .withComponent(new ToggleableOptionComponent<>(riderEndAction))
                    .withComponent(new BooleanOptionComponent(trolleySidestep))
                    .withComponent(new ToggleableOptionComponent<>(derailChance))
                    .withComponent(new DependentBooleanOptionComponent(derailDropsPulley, () -> ZiplineConfig.derailChance > 0))
                    .withComponent(new DependentBooleanOptionComponent(derailAffectsCargo, () -> ZiplineConfig.derailChance > 0))
                    .withComponent(new ToggleableOptionComponent<>(stopMode))
                    .withComponent(new DependentToggleableOptionComponent<>(stoppedRiderDismount, () -> ZiplineConfig.stopMode > 0 || ZiplineConfig.mountStartMode == 1 || ZiplineConfig.riderArrivalMode == 1 || ZiplineConfig.riderEndAction == 1))
                    .withComponent(new ToggleableOptionComponent<>(pullPassingMode))
                    .withComponent(new ToggleableOptionComponent<>(pulleyReleaseMode))
                    .withComponent(new BooleanOptionComponent(rotatePulleyWithPlayer))
                    .withComponent(new BooleanOptionComponent(showRiderHands))
            )
            .withComponent(
                new OptionsCategory("options.bta_zipline.category.physics")
                    .withComponent(new BooleanOptionComponent(realisticPhysics))
                    .withComponent(new BooleanOptionComponent(fourSideAnchors))
                    .withComponent(new DependentToggleableOptionComponent<>(maxLinksPerAnchor, () -> !ZiplineConfig.fourSideAnchors))
                    .withComponent(new FloatOptionComponent(maxSpeed))
                    .withComponent(new FloatOptionComponent(cableSag))
                    .withComponent(new ToggleableOptionComponent<>(maxCableLength))
            );

        return page;
    }
}
