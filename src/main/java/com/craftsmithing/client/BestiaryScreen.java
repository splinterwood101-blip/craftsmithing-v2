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
 * The bestiary book's menu, drawn on the picture painted in blockbench/bestiary_menu.bbmodel. It plays the book's
 * "open" animation first. The red bookmark lists the factions; pick one and turn its pages with the arrows at the
 * bottom, one creature per page (??? until you've seen it). Left box: the creature's kind, health, weaknesses and home,
 * or its lore. Top right: the creature, turned by dragging. Bottom right: its drops, scrolled with the arrows.
 */
public class BestiaryScreen extends Screen {
    static final ResourceLocation BG = Craftsmithing.id("textures/gui/bestiary.png");
    static final ResourceLocation BOOK = Craftsmithing.id("textures/item/bestiary_book_0.png");
    static final int W = 256, H = 180, OPEN_TICKS = 13, DROPS_SHOWN = 4;
    static final float SMALL = 0.85f;
    static final int LORE_LINES = 12;
    static final int INK = 0xFFF0F0F0, FADED = 0xFFA8A8A8, TITLE = 0xFF3A3A3A, LABEL = 0xFFE8C060;
    // the boxes in the menu picture
    static final int INFO_X = 25, INFO_Y = 32, INFO_W = 103, INFO_H = 121;
    static final int VIEW_X = 151, VIEW_Y = 39, VIEW_W = 73, VIEW_H = 66;
    static final int DROP_X = 151, DROP_Y = 128, DROP_W = 73, DROP_H = 25;
    static final int MARK_X = 43, MARK_Y = 11, MARK_W = 10, MARK_H = 18;

    final List<ClientBestiary.Entry> entries = ClientBestiary.entries();
    /** the Weapons section: one page per weapon, always open (no need to find them) */
    static final String WEAPONS = "#weapons";
    final List<net.minecraft.world.item.Item> weapons = ClientBestiary.weapons();
    final List<String> factions = new ArrayList<>();
    final Map<ClientBestiary.Entry, LivingEntity> models = new HashMap<>();
    int faction, page, drop, lorePage, ticks;
    boolean lore, dragging, picking;
    float yaw = 30, pitch = -10;
    int left, top;

    public static void open() { Minecraft.getInstance().setScreen(new BestiaryScreen()); }

    BestiaryScreen() {
        super(Component.translatable("item.craftsmithing.bestiary_book"));
        for (var e : entries) if (!factions.contains(e.faction())) factions.add(e.faction());
        factions.sort(String::compareTo);
        if (!weapons.isEmpty()) factions.add(WEAPONS); // always last
        // start on the first faction with a creature you've seen, at that creature
        boolean found = false;
        for (int f = 0; f < factions.size() && !found; f++) { faction = f; found = !weaponsTab() && firstSeen() >= 0; }
        if (!found) faction = 0;
        page = Math.max(0, firstSeen());
    }

    @Override
    protected void init() { left = (width - W) / 2; top = (height - H) / 2; }

    boolean weaponsTab() { return !factions.isEmpty() && WEAPONS.equals(factions.get(faction)); }

    /** pages in the open section */
    int pages() { return weaponsTab() ? weapons.size() : shown().size(); }

    List<ClientBestiary.Entry> shown() {
        if (factions.isEmpty() || weaponsTab()) return List.of();
        String f = factions.get(faction);
        return entries.stream().filter(e -> e.faction().equals(f)).toList();
    }

    int firstSeen() {
        if (weaponsTab()) return 0;
        List<ClientBestiary.Entry> list = shown();
        for (int i = 0; i < list.size(); i++) if (ClientBestiary.seen(list.get(i))) return i;
        return -1;
    }

    void turnTo(int p) { page = p; drop = 0; lore = false; lorePage = 0; click(); }

    @Override public void tick() { ticks++; }
    @Override public boolean isPauseScreen() { return false; }
    boolean opening() { return ticks < OPEN_TICKS; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if (opening()) { renderOpening(g, pt); return; }
        g.blit(BG, left, top, 0, 0, W, H, W, H);
        // the bookmark lights up under the mouse
        if (hover(mx, my, left + MARK_X, top + MARK_Y, MARK_W, MARK_H)) g.fill(left + MARK_X, top + MARK_Y, left + MARK_X + MARK_W, top + MARK_Y + MARK_H, 0x40FFFFFF);
        if (factions.isEmpty()) { g.drawString(font, Component.translatable("bestiary.craftsmithing.empty"), left + INFO_X + 4, top + INFO_Y + 4, INK, false); return; }
        g.drawString(font, factionName(factions.get(faction)), left + MARK_X + MARK_W + 5, top + 21, TITLE, false);

        List<ClientBestiary.Entry> list = shown();
        int pages = pages();
        page = Mth.clamp(page, 0, Math.max(0, pages - 1));
        ClientBestiary.Entry e = list.isEmpty() ? null : list.get(page);
        boolean known = e != null && ClientBestiary.seen(e);
        ItemStack tip = ItemStack.EMPTY;

        // page arrows and number, on the cover below the page
        int by = top + H - 13, cx = left + W / 2;
        String num = (page + 1) + " / " + pages;
        g.drawCenteredString(font, num, cx, by, INK);
        arrow(g, "<", cx - 34, by, page > 0, mx, my);
        arrow(g, ">", cx + 28, by, page < pages - 1, mx, my);
        if (weaponsTab()) {
            renderWeapon(g, new ItemStack(weapons.get(page)), mx, my);
            if (picking) renderFactions(g, mx, my);
            return;
        }

        // name, above the creature
        g.drawString(font, known ? e.name() : Component.literal("???"), left + VIEW_X, top + VIEW_Y - 11, TITLE, false);
        // the creature
        if (known) renderMob(g, e, left + VIEW_X, top + VIEW_Y, VIEW_W, VIEW_H);
        else g.drawCenteredString(font, "?", left + VIEW_X + VIEW_W / 2, top + VIEW_Y + VIEW_H / 2 - 4, FADED);

        // drops, four at a time
        g.drawString(font, Component.translatable("bestiary.craftsmithing.drops"), left + DROP_X, top + DROP_Y - 11, TITLE, false);
        if (known) {
            int n = e.drops().size();
            drop = Mth.clamp(drop, 0, Math.max(0, n - DROPS_SHOWN));
            for (int i = 0; i < DROPS_SHOWN && drop + i < n; i++) {
                ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(e.drops().get(drop + i)));
                int ix = left + DROP_X + 3 + i * 17, iy = top + DROP_Y + 4;
                g.renderItem(s, ix, iy);
                if (hover(mx, my, ix, iy, 16, 16)) tip = s;
            }
            if (n > DROPS_SHOWN) {
                arrow(g, "<", left + DROP_X + DROP_W - 18, top + DROP_Y - 11, drop > 0, mx, my);
                arrow(g, ">", left + DROP_X + DROP_W - 7, top + DROP_Y - 11, drop < n - DROPS_SHOWN, mx, my);
            }
        }

        // the info box: kind, health, weaknesses, home; or the lore (written a little small, so more fits)
        int bottom = top + INFO_Y + INFO_H - 12;
        g.pose().pushPose();
        g.pose().translate(left + INFO_X + 4, top + INFO_Y + 4, 0);
        g.pose().scale(SMALL, SMALL, 1);
        int x = 0, y = 0, w = (int) ((INFO_W - 8) / SMALL);
        if (!known) wrap(g, Component.translatable("bestiary.craftsmithing.unseen_page"), x, y, w, FADED, 12);
        else if (lore) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(e.key("lore")).withStyle(ChatFormatting.ITALIC), w);
            lorePage = Mth.clamp(lorePage, 0, lorePages(lines.size()) - 1);
            for (int i = lorePage * LORE_LINES; i < lines.size() && i < (lorePage + 1) * LORE_LINES; i++, y += 9)
                g.drawString(font, lines.get(i), x, y, INK, false);
        }
        else {
            MobKind kind = MobKind.of(e.type());
            String k = kind == null ? "unknown" : kind.id;
            Component kn = Component.translatable("mob_kind.craftsmithing." + k);
            g.fill(x, y, x + font.width(kn) + 6, y + 11, kind == null ? 0xFFB0A890 : kind.colour);
            g.drawString(font, kn, x + 3, y + 2, 0xFF1A1A1A, false);
            y += 15;
            LivingEntity mob = model(e);
            if (mob != null) {
                int hp = Math.round(mob.getMaxHealth());
                y = line(g, "health", Component.translatable("bestiary.craftsmithing.hp", hp, hp / 2f), x, y, w);
            }
            y = line(g, "weak", Component.translatable("bestiary.craftsmithing.weak." + k).withStyle(ChatFormatting.GREEN), x, y, w);
            y = line(g, "resists", Component.translatable("bestiary.craftsmithing.resists." + k).withStyle(ChatFormatting.RED), x, y, w);
            line(g, "lives", Component.translatable(e.key("habitat")), x, y, w);
        }
        g.pose().popPose();
        if (known && lore) {
            arrow(g, Component.translatable("bestiary.craftsmithing.back").getString(), left + INFO_X + 4, bottom, true, mx, my);
            int pages = lorePages(font.split(Component.translatable(e.key("lore")), (int) ((INFO_W - 8) / SMALL)).size());
            if (pages > 1) {
                int rx = left + INFO_X + INFO_W - 4;
                arrow(g, ">", rx - 6, bottom, lorePage < pages - 1, mx, my);
                String n = (lorePage + 1) + "/" + pages;
                g.drawString(font, n, rx - 10 - font.width(n), bottom, FADED, false);
                arrow(g, "<", rx - 16 - font.width(n), bottom, lorePage > 0, mx, my);
            }
        }
        else if (known) {
            String read = Component.translatable("bestiary.craftsmithing.read_lore").getString();
            arrow(g, read, left + INFO_X + INFO_W - 4 - font.width(read), bottom, true, mx, my);
        }

        if (picking) renderFactions(g, mx, my);
        else if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    static int typeColour(String t) {
        return switch (t) { case "slash" -> 0xFFE07070; case "blunt" -> 0xFFC8A070; case "pierce" -> 0xFF80B0E8; case "blast" -> 0xFFF0A040; default -> 0xFFB0A890; };
    }

    /** a Weapons page: the weapon, its damage type, which creatures it's good and bad against, and a note */
    void renderWeapon(GuiGraphics g, ItemStack st, int mx, int my) {
        g.drawString(font, st.getHoverName(), left + VIEW_X, top + VIEW_Y - 11, TITLE, false);
        g.pose().pushPose();
        g.pose().translate(left + VIEW_X + VIEW_W / 2f - 24, top + VIEW_Y + VIEW_H / 2f - 24, 0);
        g.pose().scale(3, 3, 1);
        g.renderItem(st, 0, 0);
        g.pose().popPose();
        String type = ClientBestiary.damageType(st);
        if (type == null) return;
        List<String> strong = new ArrayList<>(), weak = new ArrayList<>();
        for (MobKind k : MobKind.values()) {
            float m = ClientBestiary.multiplier(type, k);
            String n = Component.translatable("mob_kind.craftsmithing." + k.id).getString();
            if (m > 1) strong.add(n); else if (m < 1) weak.add(n);
        }
        Component none = Component.translatable("bestiary.craftsmithing.nothing");
        g.pose().pushPose();
        g.pose().translate(left + INFO_X + 4, top + INFO_Y + 4, 0);
        g.pose().scale(SMALL, SMALL, 1);
        int x = 0, y = 0, w = (int) ((INFO_W - 8) / SMALL);
        Component tn = Component.translatable("damage_type.craftsmithing." + type);
        g.fill(x, y, x + font.width(tn) + 6, y + 11, typeColour(type));
        g.drawString(font, tn, x + 3, y + 2, 0xFF1A1A1A, false);
        y += 15;
        y = line(g, "strong_vs", strong.isEmpty() ? none : Component.literal(String.join(", ", strong)).withStyle(ChatFormatting.GREEN), x, y, w);
        y = line(g, "weak_vs", weak.isEmpty() ? none : Component.literal(String.join(", ", weak)).withStyle(ChatFormatting.RED), x, y, w);
        String note = "bestiary.craftsmithing.weapon." + BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
        if (net.minecraft.client.resources.language.I18n.exists(note)) wrap(g, Component.translatable(note).withStyle(ChatFormatting.ITALIC), x, y + 2, w, FADED, 6);
        g.pose().popPose();
    }

    /** the bookmark's list of factions, hanging below it */
    void renderFactions(GuiGraphics g, int mx, int my) {
        int x = left + MARK_X, y = top + MARK_Y + MARK_H + 2, w = 0;
        for (String f : factions) w = Math.max(w, font.width(factionName(f)));
        w += 10;
        int h = 14 + factions.size() * 11;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFB01818);
        g.fill(x, y, x + w, y + h, 0xFF2A2A2A);
        g.drawString(font, Component.translatable("bestiary.craftsmithing.factions"), x + 5, y + 3, LABEL, false);
        for (int i = 0; i < factions.size(); i++) {
            int ry = y + 14 + i * 11;
            boolean on = hover(mx, my, x, ry - 1, w, 11);
            if (on) g.fill(x + 1, ry - 1, x + w - 1, ry + 10, 0x40FFFFFF);
            g.drawString(font, factionName(factions.get(i)), x + 5, ry + 1, i == faction ? LABEL : INK, false);
        }
        g.pose().popPose();
    }

    static int lorePages(int lines) { return Math.max(1, (lines + LORE_LINES - 1) / LORE_LINES); }

    void arrow(GuiGraphics g, String text, int x, int y, boolean on, int mx, int my) {
        int c = !on ? 0xFF6A6A6A : hover(mx, my, x - 2, y - 2, font.width(text) + 4, 12) ? LABEL : INK;
        g.drawString(font, text, x, y, c, false);
    }

    /** "Label:" then the value under it, wrapped; returns where the next line goes */
    int line(GuiGraphics g, String label, Component value, int x, int y, int w) {
        g.drawString(font, Component.translatable("bestiary.craftsmithing." + label), x, y, LABEL, false);
        return wrap(g, value, x, y + 9, w, INK, 3) + 3;
    }

    int wrap(GuiGraphics g, Component text, int x, int y, int w, int colour, int maxLines) {
        List<FormattedCharSequence> lines = font.split(text, w);
        for (int i = 0; i < lines.size() && i < maxLines; i++, y += 9) g.drawString(font, lines.get(i), x, y, colour, false);
        return y;
    }

    static Component factionName(String f) {
        if (WEAPONS.equals(f)) return Component.translatable("bestiary.craftsmithing.weapons");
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
        if (picking) {
            int x = left + MARK_X, y = top + MARK_Y + MARK_H + 2, w = 0;
            for (String f : factions) w = Math.max(w, font.width(factionName(f)));
            w += 10;
            for (int i = 0; i < factions.size(); i++)
                if (hover(mx, my, x, y + 13 + i * 11, w, 11)) { faction = i; turnTo(Math.max(0, firstSeen())); break; }
            picking = false;
            return true;
        }
        if (hover(mx, my, left + MARK_X, top + MARK_Y, MARK_W, MARK_H) && !factions.isEmpty()) { picking = true; click(); return true; }
        List<ClientBestiary.Entry> list = shown();
        int by = top + H - 13, cx = left + W / 2;
        if (hover(mx, my, cx - 36, by - 2, 10, 12) && page > 0) { turnTo(page - 1); return true; }
        if (hover(mx, my, cx + 26, by - 2, 10, 12) && page < pages() - 1) { turnTo(page + 1); return true; }
        if (weaponsTab()) return super.mouseClicked(mx, my, button);
        ClientBestiary.Entry e = list.isEmpty() ? null : list.get(Mth.clamp(page, 0, list.size() - 1));
        if (e == null || !ClientBestiary.seen(e)) return super.mouseClicked(mx, my, button);
        int n = e.drops().size();
        if (n > DROPS_SHOWN) {
            if (hover(mx, my, left + DROP_X + DROP_W - 20, top + DROP_Y - 13, 9, 12) && drop > 0) { drop--; click(); return true; }
            if (hover(mx, my, left + DROP_X + DROP_W - 9, top + DROP_Y - 13, 9, 12) && drop < n - DROPS_SHOWN) { drop++; click(); return true; }
        }
        int bottom = top + INFO_Y + INFO_H - 14;
        if (lore) {
            int pages = lorePages(font.split(Component.translatable(e.key("lore")), (int) ((INFO_W - 8) / SMALL)).size());
            int rx = left + INFO_X + INFO_W - 4;
            String num = (lorePage + 1) + "/" + pages;
            if (pages > 1 && hover(mx, my, rx - 8, bottom, 10, 14)) { if (lorePage < pages - 1) { lorePage++; click(); } return true; }
            if (pages > 1 && hover(mx, my, rx - 18 - font.width(num), bottom, 10, 14)) { if (lorePage > 0) { lorePage--; click(); } return true; }
            if (hover(mx, my, left + INFO_X, bottom, 45, 14)) { lore = false; click(); return true; }
        } else if (hover(mx, my, left + INFO_X, bottom, INFO_W, 14)) { lore = true; lorePage = 0; click(); return true; }
        if (hover(mx, my, left + VIEW_X, top + VIEW_Y, VIEW_W, VIEW_H)) { dragging = true; return true; }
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
        int n = pages();
        if (n > 0 && !picking) { int p = Mth.clamp(page - (int) Math.signum(sy), 0, n - 1); if (p != page) turnTo(p); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int n = pages();
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT && page > 0) { turnTo(page - 1); return true; }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT && page < n - 1) { turnTo(page + 1); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
