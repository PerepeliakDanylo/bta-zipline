package com.bta.zipline;

import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.client.BlockModelZiplineAnchor;
import com.bta.zipline.client.EntityRendererZiplineCargo;
import com.bta.zipline.client.EntityRendererZiplineTrolley;
import com.bta.zipline.client.TileEntityRendererZiplineAnchor;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.minecraft.client.render.EntityRenderDispatcher;
import net.minecraft.client.render.TileEntityRenderDispatcher;
import net.minecraft.client.render.block.color.BlockColorDispatcher;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.item.model.ItemModelStandard;
import turniplabs.halplibe.helper.ModelHelper;
import turniplabs.halplibe.util.ModelEntrypoint;

public class ZiplineModels implements ModelEntrypoint {
    @Override
    public void initBlockModels(BlockModelDispatcher dispatcher) {
        ModelHelper.setBlockModel(ZiplineMod.ZIPLINE_ANCHOR, () -> new BlockModelZiplineAnchor(ZiplineMod.ZIPLINE_ANCHOR));
    }

    @Override
    public void initItemModels(ItemModelDispatcher dispatcher) {
        ModelHelper.setItemModel(ZiplineMod.ZIPLINE_CABLE, () ->
            new ItemModelStandard(ZiplineMod.ZIPLINE_CABLE, null)
                .setIcon(ZiplineMod.MOD_ID + ":item/zipline_cable")
        );
        ModelHelper.setItemModel(ZiplineMod.ZIPLINE_PULLEY, () ->
            new ItemModelStandard(ZiplineMod.ZIPLINE_PULLEY, null)
                .setIcon(ZiplineMod.MOD_ID + ":item/zipline_pulley")
        );
        ModelHelper.setItemModel(ZiplineMod.ZIPLINE_PULLEY_REINFORCED, () ->
            new ItemModelStandard(ZiplineMod.ZIPLINE_PULLEY_REINFORCED, null)
                .setIcon(ZiplineMod.MOD_ID + ":item/zipline_pulley_reinforced")
        );
        ModelHelper.setItemModel(ZiplineMod.ZIPLINE_WRENCH, () ->
            new ItemModelStandard(ZiplineMod.ZIPLINE_WRENCH, null)
                .setIcon(ZiplineMod.MOD_ID + ":item/zipline_wrench")
        );
    }

    @Override
    public void initEntityModels(EntityRenderDispatcher dispatcher) {
        ModelHelper.setEntityModel(EntityZiplineTrolley.class, EntityRendererZiplineTrolley::new);
        ModelHelper.setEntityModel(EntityZiplineCargo.class, EntityRendererZiplineCargo::new);
    }

    @Override
    public void initTileEntityModels(TileEntityRenderDispatcher dispatcher) {
        ModelHelper.setTileEntityModel(TileEntityZiplineAnchor.class, TileEntityRendererZiplineAnchor::new);
    }

    @Override
    public void initBlockColors(BlockColorDispatcher dispatcher) {
    }
}
