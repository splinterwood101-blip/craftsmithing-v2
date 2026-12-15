package com.craftsmithing.client;

import com.craftsmithing.item.GloveItem;
import com.craftsmithing.net.Packets;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** R with a casting tool in hand: tap it for the next spell, hold it for the spell wheel. With a spewer: swap suck / fire. */
public final class SpellKeys {
    public static final KeyMapping SWAP = new KeyMapping("key.craftsmithing.swap_spell", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.craftsmithing");
    /** ticks held before the wheel opens */
    private static final int HOLD = 6;
    private static int held;

    private SpellKeys() {}

    public static void tick(ClientTickEvent.Post e) {
        if (ToolAnims.available()) { PalAnims.tick(); SpewerAnims.tick(); }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { held = 0; return; }
        ItemStack s = mc.player.getMainHandItem();
        boolean glove = s.getItem() instanceof GloveItem;
        if (mc.screen != null) { held = 0; return; }
        if (SWAP.isDown()) {
            if (glove && ++held == HOLD) { mc.setScreen(new SpellWheelScreen()); held = 0; }
        } else {
            if (glove && held > 0 && held < HOLD) PacketDistributor.sendToServer(new Packets.SelectSpell(GloveItem.nextFilled(s)));
            held = 0;
        }
        boolean spewer = s.getItem() instanceof com.craftsmithing.item.SpewerItem;
        while (SWAP.consumeClick()) if (spewer) PacketDistributor.sendToServer(new Packets.SpewerMode(true)); // R swaps suck / fire
    }
}
