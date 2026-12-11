package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.GuiTextures;
import com.masuary.vaultquestguide.client.render.NineSlice;
import com.mojang.blaze3d.vertex.PoseStack;

/** A vertically scrolling region with Vault Hunters' slim scrollbar on its right edge. */
final class ScrollArea {

    private static final int HANDLE_WIDTH = 6;
    private static final int HANDLE_HEIGHT = 27;
    private static final double WHEEL_STEP = 20.0;

    private final NineSlice track;
    private int x;
    private int y;
    private int width;
    private int height;
    private int contentHeight;
    private double offset;
    private double dragStartMouseY = Double.NaN;
    private double dragStartOffset;

    ScrollArea(NineSlice track) {
        this.track = track;
    }

    void place(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    void setContentHeight(int contentHeight) {
        this.contentHeight = contentHeight;
        clamp();
    }

    void reset() {
        offset = 0.0;
    }

    int viewportWidth() {
        return width - GuideLayout.SCROLL_TRACK_WIDTH - 2;
    }

    int offset() {
        return (int) Math.round(offset);
    }

    int x() {
        return x;
    }

    int y() {
        return y;
    }

    int height() {
        return height;
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    boolean viewportContains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + viewportWidth() && mouseY >= y && mouseY < y + height;
    }

    private int overflow() {
        return Math.max(0, contentHeight - height);
    }

    private int trackX() {
        return x + width - GuideLayout.SCROLL_TRACK_WIDTH;
    }

    private int handleY() {
        int travel = height - 2 - HANDLE_HEIGHT;
        return overflow() == 0 ? y + 1 : y + 1 + (int) Math.round(offset / overflow() * travel);
    }

    void renderBar(PoseStack pose) {
        GuiPainter.nineSlice(pose, track, trackX(), y, GuideLayout.SCROLL_TRACK_WIDTH, height);
        GuiPainter.sprite(pose, overflow() > 0 ? GuiTextures.SCROLL_HANDLE : GuiTextures.SCROLL_HANDLE_DISABLED, trackX() + 1, handleY());
    }

    boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!contains(mouseX, mouseY) || overflow() == 0) {
            return false;
        }
        offset -= delta * WHEEL_STEP;
        clamp();
        return true;
    }

    boolean mouseClicked(double mouseX, double mouseY) {
        if (overflow() == 0 || mouseX < trackX() || mouseX >= trackX() + GuideLayout.SCROLL_TRACK_WIDTH || mouseY < y || mouseY >= y + height) {
            return false;
        }
        int handleTop = handleY();
        if (mouseY >= handleTop && mouseY < handleTop + HANDLE_HEIGHT) {
            dragStartMouseY = mouseY;
            dragStartOffset = offset;
        } else {
            offset += (mouseY < handleTop ? -1 : 1) * height * 0.9;
            clamp();
        }
        return true;
    }

    boolean mouseDragged(double mouseY) {
        if (Double.isNaN(dragStartMouseY)) {
            return false;
        }
        int travel = height - 2 - HANDLE_HEIGHT;
        offset = dragStartOffset + (mouseY - dragStartMouseY) / Math.max(1, travel) * overflow();
        clamp();
        return true;
    }

    void mouseReleased() {
        dragStartMouseY = Double.NaN;
    }

    void scrollIntoView(int contentY, int contentBottom) {
        if (contentY < offset) {
            offset = contentY;
        } else if (contentBottom > offset + height) {
            offset = contentBottom - height;
        }
        clamp();
    }

    private void clamp() {
        offset = Math.max(0.0, Math.min(overflow(), offset));
    }
}
