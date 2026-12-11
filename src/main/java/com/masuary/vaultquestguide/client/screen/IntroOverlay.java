package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.helper.GuiMotion;
import java.util.List;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;

/** First-open welcome, like Vault Hunters' own: the Remastered logo fades in and three lines type out before Begin. */
final class IntroOverlay {

    private static final ResourceLocation LOGO = ResourceLocation.fromNamespaceAndPath("the_vault", "textures/gui/title/remastered.png");
    private static final String[][] LINES = {
            {"Welcome, Hunter..."},
            {"Beyond the portal, untold treasures await.", "So do the dangers that guard them."},
            {"Gather your courage. Find your strength.", "Your story begins here."},
    };
    private static final long[] LINE_DELAYS = {900L, 2400L, 5600L};
    private static final long CHARACTER_MS = 30L;
    private static final long FINISHED_MS = 8250L;

    private long startedAt = -1L;

    void start(long now) {
        startedAt = now;
    }

    boolean isActive() {
        return startedAt >= 0L;
    }

    void finish() {
        startedAt = -1L;
    }

    List<GuideButton> render(PoseStack pose, int width, int height, int mouseX, int mouseY, long now, Runnable onBegin) {
        long elapsed = now - startedAt;
        boolean instant = GuiMotion.isOff();
        float centreX = width / 2.0F;
        int top = Math.max(8, height / 2 - 110);
        float logoAlpha = instant ? 1.0F : GuiMotion.progress(elapsed, 1100L);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, logoAlpha);
        GuiPainter.sprite(pose, LOGO, Math.round(centreX - 128), top, 256, 64, 1024, 256);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int lineY = top + 78;
        for (int group = 0; group < LINES.length; group++) {
            long groupElapsed = elapsed - GuiMotion.scaledMs(LINE_DELAYS[group]);
            int typed = instant ? Integer.MAX_VALUE : (int) Math.max(0L, groupElapsed / CHARACTER_MS);
            for (String line : LINES[group]) {
                String visible = line.substring(0, Math.min(line.length(), Math.max(0, typed)));
                GuiPainter.textCentered(pose, new TextComponent(visible), centreX, lineY, group == 0 ? 0xFFEED5 : 0xDDDDDD, true);
                typed -= line.length();
                lineY += 11;
            }
            lineY += 8;
        }
        boolean finished = instant || elapsed >= GuiMotion.scaledMs(FINISHED_MS);
        GuideButton button = new GuideButton(Math.round(centreX - 54), lineY + 14, 108, 24, new TextComponent(finished ? "Begin" : "Skip"), false, true, false, onBegin);
        button.render(pose, mouseX, mouseY, now);
        return List.of(button);
    }
}
