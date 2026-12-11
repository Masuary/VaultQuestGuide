package com.masuary.vaultquestguide.client.screen;

/**
 * Book geometry in GUI units, relative to the window's top-left corner; the full size matches the approved showcase mockup.
 * When the GUI is smaller than that (Vault Hunters' "Fit Screens to Window" off), the window gives up detail pane width and
 * height, which both scroll, the way VH's own quest book shrinks to the window.
 */
public record GuideLayout(int windowWidth, int windowHeight) {

    public static final int FULL_WINDOW_WIDTH = 456;
    public static final int FULL_WINDOW_HEIGHT = 284;
    public static final int TAB_RISE = 25;
    public static final int NEEDED_WIDTH = FULL_WINDOW_WIDTH + 16;
    public static final int NEEDED_HEIGHT = FULL_WINDOW_HEIGHT + TAB_RISE + 8;

    public static final int PADDING = 8;
    public static final int TAB_STEP = 30;
    public static final int TAB_WIDTH = 28;

    public static final int MAP_X = PADDING;
    public static final int MAP_Y = 31;
    public static final int MAP_WIDTH = 218;
    public static final int LANE_HEIGHT = 39;
    public static final int NODE_SIZE = 22;
    public static final int NODE_STEP = 29;

    public static final int DETAIL_X = MAP_X + MAP_WIDTH + PADDING;
    public static final int DETAIL_Y = MAP_Y;
    public static final int DETAIL_CONTENT_TOP = DETAIL_Y + 42;
    public static final int FOOTER_HEIGHT = 28;

    public static final int SCROLL_TRACK_WIDTH = 8;

    private static final int SCREEN_MARGIN = 4;
    private static final int MIN_DETAIL_WIDTH = 176;
    private static final int MIN_WINDOW_WIDTH = DETAIL_X + MIN_DETAIL_WIDTH + PADDING;
    private static final int MIN_WINDOW_HEIGHT = 200;

    public static GuideLayout fitting(int guiWidth, int guiHeight) {
        return new GuideLayout(
                clamp(guiWidth - 2 * SCREEN_MARGIN, MIN_WINDOW_WIDTH, FULL_WINDOW_WIDTH),
                clamp(guiHeight - TAB_RISE - 2 * SCREEN_MARGIN, MIN_WINDOW_HEIGHT, FULL_WINDOW_HEIGHT));
    }

    public int mapHeight() {
        return windowHeight - MAP_Y - PADDING;
    }

    public int detailWidth() {
        return windowWidth - PADDING - DETAIL_X;
    }

    public int footerY() {
        return windowHeight - FOOTER_HEIGHT;
    }

    public int detailContentHeight() {
        return footerY() - 4 - DETAIL_CONTENT_TOP;
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
