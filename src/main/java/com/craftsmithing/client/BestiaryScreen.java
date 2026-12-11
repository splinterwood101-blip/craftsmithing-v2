package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.combat.MobKind;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The bestiary book's menu. It plays the book's "open" animation, then shows an open book: tabs along the top for each
 * faction, the creatures of that faction on the left page (??? until you've seen one) with a 3D view you can turn by
 * dragging, and the chosen creature's page on the right (its kind, health, weaknesses, drops, home and lore).
 */
public class BestiaryScreen extends Screen {
    static final ResourceLocation BG = Craftsmithing.id("textures/gui/bestiary.png");
    static final ResourceLocation BOOK = Craftsmithing.id("textures/item/bestiary_book_0.png");
    static final int W = 256, H = 180, ROWS = 6, OPEN_TICKS = 13;
    static final int INK = 0xFF3A2A1A, FADED = 0xFF8A7A66, TITLE = 0xFF5A3A10;

    final List<ClientBestiary.Entry> entries = ClientBestiary.entries();
    final List<String> factions = new ArrayList<>();
    final Map<ClientBestiary.Entry, LivingEntity> models = new HashMap<>();
    int faction, page, chosen = -1, ticks;
    boolean lore, dragging;
    float yaw = 30, pitch = -10;
    int left, top;

    public static void open() { Minecraft.getInstance().setScreen(new BestiaryScreen()); }

    BestiaryScreen() {
        super(Component.translatable("item.craftsmithing.bestiary_book"));
        for (var e : entries) if (!factions.contains(e.faction())) factions.add(e.faction());
        factions.sort(String::compareTo);
    }

    @Override
    protected void init() {
        left = (width - W) / 2; top = (height - H) / 2 + 7;
        if (chosen < 0) pickFirst();
    }

    List<ClientBestiary.Entry> shown() {
        if (factions.isEmpty()) return List.of();
        String f = factions.get(faction);
        return entries.stream().filter(e -> e.faction().equals(f)).toList();
    }

    void pickFirst() {
        List<ClientBestiary.Entry> list = shown();
        chosen = -1;
        for (int i = 0; i < list.size(); i++) if (ClientBestiary.seen(list.get(i))) { chosen = i; break; }
        page = chosen < 0 ? 0 : chosen / ROWS; lore = false;
    }

    @Override public void tick() { ticks++; }
    @Override public boolean isPauseScreen() { return false; }
    boolean opening() { return ticks < OPEN_TICKS; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if (opening()) { renderOpening(g, pt); return; }
        // faction tabs above the book
        int tx = left + 10;
        for (int i = 0; i < factions.size(); i++) {
            Component name = factionName(factions.get(i));
            int w = font.width(name) + 10;
            boolean on = i == faction;
            g.fill(tx, top - 13, tx + w, top + 2, on ? 0xFFE0B040 : 0xFF8A6A20);
            g.fill(tx + 1, top - 12, tx + w - 1, top + 2, on ? 0xFFF5E6C0 : 0xFFC9B48A);
            g.drawString(font, name, tx + 5, top - 9, on ? TITLE : FADED, false);
            tx += w + 2;
        }
        g.blit(BG, left, top, 0, 0, W, H, 256, 256);
        if (factions.isEmpty()) { g.drawString(font, Component.translatable("bestiary.craftsmithing.empty"), left + 18, top + 18, FADED, false); return; }

        // left page: the list, then the 3D view
        List<ClientBestiary.Entry> list = shown();
        int x0 = left + 18, y0 = top + 16;
        g.drawString(font, factionName(factions.get(faction)).copy().withStyle(ChatFormatting.UNDERLINE), x0, y0, TITLE, false);
        for (int r = 0; r < ROWS; r++) {
            int i = page * ROWS + r;
            if (i >= list.size()) break;
            ClientBestiary.Entry e = list.get(i);
            int y = y0 + 13 + r * 11;
            boolean known = ClientBestiary.seen(e);
            if (i == chosen) g.fill(x0 - 3, y - 2, x0 + 100, y + 9, 0x40C08020);
            else if (known && hover(mx, my, x0 - 3, y - 2, 103, 11)) g.fill(x0 - 3, y - 2, x0 + 100, y + 9, 0x20C08020);
            g.drawString(font, known ? e.name() : Component.literal("???"), x0, y, known ? INK : FADED, false);
        }
        int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
        if (pages > 1) {
            g.drawString(font, "<", x0, top + 92, page > 0 ? TITLE : FADED, false);
            g.drawString(font, (page + 1) + "/" + pages, x0 + 44, top + 92, FADED, false);
            g.drawString(font, ">", x0 + 96, top + 92, page < pages - 1 ? TITLE : FADED, false);
        }
        ClientBestiary.Entry e = chosen >= 0 && chosen < list.size() ? list.get(chosen) : null;
        int vx = left + 16, vy = top + 104, vw = 104, vh = 62;
        g.fill(vx, vy, vx + vw, vy + vh, 0x18000000);
        if (e != null) renderMob(g, e, vx, vy, vw, vh);
        else g.drawCenteredString(font, "?", vx + vw / 2, vy + vh / 2 - 4, FADED);

        // right page
        int rx = left + 138, ry = top + 16, rw = 102;
        if (e == null) { wrap(g, Component.translatable("bestiary.craftsmithing.unseen"), rx, ry, rw, FADED, 14); return; }
        g.drawString(font, e.name(), rx, ry, TITLE, false);
        if (lore) {
            wrap(g, Component.translatable(e.key("lore")).withStyle(ChatFormatting.ITALIC), rx, ry + 14, rw, INK, 13);
            g.drawString(font, Component.translatable("bestiary.craftsmithing.back"), rx, top + 156, hover(mx, my, rx, top + 154, 60, 11) ? TITLE : FADED, false);
            return;
        }
        MobKind kind = MobKind.of(e.type());
        String k = kind == null ? "unknown" : kind.id;
        Component kn = Component.translatable("mob_kind.craftsmithing." + k);
        int cw = font.width(kn) + 6;
        g.fill(rx, ry + 11, rx + cw, ry + 22, kind == null ? 0xFFB0A890 : kind.colour);
        g.drawString(font, kn, rx + 3, ry + 13, 0xFF1A1A1A, false);
        LivingEntity mob = model(e);
        int y = ry + 27;
        if (mob != null) {
            int hp = Math.round(mob.getMaxHealth());
            y = line(g, "health", Component.translatable("bestiary.craftsmithing.hp", hp, hp / 2f), rx, y, rw);
        }
        y = line(g, "weak", Component.translatable("bestiary.craftsmithing.weak." + k).withStyle(ChatFormatting.DARK_GREEN), rx, y, rw);
        y = line(g, "resists", Component.translatable("bestiary.craftsmithing.resists." + k).withStyle(ChatFormatting.DARK_RED), rx, y, rw);
        g.drawString(font, Component.translatable("bestiary.craftsmithing.drops"), rx, y, FADED, false);
        y += 10;
        ItemStack tip = ItemStack.EMPTY;
        for (int i = 0; i < e.drops().size() && i < 12; i++) {
            ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(e.drops().get(i)));
            int ix = rx + (i % 6) * 17, iy = y + (i / 6) * 17;
            g.renderItem(s, ix, iy);
            if (hover(mx, my, ix, iy, 16, 16)) tip = s;
        }
        y += e.drops().isEmpty() ? 2 : ((Math.min(e.drops().size(), 12) + 5) / 6) * 17 + 2;
        y = line(g, "lives", Component.translatable(e.key("habitat")), rx, y, rw);
        g.drawString(font, Component.translatable("bestiary.craftsmithing.read_lore"), rx, top + 156, hover(mx, my, rx, top + 154, 60, 11) ? TITLE : FADED, false);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    /** "Label:" in faded ink, then the value under it, wrapped; returns where the next line goes */
    int line(GuiGraphics g, String label, Component value, int x, int y, int w) {
        g.drawString(font, Component.translatable("bestiary.craftsmithing." + label), x, y, FADED, false);
        return wrap(g, value, x, y + 9, w, INK, 6) + 2;
    }

    int wrap(GuiGraphics g, Component text, int x, int y, int w, int colour, int maxLines) {
        List<FormattedCharSequence> lines = font.split(text, w);
        for (int i = 0; i < lines.size() && i < maxLines; i++, y += 9) g.drawString(font, lines.get(i), x, y, colour, false);
        return y;
    }

    static Component factionName(String f) {
        int c = f.indexOf(':');
        return c < 0 ? Component.translatable("faction.craftsmithing." + f) : Component.translatable("faction." + f.substring(0, c) + "." + f.substring(c + 1));
    }

    LivingEntity model(ClientBestiary.Entry e) {
        return models.computeIfAbsent(e, k -> {
            Entity made = minecraft == null || minecraft.level == null ? null : k.type().create(minecraft.level);
            return made instanceof LivingEntity l ? l : null;
        });
    }

    void renderMob(GuiGraphics g, ClientBestiary.Entry e, int x, int y, int w, int h) {
        LivingEntity mob = model(e);
        if (mob == null) return;
        mob.tickCount = ticks;
        float scale = Math.min((h - 10) / Math.max(0.3f, mob.getBbHeight()), (w - 20) / Math.max(0.3f, mob.getBbWidth() * 1.6f));
        g.enableScissor(x, y, x + w, y + h);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf cam = new Quaternionf().rotateX(pitch * Mth.DEG_TO_RAD);
        pose.mul(cam);
        mob.yBodyRot = mob.yBodyRotO = 180 + yaw;
        mob.setYRot(180 + yaw); mob.yRotO = mob.getYRot();
        mob.yHeadRot = mob.yHeadRotO = mob.getYRot();
        mob.setXRot(0); mob.xRotO = 0;
        InventoryScreen.renderEntityInInventory(g, x + w / 2f, y + h / 2f, scale,
                new Vector3f(0, mob.getBbHeight() / 2, 0), pose, cam, mob);
        g.disableScissor();
    }

    /** the book swinging open, as in its Blockbench "open" animation */
    void renderOpening(GuiGraphics g, float pt) {
        Rig rig = BestiaryBookRig.RIG;
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(width / 2f, height / 2f, 150);
        float s = 10.5f;
        ps.scale(s, -s, s);
        ps.translate(0, -13, 0);
        Lighting.setupForEntityInInventory();
        rig.render(ps, p -> g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(BOOK)), 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                rig.anims.get("open"), (ticks + pt) / 20f);
        g.flush();
        Lighting.setupFor3DItems();
        ps.popPose();
    }

    static boolean hover(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    void click() { if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f)); }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (opening()) { ticks = OPEN_TICKS; return true; } // a click skips the animation
        int tx = left + 10;
        for (int i = 0; i < factions.size(); i++) {
            int w = font.width(factionName(factions.get(i))) + 10;
            if (hover(mx, my, tx, top - 13, w, 15)) { if (faction != i) { faction = i; pickFirst(); click(); } return true; }
            tx += w + 2;
        }
        List<ClientBestiary.Entry> list = shown();
        int x0 = left + 18, y0 = top + 16;
        for (int r = 0; r < ROWS; r++) {
            int i = page * ROWS + r;
            if (i < list.size() && ClientBestiary.seen(list.get(i)) && hover(mx, my, x0 - 3, y0 + 11 + r * 11, 103, 11)) {
                if (chosen != i) { chosen = i; lore = false; click(); }
                return true;
            }
        }
        int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
        if (hover(mx, my, x0 - 2, top + 90, 10, 11) && page > 0) { page--; click(); return true; }
        if (hover(mx, my, x0 + 94, top + 90, 10, 11) && page < pages - 1) { page++; click(); return true; }
        if (chosen >= 0 && hover(mx, my, left + 138, top + 154, 60, 11)) { lore = !lore; click(); return true; }
        if (hover(mx, my, left + 16, top + 104, 104, 62)) { dragging = true; return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) { yaw -= (float) dx * 2; pitch = Mth.clamp(pitch - (float) dy, -40, 40); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) { dragging = false; return super.mouseReleased(mx, my, button); }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int pages = Math.max(1, (shown().size() + ROWS - 1) / ROWS);
        if (hover(mx, my, left, top, W / 2, 100)) { page = Mth.clamp(page - (int) Math.signum(sy), 0, pages - 1); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
