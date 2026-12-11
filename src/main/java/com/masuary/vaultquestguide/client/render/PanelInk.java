package com.masuary.vaultquestguide.client.render;

import iskallia.vault.client.gui.style.GuiStylePalette;
import iskallia.vault.client.gui.style.GuiStyleTextures;

/**
 * Text colours for the grey window panel under Vault Hunters' GUI style option. VH repaints the panel textures and its own
 * grey text itself; the guide's other panel colours are lifted to a readable shade of the same hue the way VH does it.
 */
public final class PanelInk {

    private PanelInk() {
    }

    public static int readable(int rgb) {
        GuiStylePalette palette = GuiStyleTextures.activeStyle().getPalette();
        return palette == null ? rgb : palette.readableOnPanel(rgb);
    }
}
