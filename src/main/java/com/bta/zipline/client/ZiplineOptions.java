package com.bta.zipline.client;

import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.options.components.BooleanOptionComponent;
import net.minecraft.client.gui.options.components.FloatOptionComponent;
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

        OptionBoolean soundEnabled = new OptionBoolean(gs, "bta_zipline.soundEnabled", ZiplineConfig.soundEnabled);
        soundEnabled.addCallback(opt -> {
            ZiplineConfig.soundEnabled = opt.value;
            ZiplineConfig.save();
        });

        OptionFloat soundVolume = new OptionFloat(gs, "bta_zipline.soundVolume", (float) ZiplineConfig.soundVolume);
        soundVolume.addCallback(opt -> {
            ZiplineConfig.soundVolume = Math.max(0.0, Math.min(1.0, opt.value));
            ZiplineConfig.save();
        });

        OptionBoolean chatMessages = new OptionBoolean(gs, "bta_zipline.chatMessages", ZiplineConfig.chatMessages);
        chatMessages.addCallback(opt -> {
            ZiplineConfig.chatMessages = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean particlesEnabled = new OptionBoolean(gs, "bta_zipline.particlesEnabled", ZiplineConfig.particlesEnabled);
        particlesEnabled.addCallback(opt -> {
            ZiplineConfig.particlesEnabled = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean allowHandSlide = new OptionBoolean(gs, "bta_zipline.allowHandSlide", ZiplineConfig.allowHandSlide);
        allowHandSlide.addCallback(opt -> {
            ZiplineConfig.allowHandSlide = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean handSlideDamage = new OptionBoolean(gs, "bta_zipline.handSlideDamage", ZiplineConfig.handSlideDamage);
        handSlideDamage.addCallback(opt -> {
            ZiplineConfig.handSlideDamage = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean impactDamage = new OptionBoolean(gs, "bta_zipline.impactDamage", ZiplineConfig.impactDamage);
        impactDamage.addCallback(opt -> {
            ZiplineConfig.impactDamage = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean pulleyDurability = new OptionBoolean(gs, "bta_zipline.pulleyDurability", ZiplineConfig.pulleyDurability);
        pulleyDurability.addCallback(opt -> {
            ZiplineConfig.pulleyDurability = opt.value;
            ZiplineConfig.save();
        });

        int initMaxCargo = Math.max(1, Math.min(5, ZiplineConfig.maxParkedCargo));
        OptionRange maxParkedCargo = new OptionRange(gs, "bta_zipline.maxParkedCargo", initMaxCargo, 1, 5);
        maxParkedCargo.addCallback(opt -> {
            ZiplineConfig.maxParkedCargo = opt.value;
            ZiplineConfig.save();
        });

        int initStopMode = Math.max(0, Math.min(2, ZiplineConfig.stopMode));
        OptionRange stopMode = new OptionRange(gs, "bta_zipline.stopMode", initStopMode, 0, 2) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKey("options.bta_zipline.stopMode." + this.value);
            }
        };
        stopMode.addCallback(opt -> {
            ZiplineConfig.stopMode = Math.max(0, Math.min(2, opt.value));
            ZiplineConfig.save();
        });

        OptionBoolean rotatePulleyWithPlayer = new OptionBoolean(gs, "bta_zipline.rotatePulleyWithPlayer", ZiplineConfig.rotatePulleyWithPlayer);
        rotatePulleyWithPlayer.addCallback(opt -> {
            ZiplineConfig.rotatePulleyWithPlayer = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean realisticPhysics = new OptionBoolean(gs, "bta_zipline.realisticPhysics", ZiplineConfig.realisticPhysics);
        realisticPhysics.addCallback(opt -> {
            ZiplineConfig.realisticPhysics = opt.value;
            ZiplineConfig.save();
        });

        OptionBoolean fourSideAnchors = new OptionBoolean(gs, "bta_zipline.fourSideAnchors", ZiplineConfig.fourSideAnchors);
        fourSideAnchors.addCallback(opt -> {
            ZiplineConfig.fourSideAnchors = opt.value;
            ZiplineConfig.save();
        });

        int initHubMax = Math.max(1, Math.min(12, ZiplineConfig.maxLinksPerAnchor));
        OptionRange maxLinksPerAnchor = new OptionRange(gs, "bta_zipline.maxLinksPerAnchor", initHubMax, 1, 12);
        maxLinksPerAnchor.addCallback(opt -> {
            ZiplineConfig.maxLinksPerAnchor = opt.value;
            ZiplineConfig.save();
        });

        float initSpeedSlider = (float) Math.max(0.0, Math.min(1.0, (ZiplineConfig.maxSpeed - 0.50) / 1.00));
        OptionFloat maxSpeed = new OptionFloat(gs, "bta_zipline.maxSpeed", initSpeedSlider) {
            @Override
            public String getDisplayStringValue() {
                int pct = (int) Math.round((0.50 + this.value * 1.00) * 100.0);
                return pct + "%";
            }
        };
        maxSpeed.addCallback(opt -> {
            ZiplineConfig.maxSpeed = 0.50 + opt.value * 1.00;
            ZiplineConfig.save();
        });

        float initSagSlider = (float) Math.max(0.0, Math.min(1.0, ZiplineConfig.cableSagFactor / 0.07));
        OptionFloat cableSag = new OptionFloat(gs, "bta_zipline.cableSag", initSagSlider) {
            @Override
            public String getDisplayStringValue() {
                int pct = (int) Math.round(this.value * 100.0);
                if (pct <= 0) {
                    return I18n.getInstance().translateKey("options.off");
                }
                return pct + "%";
            }
        };
        cableSag.addCallback(opt -> {
            ZiplineConfig.cableSagFactor = opt.value * 0.07;
            ZiplineConfig.save();
        });

        int initLen = Math.max(16, Math.min(160, ZiplineConfig.maxCableLength));
        OptionRange maxCableLength = new OptionRange(gs, "bta_zipline.maxCableLength", initLen, 16, 160) {
            @Override
            public String getDisplayStringValue() {
                return I18n.getInstance().translateKeyAndFormat("options.bta_zipline.blocks", this.value);
            }
        };
        maxCableLength.addCallback(opt -> {
            ZiplineConfig.maxCableLength = opt.value;
            ZiplineConfig.save();
        });

        page = new OptionsPage("options.bta_zipline.title", new ItemStack(ZiplineMod.ZIPLINE_PULLEY))
            .withComponent(
                new OptionsCategory("options.bta_zipline.category.general")
                    .withComponent(new BooleanOptionComponent(soundEnabled))
                    .withComponent(new FloatOptionComponent(soundVolume))
                    .withComponent(new BooleanOptionComponent(chatMessages))
                    .withComponent(new BooleanOptionComponent(particlesEnabled))
            )
            .withComponent(
                new OptionsCategory("options.bta_zipline.category.gameplay")
                    .withComponent(new BooleanOptionComponent(allowHandSlide))
                    .withComponent(new BooleanOptionComponent(handSlideDamage))
                    .withComponent(new BooleanOptionComponent(impactDamage))
                    .withComponent(new BooleanOptionComponent(pulleyDurability))
                    .withComponent(new ToggleableOptionComponent<>(maxParkedCargo))
                    .withComponent(new ToggleableOptionComponent<>(stopMode))
                    .withComponent(new BooleanOptionComponent(rotatePulleyWithPlayer))
            )
            .withComponent(
                new OptionsCategory("options.bta_zipline.category.physics")
                    .withComponent(new BooleanOptionComponent(realisticPhysics))
                    .withComponent(new BooleanOptionComponent(fourSideAnchors))
                    .withComponent(new ToggleableOptionComponent<>(maxLinksPerAnchor))
                    .withComponent(new FloatOptionComponent(maxSpeed))
                    .withComponent(new FloatOptionComponent(cableSag))
                    .withComponent(new ToggleableOptionComponent<>(maxCableLength))
            );

        return page;
    }
}
