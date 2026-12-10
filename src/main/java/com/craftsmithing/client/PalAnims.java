package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Only loaded when Player Animation Library is installed. Each player gets an animation layer; an attack animation
 * eases in, plays, then eases back to the normal pose (loops ease out once you stop hitting).
 */
public final class PalAnims {
    public static final ResourceLocation LAYER = Craftsmithing.id("tool_attacks");
    private static final int FADE_IN = 3, FADE_OUT = 5;
    /** when each player's animation should ease out (game time) */
    private static final Map<Integer, Long> ENDS = new HashMap<>();

    public static void init() {
        particles();
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1000,
                player -> {
                    PlayerAnimationController c = new PlayerAnimationController(player, (controller, state, setter) -> PlayState.STOP);
                    // in first person you see your arms and the tool move the way they do from the outside
                    c.setFirstPersonMode(com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode.THIRD_PERSON_MODEL);
                    return c;
                });
    }

    /**
     * Particle keyframes made in Blockbench's Effects row: the effect is a particle id (like minecraft:sweep_attack or
     * minecraft:crit), spawned in front of the player where the swing is. The locator, if any, picks where:
     * "hand" for the swinging hand, "feet" at the feet, otherwise in front.
     */
    private static void particles() {
        com.zigythebird.playeranimcore.animation.keyframe.event.CustomKeyFrameEvents.PARTICLE_KEYFRAME_EVENT.register((tick, controller, data, animData) -> {
            if (!(controller instanceof PlayerAnimationController pc)) return com.zigythebird.playeranimcore.event.EventResult.PASS;
            AbstractClientPlayer p = pc.getPlayer();
            var type = net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.tryParse(data.getEffect()));
            if (!(type instanceof net.minecraft.core.particles.SimpleParticleType simple)) return com.zigythebird.playeranimcore.event.EventResult.PASS;
            net.minecraft.world.phys.Vec3 look = p.getLookAngle(), side = look.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
            net.minecraft.world.phys.Vec3 at = switch (data.getLocator()) {
                case "hand" -> p.getEyePosition().add(side.scale(0.4)).add(look.scale(0.6)).subtract(0, 0.5, 0);
                case "feet" -> p.position().add(look.scale(0.5));
                default -> p.getEyePosition().add(look.scale(1.3)).subtract(0, 0.3, 0);
            };
            p.level().addParticle(simple, at.x, at.y, at.z, look.x * 0.1, 0, look.z * 0.1);
            return com.zigythebird.playeranimcore.event.EventResult.SUCCESS;
        });
    }

    static void play(AbstractClientPlayer p, String anim) {
        if (!(PlayerAnimationAccess.getPlayerAnimationLayer(p, LAYER) instanceof PlayerAnimationController c)) return;
        ResourceLocation id = Craftsmithing.id(anim);
        if (!c.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(FADE_IN, EasingType.EASE_IN_OUT_SINE), id)) return;
        var a = com.zigythebird.playeranim.animation.PlayerAnimResources.getAnimation(id);
        int len = a == null ? 20 : (int) a.length();
        boolean loops = anim.endsWith("_loop");
        ENDS.put(p.getId(), p.level().getGameTime() + (loops ? com.craftsmithing.item.ToolCombos.RESET_TICKS : len));
    }

    /** how long an animation lasts, in ticks (0 if it isn't loaded) */
    static int length(String anim) {
        var a = com.zigythebird.playeranim.animation.PlayerAnimResources.getAnimation(Craftsmithing.id(anim));
        return a == null ? 0 : (int) Math.ceil(a.length());
    }

    /** every client tick: ease finished animations back to the normal pose */
    public static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null || ENDS.isEmpty()) return;
        long now = level.getGameTime();
        ENDS.entrySet().removeIf(e -> {
            if (now < e.getValue()) return false;
            if (level.getEntity(e.getKey()) instanceof AbstractClientPlayer p
                    && PlayerAnimationAccess.getPlayerAnimationLayer(p, LAYER) instanceof PlayerAnimationController c)
                c.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(FADE_OUT, EasingType.EASE_IN_OUT_SINE), (com.zigythebird.playeranimcore.animation.Animation) null);
            return true;
        });
    }

    private PalAnims() {}
}
