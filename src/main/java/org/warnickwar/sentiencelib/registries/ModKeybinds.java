package org.warnickwar.sentiencelib.registries;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.lwjgl.glfw.GLFW;
import org.warnickwar.sentiencelib.Constants;
import org.warnickwar.sentiencelib.client.render.DebugSystemControlMenu;

public class ModKeybinds {

    public static final String CATEGORY_DEBUG = "key.categories.sentiencelib.debug";

    public static final KeyMapping DEBUG_TOGGLE = new KeyMapping(
        "key.sentiencelib.debug_toggle",
        InputConstants.Type.KEYSYM,
        InputConstants.UNKNOWN.getValue(),
        CATEGORY_DEBUG
    );

    public static final KeyMapping[] MOD_KEYS = {DEBUG_TOGGLE};

    @SuppressWarnings("unused")
    public static void onKeyPress(int key, int scancode, int action, int modifiers) {
        long windowNum = Minecraft.getInstance().getWindow().getWindow();
        boolean isShiftDown = InputConstants.isKeyDown(windowNum, GLFW.GLFW_KEY_LEFT_SHIFT) ||
            InputConstants.isKeyDown(windowNum, GLFW.GLFW_KEY_RIGHT_SHIFT);
        while (ModKeybinds.DEBUG_TOGGLE.consumeClick()) {
            if (isShiftDown) {
                Minecraft.getInstance().pushGuiLayer(new DebugSystemControlMenu(Minecraft.getInstance()));
            } else {
                Constants.DEBUG = !Constants.DEBUG;
                TextColor res = Constants.DEBUG ? Constants.CHAT_COLOR.Enabled : Constants.CHAT_COLOR.Disabled;
                Minecraft.getInstance().gui.getChat().addMessage(Component.translatable("debug.sentiencelib.debug_view_toggle", Component.translatable(Constants.DEBUG ? "debug.sentiencelib.debug_view_on" : "debug.sentiencelib.debug_view_off").withStyle(org -> org.withBold(true).withColor(res))));
            }
        }
    }

}
