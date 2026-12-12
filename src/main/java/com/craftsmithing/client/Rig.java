package com.craftsmithing.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A Blockbench model with bones and animations, baked by tools/models.py into plain numbers (see MaterialManRig and
 * SummonStaffRig), and played back here without needing GeckoLib. Keyframes are joined with straight lines, like the
 * "linear" setting in Blockbench. Each bone belongs to a "part" so each part can be drawn with its own texture.
 */
public final class Rig {
    /** channels[bone] = {position, rotation, scale}, each null or {time, x, y, z, time, x, y, z, ...} (seconds, pixels, degrees) */
    public record Anim(float length, boolean loop, float[][][] channels) {}

    private final float[][] pivot;
    private final int[] part;
    private final float[][] quads;
    private final int[][] children;
    private final int[] roots;
    public final Map<String, Anim> anims;

    Rig(int[] parent, float[][] pivot, int[] part, float[][] quads, Map<String, Anim> anims) {
        this.pivot = pivot; this.part = part; this.quads = quads; this.anims = anims;
        List<List<Integer>> kids = new ArrayList<>();
        List<Integer> top = new ArrayList<>();
        for (int i = 0; i < parent.length; i++) kids.add(new ArrayList<>());
        for (int i = 0; i < parent.length; i++) if (parent[i] < 0) top.add(i); else kids.get(parent[i]).add(i);
        children = new int[parent.length][];
        for (int i = 0; i < parent.length; i++) children[i] = kids.get(i).stream().mapToInt(Integer::intValue).toArray();
        roots = top.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Draws the model (in pixels) with the animation at the given time in seconds; anim may be null for the resting pose.
     * Each part is drawn whole before the next one starts: in menus only one texture's buffer can be open at a time,
     * and asking for a second one closes the first.
     */
    public void render(PoseStack ps, java.util.function.IntFunction<VertexConsumer> bufferForPart, int parts, int light, int overlay, Anim anim, float time) {
        render(ps, bufferForPart, parts, light, overlay, anim, time, -1);
    }

    /** colour: ARGB tint, e.g. 0xBEFFFFFF draws it partly see-through (needs a translucent render type) */
    public void render(PoseStack ps, java.util.function.IntFunction<VertexConsumer> bufferForPart, int parts, int light, int overlay, Anim anim, float time, int colour) {
        if (anim != null) time = anim.loop() ? time % anim.length() : Math.min(time, anim.length());
        for (int p = 0; p < parts; p++) {
            VertexConsumer vc = bufferForPart.apply(p);
            for (int r : roots) bone(r, ps, p, vc, light, overlay, anim, time, colour);
        }
    }

    private void bone(int i, PoseStack ps, int onlyPart, VertexConsumer vc, int light, int overlay, Anim anim, float t, int colour) {
        ps.pushPose();
        float[][] ch = anim == null ? null : anim.channels()[i];
        float[] pos = sample(ch == null ? null : ch[0], t, 0), rot = sample(ch == null ? null : ch[1], t, 0), scl = sample(ch == null ? null : ch[2], t, 1);
        float[] pv = pivot[i];
        ps.translate(pos[0], pos[1], pos[2]);
        ps.translate(pv[0], pv[1], pv[2]);
        if (rot[2] != 0) ps.mulPose(Axis.ZP.rotationDegrees(rot[2]));
        if (rot[1] != 0) ps.mulPose(Axis.YP.rotationDegrees(rot[1]));
        if (rot[0] != 0) ps.mulPose(Axis.XP.rotationDegrees(rot[0]));
        if (scl[0] != 1 || scl[1] != 1 || scl[2] != 1) ps.scale(scl[0], scl[1], scl[2]);
        ps.translate(-pv[0], -pv[1], -pv[2]);
        float[] q = quads[i];
        if (q.length > 0 && part[i] == onlyPart) {
            PoseStack.Pose pose = ps.last();
            for (int k = 0; k < q.length; k += 8)
                vc.addVertex(pose, q[k], q[k + 1], q[k + 2]).setColor(colour).setUv(q[k + 3], q[k + 4]).setOverlay(overlay)
                        .setLight(light).setNormal(pose, q[k + 5], q[k + 6], q[k + 7]);
        }
        for (int c : children[i]) bone(c, ps, onlyPart, vc, light, overlay, anim, t, colour);
        ps.popPose();
    }

    private static float[] sample(float[] k, float t, float none) {
        if (k == null || k.length == 0) return new float[]{none, none, none};
        if (t <= k[0]) return new float[]{k[1], k[2], k[3]};
        for (int i = 0; i + 4 < k.length; i += 4) {
            float t0 = k[i], t1 = k[i + 4];
            if (t <= t1) {
                float f = t1 > t0 ? (t - t0) / (t1 - t0) : 1;
                return new float[]{k[i + 1] + (k[i + 5] - k[i + 1]) * f, k[i + 2] + (k[i + 6] - k[i + 2]) * f, k[i + 3] + (k[i + 7] - k[i + 3]) * f};
            }
        }
        int n = k.length - 4;
        return new float[]{k[n + 1], k[n + 2], k[n + 3]};
    }
}
