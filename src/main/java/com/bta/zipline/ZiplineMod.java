package com.bta.zipline;

import com.bta.zipline.block.BlockLogicZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.entity.EntityZiplineTrolley;
import com.bta.zipline.item.ItemZiplineCable;
import com.bta.zipline.item.ItemZiplinePulley;
import com.bta.zipline.item.ItemZiplineWrench;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.item.Item;
import net.minecraft.core.sound.BlockSounds;
import net.minecraft.core.util.collection.NamespaceID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.helper.BlockBuilder;
import turniplabs.halplibe.helper.EntityHelper;
import turniplabs.halplibe.helper.ItemBuilder;
import turniplabs.halplibe.util.GameStartEntrypoint;

public class ZiplineMod implements ModInitializer, GameStartEntrypoint {
    public static final String MOD_ID = "bta_zipline";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Block<BlockLogicZiplineAnchor> ZIPLINE_ANCHOR;
    public static Item ZIPLINE_CABLE;
    public static Item ZIPLINE_PULLEY;
    public static Item ZIPLINE_WRENCH;
    public static Item ZIPLINE_PULLEY_REINFORCED;

    @Override
    public void onInitialize() {
        ZiplineConfig.setup();
        LOGGER.info("BTA Zipline initialized.");
    }

    @Override
    public void beforeGameStart() {
        ZIPLINE_ANCHOR = new BlockBuilder(MOD_ID)
            .setHardness(1.5f)
            .setResistance(4.0f)
            .setBlockSound(BlockSounds.WOOD)
            .setLightOpacity(0)
            .setUseInternalLight()
            .setImmovable()
            .setTags(BlockTags.MINEABLE_BY_AXE)
            .setTileEntity(TileEntityZiplineAnchor::new)
            .build("zipline_anchor", ZiplineConfig.nextBlockId(), BlockLogicZiplineAnchor::new);

        ZIPLINE_CABLE = new ItemBuilder(MOD_ID)
            .build(new ItemZiplineCable("zipline.cable", MOD_ID + ":item/zipline_cable", ZiplineConfig.nextItemId()));

        ZIPLINE_PULLEY = new ItemBuilder(MOD_ID)
            .build(new ItemZiplinePulley("zipline.pulley", MOD_ID + ":item/zipline_pulley", ZiplineConfig.nextItemId(), false));

        ZIPLINE_WRENCH = new ItemBuilder(MOD_ID)
            .build(new ItemZiplineWrench("zipline.wrench", MOD_ID + ":item/zipline_wrench", ZiplineConfig.nextItemId()));

        ZIPLINE_PULLEY_REINFORCED = new ItemBuilder(MOD_ID)
            .build(new ItemZiplinePulley("zipline.pulley_reinforced", MOD_ID + ":item/zipline_pulley_reinforced", ZiplineConfig.nextItemId(), true));

        EntityHelper.createTileEntity(
            TileEntityZiplineAnchor.class,
            NamespaceID.getPermanent(MOD_ID, "zipline_anchor")
        );
        EntityHelper.createEntity(
            EntityZiplineTrolley.class,
            NamespaceID.getPermanent(MOD_ID, "zipline_trolley"),
            "Zipline Trolley"
        );
        EntityHelper.createEntity(
            EntityZiplineCargo.class,
            NamespaceID.getPermanent(MOD_ID, "zipline_cargo"),
            "Zipline Cargo"
        );
    }

    @Override
    public void afterGameStart() {
    }
}
