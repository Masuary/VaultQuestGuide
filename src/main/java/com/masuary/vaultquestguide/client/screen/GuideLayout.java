package com.masuary.vaultquestguide.client.screen;

/** Book geometry in GUI units, relative to the window's top-left corner; matches the approved showcase mockup. */
public final class GuideLayout {

    public static final int WINDOW_WIDTH = 456;
    public static final int WINDOW_HEIGHT = 284;
    public static final int TAB_RISE = 25;
    public static final int NEEDED_WIDTH = WINDOW_WIDTH + 16;
    public static final int NEEDED_HEIGHT = WINDOW_HEIGHT + TAB_RISE + 8;

    public static final int PADDING = 8;
    public static final int TAB_STEP = 30;
    public static final int TAB_WIDTH = 28;

    public static final int MAP_X = PADDING;
    public static final int MAP_Y = 31;
    public static final int MAP_WIDTH = 218;
    public static final int MAP_HEIGHT = 245;
    public static final int LANE_HEIGHT = 39;
    public static final int NODE_SIZE = 22;
    public static final int NODE_STEP = 29;

    public static final int DETAIL_X = MAP_X + MAP_WIDTH + PADDING;
    public static final int DETAIL_Y = MAP_Y;
    public static final int DETAIL_WIDTH = WINDOW_WIDTH - PADDING - DETAIL_X;
    public static final int DETAIL_CONTENT_TOP = DETAIL_Y + 42;
    public static final int FOOTER_Y = WINDOW_HEIGHT - 28;
    public static final int DETAIL_CONTENT_HEIGHT = FOOTER_Y - 4 - DETAIL_CONTENT_TOP;

    public static final int SCROLL_TRACK_WIDTH = 8;
    public static final int DETAIL_CONTENT_WIDTH = DETAIL_WIDTH - SCROLL_TRACK_WIDTH - 2;

    private GuideLayout() {
    }
}
