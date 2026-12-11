package com.masuary.vaultquestguide.client.render;

import net.minecraft.resources.ResourceLocation;

/** Vault Hunters' own GUI textures, drawn straight from their files in the_vault's resources. */
public final class GuiTextures {

    public static final NineSlice WINDOW = slice("screen/default_window_background.9", 13, 5, true);
    public static final NineSlice INSET_BLACK = slice("screen/inset_black_background.9", 5, 1, true);
    public static final NineSlice INSET_DARK = slice("screen/inset_dark_grey_background.9", 5, 1, true);
    public static final NineSlice INSET_GREY = slice("screen/inset_grey_background.9", 5, 1, true);
    public static final NineSlice BUTTON_GREEN = slice("screen/button/green/normal.9", 13, 4, false);
    public static final NineSlice BUTTON_GREEN_HOVER = slice("screen/button/green/hover.9", 13, 4, false);
    public static final NineSlice BUTTON_GREEN_DISABLED = slice("screen/button/green/disabled.9", 13, 4, false);
    public static final NineSlice BUTTON_GRAY = slice("screen/button/gray/normal.9", 13, 4, false);
    public static final NineSlice BUTTON_GRAY_HOVER = slice("screen/button/gray/hover.9", 13, 4, false);
    public static final NineSlice BUTTON_GRAY_DISABLED = slice("screen/button/gray/disabled.9", 13, 4, false);

    public static final Sprite TAB_TOP = sprite("screen/tab_background_top", 28, 24);
    public static final Sprite TAB_TOP_SELECTED = sprite("screen/tab_background_top_selected", 28, 32);
    public static final Sprite TAB_TOP_DISABLED = sprite("screen/tab_background_top_disabled", 28, 32);
    public static final Sprite ITEM_SLOT = sprite("screen/inset_item_slot_background", 18, 18);
    public static final Sprite SCROLL_HANDLE = sprite("screen/scroll_handle_slim", 6, 27);
    public static final Sprite SCROLL_HANDLE_DISABLED = sprite("screen/scroll_handle_disabled_slim", 6, 27);
    public static final Sprite CHAMPION_BADGE = new Sprite(ResourceLocation.fromNamespaceAndPath("the_vault", "textures/entity/champion/badge.png"), 16, 16);

    private GuiTextures() {
    }

    public record Sprite(ResourceLocation location, int width, int height) {
    }

    public static ResourceLocation questIcon(String iconName) {
        return ResourceLocation.fromNamespaceAndPath("the_vault", "textures/gui/quests/" + iconName + ".png");
    }

    public static ResourceLocation location(NineSlice slice) {
        return ResourceLocation.fromNamespaceAndPath("the_vault", "textures/gui/" + slice.texturePath() + ".png");
    }

    private static NineSlice slice(String path, int size, int border, boolean gutter) {
        return new NineSlice(path, size, size, border, gutter);
    }

    private static Sprite sprite(String path, int width, int height) {
        return new Sprite(ResourceLocation.fromNamespaceAndPath("the_vault", "textures/gui/" + path + ".png"), width, height);
    }
}
