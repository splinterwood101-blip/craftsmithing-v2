package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.menu.ResearchMenu;
import com.craftsmithing.net.Packets;
import com.craftsmithing.spell.Concept;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The concept research station, and its mini game "steady the thought": a glowing thought drifts and wobbles over
 * the station; keep the ring on it with the mouse for 15 seconds. Rot drifts faster and twitches, so it's harder.
 * Held 80% of the time or more: focused; 50%: clear; less: unclear.
 */
public class ResearchScreen extends AbstractContainerScreen<ResearchMenu> {
    private static final ResourceLocation BG = Craftsmithing.id("textures/gui/concept_research_station.png");
    private static final float DURATION = 15, RING = 14, ORB = 4;
    private Button earth, rot;
    // the mini game
    private Concept playing;
    private float x, y, vx, vy, ax, ay, time, held, nextSteer;
    private long lastNanos;
    private final RandomSource rand = RandomSource.create();

    public ResearchScreen(ResearchMenu menu, Inventory inv, Component title) { super(menu, inv, title); inventoryLabelY = 72; }

    @Override
    protected void init() {
        super.init();
        earth = addRenderableWidget(Button.builder(Component.translatable("screen.craftsmithing.research_earth"), b -> start(Concept.EARTH))
                .bounds(leftPos + 82, topPos + 20, 86, 18).build());
        rot = addRenderableWidget(Button.builder(Component.translatable("screen.craftsmithing.research_rot"), b -> start(Concept.ROT))
                .bounds(leftPos + 82, topPos + 42, 86, 18).build());
    }

    private void start(Concept c) {
        if (playing != null || !menu.canResearch(c)) return;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, c == Concept.EARTH ? 0 : 1);
        playing = c; time = 0; held = 0;
        x = 88; y = 70; vx = vy = ax = ay = 0; nextSteer = 0;
        lastNanos = System.nanoTime();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        earth.active = playing == null && menu.canResearch(Concept.EARTH);
        rot.active = playing == null && menu.canResearch(Concept.ROT);
        earth.visible = rot.visible = playing == null;
    }

    /** moves the thought: it steers about on its own, and rot twitches suddenly */
    private void step(float dt, double mx, double my) {
        boolean isRot = playing == Concept.ROT;
        float maxSpeed = isRot ? 48 : 31, steer = isRot ? 120 : 70;
        nextSteer -= dt;
        if (nextSteer <= 0) { ax = (rand.nextFloat() - 0.5f) * steer; ay = (rand.nextFloat() - 0.5f) * steer; nextSteer = 0.3f + rand.nextFloat() * 0.5f; }
        if (isRot && rand.nextFloat() < dt * 1.8f) { float a = rand.nextFloat() * Mth.TWO_PI; vx = Mth.cos(a) * maxSpeed; vy = Mth.sin(a) * maxSpeed; }
        vx += ax * dt; vy += ay * dt;
        float sp = Mth.sqrt(vx * vx + vy * vy);
        if (sp > maxSpeed) { vx *= maxSpeed / sp; vy *= maxSpeed / sp; }
        x += vx * dt; y += vy * dt;
        if (x < 18 || x > 158) { vx = -vx; x = Mth.clamp(x, 18, 158); }
        if (y < 22 || y > 148) { vy = -vy; y = Mth.clamp(y, 22, 148); }
        double dx = mx - (leftPos + x), dy = my - (topPos + y);
        if (dx * dx + dy * dy < (RING - ORB * 0.4) * (RING - ORB * 0.4)) held += dt;
        time += dt;
        if (time >= DURATION) {
            PacketDistributor.sendToServer(new Packets.ResearchResult(held / DURATION));
            playing = null;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) { g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166); }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xE6E6E6, true);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xE6E6E6, true);
        g.pose().pushPose(); g.pose().scale(0.6f, 0.6f, 1);
        int ly = (int) (20 / 0.6f);
        for (var line : font.split(Component.translatable("screen.craftsmithing.research_help"), 110)) { g.drawString(font, line, (int) (8 / 0.6f), ly, 0xB9B9B9, false); ly += 10; }
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if (playing == null) { renderTooltip(g, mx, my); return; }
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        if (playing != null) step(dt, mx, my);
        if (playing == null) return;
        // the mind: a calm dark field over the whole station
        g.pose().pushPose(); g.pose().translate(0, 0, 400);
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF01A1622);
        int colour = playing == Concept.ROT ? 0xFF8DAF45 : 0xFFA47A4E;
        int ox = leftPos + Math.round(x), oy = topPos + Math.round(y);
        g.fill(ox - 6, oy - 6, ox + 6, oy + 6, (colour & 0x00FFFFFF) | 0x40000000);
        g.fill(ox - 4, oy - 4, ox + 4, oy + 4, colour);
        double dx = mx - ox, dy = my - oy;
        boolean on = dx * dx + dy * dy < (RING - ORB * 0.4) * (RING - ORB * 0.4);
        ring(g, mx, my, on ? 0xFFB25CF0 : 0xFF8F8F8F);
        g.drawCenteredString(font, Component.translatable("screen.craftsmithing.research_hold"), leftPos + 88, topPos + 6, 0xE6E6E6);
        int bar = Math.round(160 * Math.min(1, held / DURATION));
        g.fill(leftPos + 8, topPos + 152, leftPos + 168, topPos + 156, 0xFF3D3D3D);
        g.fill(leftPos + 8, topPos + 152, leftPos + 8 + bar, topPos + 156, 0xFFB25CF0);
        g.drawString(font, String.format("%.1fs", Math.max(0, DURATION - time)), leftPos + 140, topPos + 140, 0xB9B9B9, false);
        g.pose().popPose();
    }

    private static void ring(GuiGraphics g, int cx, int cy, int c) {
        for (int i = 0; i < 48; i++) {
            float a = i * Mth.TWO_PI / 48;
            int px = cx + Math.round(Mth.cos(a) * RING), py = cy + Math.round(Mth.sin(a) * RING);
            g.fill(px - 1, py - 1, px + 1, py + 1, c);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (playing != null && key != 256) return true; // only Escape works while researching (and it gives up)
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) { return playing != null || super.mouseClicked(mx, my, b); }
}
