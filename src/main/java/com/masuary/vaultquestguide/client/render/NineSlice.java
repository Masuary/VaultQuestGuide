package com.masuary.vaultquestguide.client.render;

import java.util.ArrayList;
import java.util.List;

/**
 * A stretchable texture with a fixed border. Vault Hunters' {@code .9} textures keep their slices apart with a fully
 * transparent 1 px row and column, which {@code gutter} skips.
 */
public record NineSlice(String texturePath, int textureWidth, int textureHeight, int border, boolean gutter) {

    public NineSlice {
        int expectedMinimum = border * 2 + (gutter ? 3 : 1);
        if (textureWidth < expectedMinimum || textureHeight < expectedMinimum) {
            throw new IllegalArgumentException(texturePath + " is too small for a " + border + " px border");
        }
    }

    public record Piece(int sourceX, int sourceY, int sourceWidth, int sourceHeight, int targetX, int targetY, int targetWidth, int targetHeight) {
    }

    public List<Piece> pieces(int width, int height) {
        int centreSourceStart = border + (gutter ? 1 : 0);
        int centreSourceEnd = textureWidth - border - (gutter ? 1 : 0);
        int centreSourceEndVertical = textureHeight - border - (gutter ? 1 : 0);
        int[][] columns = {
                {0, border, 0, border},
                {centreSourceStart, centreSourceEnd - centreSourceStart, border, width - border * 2},
                {textureWidth - border, border, width - border, border},
        };
        int[][] rows = {
                {0, border, 0, border},
                {centreSourceStart, centreSourceEndVertical - centreSourceStart, border, height - border * 2},
                {textureHeight - border, border, height - border, border},
        };
        List<Piece> pieces = new ArrayList<>(9);
        for (int[] row : rows) {
            for (int[] column : columns) {
                if (column[3] <= 0 || row[3] <= 0) {
                    continue;
                }
                pieces.add(new Piece(column[0], row[0], column[1], row[1], column[2], row[2], column[3], row[3]));
            }
        }
        return pieces;
    }
}
