package com.bta.zipline.client;

import com.bta.zipline.ZiplineMod;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

import java.lang.reflect.Method;

@Environment(EnvType.CLIENT)
public final class ZiplineHandsCompat {
    public enum GripMode {
        BOTH_HANDS,
        LEFT_HAND,
        RIGHT_HAND,
        HEAD_GRIP
    }

    private static boolean lookupAttempted = false;
    private static Method getOffhandMethod = null;
    private static Method getLeftHandOptMethod = null;
    private static Method getSwapPriorityOptMethod = null;
    private static Method getUseWhenEmptyOptMethod = null;

    private ZiplineHandsCompat() {
    }

    private static void ensureInit() {
        if (lookupAttempted) {
            return;
        }
        lookupAttempted = true;
        try {
            Class<?> offhandCls = Class.forName("com.sajmonoriginal.betterwithhands.util.OffhandCapable");
            getOffhandMethod = offhandCls.getMethod("betterWithHands$getOffhandItem");
        } catch (Throwable ignored) {
            getOffhandMethod = null;
        }
        try {
            Class<?> optCls = Class.forName("com.sajmonoriginal.betterwithhands.option.BetterWithHandsOptions");
            getLeftHandOptMethod = optCls.getMethod("betterWithHands$getLeftHandMode");
            getSwapPriorityOptMethod = optCls.getMethod("betterWithHands$getSwapHandPriority");
            getUseWhenEmptyOptMethod = optCls.getMethod("betterWithHands$getUseOffhandWhenMainEmpty");
        } catch (Throwable ignored) {
            getLeftHandOptMethod = null;
            getSwapPriorityOptMethod = null;
            getUseWhenEmptyOptMethod = null;
        }
        if (getOffhandMethod != null) {
            ZiplineMod.LOGGER.info("Detected Better With Hands: enabled offhand priority & grip visuals.");
        }
    }

    public static ItemStack getOffhandItem(Player player) {
        if (player == null || player.inventory == null) {
            return null;
        }
        ensureInit();
        if (getOffhandMethod == null) {
            return null;
        }
        try {
            Object res = getOffhandMethod.invoke(player.inventory);
            return (res instanceof ItemStack) ? (ItemStack) res : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean readClientBoolOption(Method getter) {
        ensureInit();
        if (getter == null) {
            return false;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.gameSettings == null) {
                return false;
            }
            Object opt = getter.invoke(mc.gameSettings);
            if (opt instanceof OptionBoolean) {
                return ((OptionBoolean) opt).value;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean isLeftHandMode() {
        return readClientBoolOption(getLeftHandOptMethod);
    }

    public static boolean isOffhandPrioritizedClient(Player player) {
        if (player == null || player.inventory == null) {
            return false;
        }
        ItemStack off = getOffhandItem(player);
        if (off == null || off.stackSize <= 0) {
            return false;
        }
        if (readClientBoolOption(getSwapPriorityOptMethod)) {
            return true;
        }
        ItemStack main = player.getHeldItem();
        return readClientBoolOption(getUseWhenEmptyOptMethod) && (main == null || main.stackSize <= 0);
    }

    public static GripMode getGripMode(Player player) {
        return getGripMode(player, null);
    }

    public static GripMode getGripMode(Player player, EntityZiplineTrolley trolley) {
        if (player == null) {
            return GripMode.BOTH_HANDS;
        }
        ItemStack main = player.getHeldItem();
        ItemStack off = getOffhandItem(player);
        boolean mainEmpty = main == null || main.stackSize <= 0;
        boolean offEmpty = off == null || off.stackSize <= 0;

        if (trolley != null && trolley.isUsingPulley() && player.gamemode != null && !player.gamemode.consumeBlocks()) {
            if (ClientPulleyTracker.isOffhandSuppressed(player)) {
                offEmpty = true;
            }
            if (ClientPulleyTracker.isMainHandSuppressed(player)) {
                mainEmpty = true;
            }
        }

        boolean leftHanded = isLeftHandMode();

        boolean rightEmpty = leftHanded ? offEmpty : mainEmpty;
        boolean leftEmpty = leftHanded ? mainEmpty : offEmpty;

        if (rightEmpty && leftEmpty) {
            return GripMode.BOTH_HANDS;
        }
        if (leftEmpty) {
            return GripMode.LEFT_HAND;
        }
        if (rightEmpty) {
            return GripMode.RIGHT_HAND;
        }
        return GripMode.HEAD_GRIP;
    }
}
