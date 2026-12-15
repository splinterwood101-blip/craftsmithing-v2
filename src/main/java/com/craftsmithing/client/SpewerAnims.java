package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.item.SpewerItem;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Only loaded when Player Animation Library is installed. Everyone holding a spewer (in the main hand) shows your
 * Blockbench animations: the two-handed hold, the sucking loop or the firing loop while right-click is held, and the
 * slap on the side when R swaps the mode. Worked out on each client from what it can already see (held item, whether
 * they're using it, the tank's mode), so nothing extra is sent. First person keeps Minecraft's own view of the item.
 */
public final class SpewerAnims {
    public static final ResourceLocation LAYER = Craftsmithing.id("spewer");
    private static final int FADE = 4, SWITCH_TICKS = 15;
    private static final Map<Integer, String> PLAYING = new HashMap<>();
    private static final Map<Integer, Boolean> MODE = new HashMap<>();
    private static final Map<Integer, Long> SWITCH_UNTIL = new HashMap<>();

    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 900,
                player -> {
                    PlayerAnimationController c = new PlayerAnimationController(player, (controller, state, setter) -> PlayState.STOP);
                    c.setFirstPersonMode(com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode.DISABLED);
                    return c;
                });
    }

    private static String wanted(Player p, long now) {
        ItemStack s = p.getMainHandItem();
        if (!(s.getItem() instanceof SpewerItem)) { MODE.remove(p.getId()); SWITCH_UNTIL.remove(p.getId()); return null; }
        boolean firing = SpewerItem.tank(s).firing();
        Boolean was = MODE.put(p.getId(), firing);
        if (was != null && was != firing) SWITCH_UNTIL.put(p.getId(), now + SWITCH_TICKS);
        Long sw = SWITCH_UNTIL.get(p.getId());
        if (sw != null && now < sw) return "spewer_switch";
        if (p.isUsingItem() && p.getUseItem().getItem() instanceof SpewerItem) return firing ? "spewer_fire" : "spewer_suck";
        return "spewer_hold";
    }

    /** every client tick */
    public static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) { PLAYING.clear(); MODE.clear(); SWITCH_UNTIL.clear(); return; }
        long now = level.getGameTime();
        for (AbstractClientPlayer p : level.players()) {
            String want = wanted(p, now);
            if (java.util.Objects.equals(want, PLAYING.get(p.getId()))) continue;
            if (!(PlayerAnimationAccess.getPlayerAnimationLayer(p, LAYER) instanceof PlayerAnimationController c)) continue;
            var fade = AbstractFadeModifier.standardFadeIn(FADE, EasingType.EASE_IN_OUT_SINE);
            if (want == null) c.replaceAnimationWithFade(fade, (com.zigythebird.playeranimcore.animation.Animation) null);
            else if (!c.replaceAnimationWithFade(fade, Craftsmithing.id(want))) continue;
            if (want == null) PLAYING.remove(p.getId()); else PLAYING.put(p.getId(), want);
        }
        PLAYING.keySet().removeIf(id -> level.getEntity(id) == null);
    }

    private SpewerAnims() {}
}
