package org.warnickwar.cognizance.registries;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.lwjgl.glfw.GLFW;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.client.render.DebugSystemControlMenu;

public class ModKeybinds {

    public static final String CATEGORY_DEBUG = "key.categories.cognizance.debug";

    public static final KeyMapping DEBUG_TOGGLE = new KeyMapping(
        "key.cognizance.debug_toggle",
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
                Minecraft.getInstance().gui.getChat().addMessage(Component.translatable("debug.cognizance.debug_prefix", Constants.MODSHORT,
                    Component.translatable("debug.cognizance.debug_view_toggle",
                            Component.translatable(Constants.DEBUG ? "debug.cognizance.debug_view_on" : "debug.cognizance.debug_view_off")
                                .withStyle(style -> style.withColor(res)))
                        .withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false)))
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            }
        }
    }

}
