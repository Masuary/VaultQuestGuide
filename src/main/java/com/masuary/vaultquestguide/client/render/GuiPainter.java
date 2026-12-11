package com.masuary.vaultquestguide.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Drawing primitives in GUI units: VH nine-slices and sprites, bars, text and items. */
public final class GuiPainter {

    public static final int PROGRESS_GREEN = 0xFF4FA83A;
    public static final int PROGRESS_GREEN_TOP = 0xFF7FD45E;
    public static final int PROGRESS_BLUE = 0xFF3C78C8;
    public static final int PROGRESS_BLUE_TOP = 0xFF6FA2E6;
    public static final int PROGRESS_GOLD = 0xFFE0A526;
    public static final int PROGRESS_GOLD_TOP = 0xFFFFE08A;
    private static final String ELLIPSIS = "...";

    private GuiPainter() {
    }

    public static void nineSlice(PoseStack pose, NineSlice slice, int x, int y, int width, int height) {
        bind(GuiTextures.location(slice));
        for (NineSlice.Piece piece : slice.pieces(width, height)) {
            GuiComponent.blit(pose, x + piece.targetX(), y + piece.targetY(), piece.targetWidth(), piece.targetHeight(),
                    piece.sourceX(), piece.sourceY(), piece.sourceWidth(), piece.sourceHeight(), slice.textureWidth(), slice.textureHeight());
        }
    }

    public static void sprite(PoseStack pose, GuiTextures.Sprite sprite, int x, int y) {
        sprite(pose, sprite.location(), x, y, sprite.width(), sprite.height(), sprite.width(), sprite.height());
    }

    public static void sprite(PoseStack pose, ResourceLocation texture, int x, int y, int width, int height, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, width, height, 0, 0, textureWidth, textureHeight, textureWidth, textureHeight);
    }

    public static void tinted(PoseStack pose, ResourceLocation texture, int x, int y, int size, float red, float green, float blue, float alpha) {
        RenderSystem.setShaderColor(red, green, blue, alpha);
        sprite(pose, texture, x, y, size, size, 16, 16);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void questIcon(PoseStack pose, String iconName, int x, int y, int size, float brightness) {
        RenderSystem.setShaderColor(brightness, brightness, brightness, 1.0F);
        sprite(pose, GuiTextures.questIcon(iconName), x, y, size, size, 16, 16);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void progressBar(PoseStack pose, int x, int y, int width, int height, float fraction, int fill, int fillTop) {
        nineSlice(pose, GuiTextures.INSET_BLACK, x, y, width, height);
        int filled = Math.round((width - 2) * Math.max(0.0F, Math.min(1.0F, fraction)));
        if (filled > 0) {
            GuiComponent.fill(pose, x + 1, y + 1, x + 1 + filled, y + height - 1, fill);
            GuiComponent.fill(pose, x + 1, y + 1, x + 1 + filled, y + 2, fillTop);
        }
    }

    public static void outline(PoseStack pose, int x, int y, int width, int height, int color) {
        GuiComponent.fill(pose, x, y, x + width, y + 1, color);
        GuiComponent.fill(pose, x, y + height - 1, x + width, y + height, color);
        GuiComponent.fill(pose, x, y + 1, x + 1, y + height - 1, color);
        GuiComponent.fill(pose, x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public static void text(PoseStack pose, Component text, float x, float y, int color, boolean shadow) {
        Font font = Minecraft.getInstance().font;
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    public static void text(PoseStack pose, FormattedCharSequence text, float x, float y, int color, boolean shadow) {
        Font font = Minecraft.getInstance().font;
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    /** The text cut to maxWidth GUI units with a trailing ellipsis when it does not fit. */
    public static FormattedCharSequence fitted(Component text, int maxWidth) {
        Font font = Minecraft.getInstance().font;
        if (font.width(text) <= maxWidth) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width(ELLIPSIS)));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of(ELLIPSIS)));
    }

    public static String fitted(String text, int maxWidth) {
        Font font = Minecraft.getInstance().font;
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width(ELLIPSIS))).stripTrailing() + ELLIPSIS;
    }

    public static void textRight(PoseStack pose, Component text, float right, float y, int color, boolean shadow) {
        text(pose, text, right - Minecraft.getInstance().font.width(text), y, color, shadow);
    }

    public static void textCentered(PoseStack pose, Component text, float centre, float y, int color, boolean shadow) {
        text(pose, text, centre - Minecraft.getInstance().font.width(text) / 2.0F, y, color, shadow);
    }

    public static void smallText(PoseStack pose, Component text, float x, float y, int color, boolean shadow) {
        pose.pushPose();
        pose.translate(x, y, 0.0);
        pose.scale(0.75F, 0.75F, 1.0F);
        text(pose, text, 0.0F, 0.0F, color, shadow);
        pose.popPose();
    }

    /** Draws an item at GUI position with the item renderer, which ignores the PoseStack and needs the model-view matrix moved instead. */
    public static void item(PoseStack pose, ItemStack stack, float x, float y, float size) {
        if (stack.isEmpty()) {
            return;
        }
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.mulPoseMatrix(pose.last().pose());
        modelView.translate(x, y, 0.0);
        modelView.scale(size / 16.0F, size / 16.0F, 1.0F);
        RenderSystem.applyModelViewMatrix();
        Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, 0, 0);
        modelView.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    public static void itemWithCount(PoseStack pose, ItemStack stack, int x, int y) {
        item(pose, stack, x, y, 16.0F);
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.mulPoseMatrix(pose.last().pose());
        RenderSystem.applyModelViewMatrix();
        Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(Minecraft.getInstance().font, stack, x, y);
        modelView.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    /** Clips drawing to a GUI-space rectangle; the screen draws without pose scaling, so GUI units map through the window's GUI scale. */
    public static void scissor(int x, int y, int width, int height) {
        com.mojang.blaze3d.platform.Window window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        RenderSystem.enableScissor(
                (int) Math.round(x * scale),
                (int) Math.round(window.getHeight() - (y + height) * scale),
                Math.max(0, (int) Math.round(width * scale)),
                Math.max(0, (int) Math.round(height * scale)));
    }

    public static void endScissor() {
        RenderSystem.disableScissor();
    }

    private static void bind(ResourceLocation texture) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, texture);
    }
}
