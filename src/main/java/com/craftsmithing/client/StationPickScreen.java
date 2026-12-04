package com.craftsmithing.client;

import com.craftsmithing.station.StationPlan;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The Tier 1 Station Blueprints' menu: pick which station's outline to show. */
public class StationPickScreen extends Screen {
    public StationPickScreen() { super(Component.translatable("screen.craftsmithing.station_pick")); }

    @Override
    protected void init() {
        StationPlan[] plans = StationPlan.values();
        int w = 180, h = 20, gap = 6, top = height / 2 - (plans.length * (h + gap)) / 2;
        for (int i = 0; i < plans.length; i++) {
            StationPlan p = plans[i];
            Component name = Component.translatable("station.craftsmithing." + p.id);
            Button b = Button.builder(p == StationGhost.chosen ? Component.literal("> ").append(name).append(" <") : name, btn -> {
                StationGhost.chosen = p;
                if (minecraft != null && minecraft.player != null)
                    minecraft.player.displayClientMessage(Component.translatable("message.craftsmithing.station.chosen", name), true);
                onClose();
            }).bounds(width / 2 - w / 2, top + i * (h + gap), w, h).build();
            b.setTooltip(Tooltip.create(Component.translatable("station.craftsmithing." + p.id + ".needs")));
            addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFFFFF);
    }

    @Override public boolean isPauseScreen() { return false; }
}
