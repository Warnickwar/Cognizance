package org.warnickwar.cognizance.client.render;

import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class DebugSystemControlMenu extends Screen {

    private static final Component DEBUG_SCREEN_ID = Component.translatable("menu.cognizance.debug.title");

    private final Minecraft client;

    public DebugSystemControlMenu(Minecraft client) {
        super(DEBUG_SCREEN_ID);
        this.client = client;
    }

    // TODO: Render Pain
    //  Could actually be easier now with what I did in the Basic Renderer
    @SuppressWarnings("unused")
    @Override
    public void render(@NotNull GuiGraphics p_281549_, int p_281550_, int p_282878_, float p_282465_) {
        Tesselator tess = Tesselator.getInstance();

        double scale = client.getWindow().getGuiScale();


        super.render(p_281549_, p_281550_, p_282878_, p_282465_);
    }

}
