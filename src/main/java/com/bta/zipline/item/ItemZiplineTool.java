package com.bta.zipline.item;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMod;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;

import java.util.Map;
import java.util.WeakHashMap;

public class ItemZiplineTool extends Item {
    public static final int TOOL_MAGNET = 2;

    /**
     * Sound the magnet holder hears for a polarity switch. It is a STEREO file: BTA's 2D playSound places the source
     * at a fixed world point and OpenAL pans a mono source toward it (the "sound stuck in the right ear / in one spot"
     * bug); stereo sources are not spatialized, so this one stays centred whatever the player does.
     */
    private static final String LOCAL_SWITCH_SOUND = "bta_zipline:zipline.magnet";
    /** What other players hear (positional, mono) when someone switches a magnet on a server. */
    private static final String WORLD_SWITCH_SOUND = "bta_zipline:zipline.wrench";
    /** One right-click may reach onUseItem twice (entity interact + item use); a real re-click takes >= 4 ticks. */
    private static final long SWITCH_DEBOUNCE_NANOS = 120_000_000L;
    private static final Map<Player, Long> LAST_SWITCH = new WeakHashMap<>();

    private final int toolKind;

    public ItemZiplineTool(String name, String namespaceId, int id, int toolKind) {
        super(name, namespaceId, id);
        this.toolKind = toolKind;
        setMaxStackSize(1);
    }

    public int getToolKind() {
        return this.toolKind;
    }

    public static boolean isRepelMode(ItemStack stack) {
        return stack != null && stack.getMetadata() == 1;
    }

    private static boolean firstSwitchOfThisClick(Player player) {
        long now = System.nanoTime();
        synchronized (LAST_SWITCH) {
            Long last = LAST_SWITCH.get(player);
            if (last != null && now - last < SWITCH_DEBOUNCE_NANOS) {
                return false;
            }
            LAST_SWITCH.put(player, now);
            return true;
        }
    }

    @Override
    public ItemStack onUseItem(ItemStack stack, World world, Player player) {
        if (this.toolKind != TOOL_MAGNET || stack == null || player == null || world == null) {
            return stack;
        }
        if (!firstSwitchOfThisClick(player)) {
            return stack;
        }
        int nextMeta = stack.getMetadata() == 1 ? 0 : 1;
        float pitch = nextMeta == 1 ? 1.25f : 0.95f;
        float localVol = Math.min(1.0f, ZiplineConfig.getEffectiveVolume(1.0f));
        float worldVol = ZiplineConfig.getEffectiveVolume(0.55f);
        if (world.isClientSide) {
            // multiplayer client: only the feedback sound, the server flips the mode
            if (ZiplineMod.localSoundPlayer != null && localVol > 0.001f) {
                ZiplineMod.localSoundPlayer.playLocalSound(LOCAL_SWITCH_SOUND, SoundCategory.ENTITY_SOUNDS, localVol, pitch);
            }
            return stack;
        }
        stack.setMetadata(nextMeta);
        if (ZiplineMod.localSoundPlayer != null) {
            // singleplayer: the same process renders the sound for the holder
            if (localVol > 0.001f) {
                ZiplineMod.localSoundPlayer.playLocalSound(LOCAL_SWITCH_SOUND, SoundCategory.ENTITY_SOUNDS, localVol, pitch);
            }
        } else if (worldVol > 0.001f) {
            // dedicated server: everyone around except the holder (who heard the local sound on their client)
            world.playSoundEffect(
                player, SoundCategory.ENTITY_SOUNDS,
                player.x, player.y, player.z,
                WORLD_SWITCH_SOUND, worldVol, pitch
            );
        }
        ZiplineChat.sendTranslated(
            player,
            nextMeta == 1 ? "message.bta_zipline.magnet_repel" : "message.bta_zipline.magnet_attract"
        );
        return stack;
    }
}
