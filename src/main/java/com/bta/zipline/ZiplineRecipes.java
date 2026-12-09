package com.bta.zipline;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import turniplabs.halplibe.helper.RecipeBuilder;
import turniplabs.halplibe.util.RecipeEntrypoint;

public class ZiplineRecipes implements RecipeEntrypoint {
    @Override
    public void initNamespaces() {
        RecipeBuilder.initNameSpace(ZiplineMod.MOD_ID);
    }

    @Override
    public void onRecipesReady() {
        // Zipline Anchor (x2): Iron Ingot + any wood planks
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape(" I ", "PIP", " P ")
            .addInput('I', Items.INGOT_IRON)
            .addInput('P', "minecraft:planks")
            .create("zipline_anchor", new ItemStack(ZiplineMod.ZIPLINE_ANCHOR, 2));

        // Zipline Cable (x2): String + Iron Ingot
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("SIS", "SSS")
            .addInput('S', Items.STRING)
            .addInput('I', Items.INGOT_IRON)
            .create("zipline_cable", new ItemStack(ZiplineMod.ZIPLINE_CABLE, 2));

        // Zipline Pulley (x1): Iron Ingot + Sticks + Leather
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape(" I ", "S S", "L L")
            .addInput('I', Items.INGOT_IRON)
            .addInput('S', Items.STICK)
            .addInput('L', Items.LEATHER)
            .create("zipline_pulley", new ItemStack(ZiplineMod.ZIPLINE_PULLEY, 1));

        // Zipline Tensioner Wrench (x1): Iron Ingots + Stick
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("I I", " I ", " S ")
            .addInput('I', Items.INGOT_IRON)
            .addInput('S', Items.STICK)
            .create("zipline_wrench", new ItemStack(ZiplineMod.ZIPLINE_WRENCH, 1));

        // Reinforced Zipline Pulley (x1): Steel + Gold + any Zipline Pulley
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape(" S ", "GPG", " S ")
            .addInput('S', Items.INGOT_STEEL)
            .addInput('G', Items.INGOT_GOLD)
            .addInput('P', new ItemStack(ZiplineMod.ZIPLINE_PULLEY, 1, -1))
            .create("zipline_pulley_reinforced", new ItemStack(ZiplineMod.ZIPLINE_PULLEY_REINFORCED, 1));

        // Double Zipline Pulley (x1): Dual-hook bridge carrier
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("III", "P P")
            .addInput('I', Items.INGOT_IRON)
            .addInput('P', new ItemStack(ZiplineMod.ZIPLINE_PULLEY, 1, -1))
            .create("zipline_pulley_double", new ItemStack(ZiplineMod.ZIPLINE_PULLEY_DOUBLE, 1));

        // Reinforced Double Zipline Pulley (x1): Upgrade from Double OR combine 2 Reinforced Pulleys
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape(" S ", "GPG", " S ")
            .addInput('S', Items.INGOT_STEEL)
            .addInput('G', Items.INGOT_GOLD)
            .addInput('P', new ItemStack(ZiplineMod.ZIPLINE_PULLEY_DOUBLE, 1, -1))
            .create("zipline_pulley_double_reinforced_upgrade", new ItemStack(ZiplineMod.ZIPLINE_PULLEY_DOUBLE_REINFORCED, 1));

        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("SGS", "P P")
            .addInput('S', Items.INGOT_STEEL)
            .addInput('G', Items.INGOT_GOLD)
            .addInput('P', ZiplineMod.ZIPLINE_PULLEY_REINFORCED)
            .create("zipline_pulley_double_reinforced", new ItemStack(ZiplineMod.ZIPLINE_PULLEY_DOUBLE_REINFORCED, 1));

        // Zipline Magnet (x1): Horseshoe Magnet in BTA style
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("R R", "I I", "IGI")
            .addInput('R', Items.DUST_REDSTONE)
            .addInput('I', Items.INGOT_IRON)
            .addInput('G', Items.INGOT_GOLD)
            .create("zipline_magnet", new ItemStack(ZiplineMod.ZIPLINE_MAGNET, 1));

        // 3 Cargo Bundles (2x2 pack & lossless shapeless unpack)
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("XX", "XX")
            .addInput('X', Blocks.TORCH_COAL)
            .create("bundle_torch", new ItemStack(ZiplineMod.BUNDLE_TORCH, 1));
        RecipeBuilder.Shapeless(ZiplineMod.MOD_ID)
            .addInput(ZiplineMod.BUNDLE_TORCH)
            .create("unbundle_torch", new ItemStack(Blocks.TORCH_COAL, 4));

        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("XX", "XX")
            .addInput('X', Blocks.TORCH_REDSTONE_ACTIVE)
            .create("bundle_redstone_torch", new ItemStack(ZiplineMod.BUNDLE_REDSTONE_TORCH, 1));
        RecipeBuilder.Shapeless(ZiplineMod.MOD_ID)
            .addInput(ZiplineMod.BUNDLE_REDSTONE_TORCH)
            .create("unbundle_redstone_torch", new ItemStack(Blocks.TORCH_REDSTONE_ACTIVE, 4));

        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape("XX", "XX")
            .addInput('X', Items.STICK)
            .create("bundle_stick", new ItemStack(ZiplineMod.BUNDLE_STICK, 1));
        RecipeBuilder.Shapeless(ZiplineMod.MOD_ID)
            .addInput(ZiplineMod.BUNDLE_STICK)
            .create("unbundle_stick", new ItemStack(Items.STICK, 4));
    }
}
