package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.GuiTextures;
import com.masuary.vaultquestguide.client.render.NineSlice;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.helper.GuiMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A Vault Hunters nine-slice button; rebuilt every frame from the current state, so it holds no listeners. */
record GuideButton(int x, int y, int width, int height, Component label, boolean green, boolean enabled, boolean pulse, Runnable action) {

    private static final int READY_GLOW = 0xFFD45A;

    boolean hovered(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    void render(PoseStack pose, double mouseX, double mouseY, long now) {
        if (enabled && pulse) {
            int alpha = (int) (40 + 160 * GuiMotion.pulse(now, 1600L));
            GuiPainter.outline(pose, x - 1, y - 1, width + 2, height + 2, alpha << 24 | READY_GLOW);
        }
        GuiPainter.nineSlice(pose, background(hovered(mouseX, mouseY)), x, y, width, height);
        int color = enabled ? 0xFFFFFF : 0xA0A0A0;
        GuiPainter.textCentered(pose, label, x + width / 2.0F, y + (height - 8) / 2.0F, color, true);
    }

    private NineSlice background(boolean hovered) {
        if (!enabled) {
            return green ? GuiTextures.BUTTON_GREEN_DISABLED : GuiTextures.BUTTON_GRAY_DISABLED;
        }
        if (hovered) {
            return green ? GuiTextures.BUTTON_GREEN_HOVER : GuiTextures.BUTTON_GRAY_HOVER;
        }
        return green ? GuiTextures.BUTTON_GREEN : GuiTextures.BUTTON_GRAY;
    }

    boolean click(double mouseX, double mouseY) {
        if (!enabled || !hovered(mouseX, mouseY)) {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        action.run();
        return true;
    }
}
