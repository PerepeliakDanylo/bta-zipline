package com.bta.zipline.client;

import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.block.BlockLogicZiplineAnchor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelStandard;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.block.Block;
import net.minecraft.core.util.helper.Side;

@Environment(EnvType.CLIENT)
public class BlockModelZiplineAnchor extends BlockModelStandard<BlockLogicZiplineAnchor> {
    private final IconCoordinate texTop;
    private final IconCoordinate texBottom;
    private final IconCoordinate texSide;
    private final IconCoordinate texSideV;

    public BlockModelZiplineAnchor(Block<BlockLogicZiplineAnchor> block) {
        super(block);
        this.texTop = TextureRegistry.getTexture(ZiplineMod.MOD_ID + ":block/zipline_anchor_top");
        this.texBottom = TextureRegistry.getTexture(ZiplineMod.MOD_ID + ":block/zipline_anchor_bottom");
        this.texSide = TextureRegistry.getTexture(ZiplineMod.MOD_ID + ":block/zipline_anchor_side");
        this.texSideV = TextureRegistry.getTexture(ZiplineMod.MOD_ID + ":block/zipline_anchor_side_v");
        this.setTex(0, this.texSide, Side.sides);
        this.setTex(0, this.texTop, Side.TOP);
        this.setTex(0, this.texBottom, Side.BOTTOM);
        this.withCustomItemBounds(0.25, 0.0, 0.25, 0.75, 0.875, 0.75);
    }

    @Override
    public IconCoordinate getBlockTextureFromSideAndMetadata(Side side, int data) {
        switch (data) {
            case ZiplineMath.META_CEILING:
                if (side == Side.BOTTOM) return texTop;
                if (side == Side.TOP) return texBottom;
                return texSide;
            case ZiplineMath.META_WALL_NORTH:
                if (side == Side.SOUTH) return texTop;
                if (side == Side.NORTH) return texBottom;
                if (side == Side.EAST || side == Side.WEST) return texSideV;
                return texSide;
            case ZiplineMath.META_WALL_SOUTH:
                if (side == Side.NORTH) return texTop;
                if (side == Side.SOUTH) return texBottom;
                if (side == Side.EAST || side == Side.WEST) return texSideV;
                return texSide;
            case ZiplineMath.META_WALL_WEST:
                if (side == Side.EAST) return texTop;
                if (side == Side.WEST) return texBottom;
                return texSideV;
            case ZiplineMath.META_WALL_EAST:
                if (side == Side.WEST) return texTop;
                if (side == Side.EAST) return texBottom;
                return texSideV;
            case ZiplineMath.META_FLOOR:
            default:
                if (side == Side.TOP) return texTop;
                if (side == Side.BOTTOM) return texBottom;
                return texSide;
        }
    }
}
