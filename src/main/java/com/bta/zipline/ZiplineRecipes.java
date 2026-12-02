package com.bta.zipline;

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

        // Reinforced Zipline Pulley (x1): Steel + Gold + any Zipline Pulley (zero wear + speed boost)
        RecipeBuilder.Shaped(ZiplineMod.MOD_ID)
            .setShape(" S ", "GPG", " S ")
            .addInput('S', Items.INGOT_STEEL)
            .addInput('G', Items.INGOT_GOLD)
            .addInput('P', new ItemStack(ZiplineMod.ZIPLINE_PULLEY, 1, -1))
            .create("zipline_pulley_reinforced", new ItemStack(ZiplineMod.ZIPLINE_PULLEY_REINFORCED, 1));
    }
}
