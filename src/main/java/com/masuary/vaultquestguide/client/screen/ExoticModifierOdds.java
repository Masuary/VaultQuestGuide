package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.VaultMod;
import iskallia.vault.client.atlas.TextureAtlasRegion;
import iskallia.vault.config.VaultModifierPoolsConfig;
import iskallia.vault.core.vault.modifier.registry.VaultModifierRegistry;
import iskallia.vault.core.vault.modifier.spi.VaultModifier;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModTextureAtlases;
import iskallia.vault.item.crystal.modifiers.CrystalModifiers;
import iskallia.vault.util.SidedHelper;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;

/** Port of Vault Hunters' package-private QuestModifierOddsPreview: each random vault modifier's chance on a plain crystal and with 4 Exotic. */
final class ExoticModifierOdds {

    static final String PREVIEW_ID = "exotic_modifiers";
    private static final ResourceLocation NO_MODIFIER_ID = VaultMod.id("dummy");
    private static final int PANEL = 0xEB17201C;
    private static final int LABEL = 0xDDDDDD;
    private static final int MUTED = 0x9A9A9A;
    private static final int EXOTIC = 0xFCB903;
    private static final int PAD = 8;
    private static final int HEADER_HEIGHT = 18;
    private static final int ROW_HEIGHT = 22;
    private static final int ICON_SIZE = 16;
    private static final int ICON_GAP = 5;
    private static final int COLUMN_WIDTH = 44;
    private static final int PERCENT_ROOM = 40;
    private static final String ELLIPSIS = "...";

    record Row(Optional<TextureAtlasRegion> icon, String name, int nameColor, String description, double plainChance, double exoticChance) {
    }

    private List<Row> rows = List.of();
    private int rowsLevel = -1;
    private VaultModifierPoolsConfig rowsPools;
    private List<Component> hoveredTooltip = List.of();

    int height() {
        return HEADER_HEIGHT + currentRows().size() * ROW_HEIGHT + 4;
    }

    List<Component> hoveredTooltip() {
        return hoveredTooltip;
    }

    void render(PoseStack pose, int x, int y, int width, int mouseX, int mouseY) {
        hoveredTooltip = List.of();
        GuiComponent.fill(pose, x, y, x + width, y + height(), PANEL);
        int exoticRight = x + width - PAD;
        int plainRight = exoticRight - COLUMN_WIDTH;
        GuiPainter.textRight(pose, new TextComponent("Plain"), plainRight, y + 6, MUTED, true);
        GuiPainter.textRight(pose, new TextComponent("4 Exotic"), exoticRight, y + 6, EXOTIC, true);
        int textLeft = x + PAD + ICON_SIZE + ICON_GAP;
        int textWidth = Math.max(0, plainRight - PERCENT_ROOM - textLeft);
        int rowTop = y + HEADER_HEIGHT;
        for (Row row : currentRows()) {
            int iconY = rowTop + 2;
            row.icon().ifPresent(icon -> drawIcon(pose, icon, x + PAD, iconY));
            GuiPainter.text(pose, new TextComponent(fitText(row.name(), textWidth)), textLeft, rowTop + 1, row.nameColor(), true);
            GuiPainter.text(pose, new TextComponent(fitText(row.description(), textWidth)), textLeft, rowTop + 11, MUTED, true);
            GuiPainter.textRight(pose, new TextComponent(percent(row.plainChance())), plainRight, rowTop + 6, LABEL, true);
            GuiPainter.textRight(pose, new TextComponent(percent(row.exoticChance())), exoticRight, rowTop + 6, EXOTIC, true);
            if (mouseX >= x && mouseX < x + width && mouseY >= rowTop && mouseY < rowTop + ROW_HEIGHT) {
                hoveredTooltip = tooltipOf(row);
            }
            rowTop += ROW_HEIGHT;
        }
    }

    private static void drawIcon(PoseStack pose, TextureAtlasRegion icon, int x, int y) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        icon.blit(pose, x, y, 0, ICON_SIZE, ICON_SIZE);
    }

    private List<Row> currentRows() {
        int level = shownLevel();
        VaultModifierPoolsConfig pools = ModConfigs.VAULT_MODIFIER_POOLS;
        if (level != rowsLevel || pools != rowsPools) {
            rows = rowsAt(level, pools);
            rowsLevel = level;
            rowsPools = pools;
        }
        return rows;
    }

    private static List<Row> rowsAt(int level, VaultModifierPoolsConfig pools) {
        if (pools == null) {
            return List.of();
        }
        Set<ResourceLocation> modifierIds = new LinkedHashSet<>(pools.modifierIdsOf(CrystalModifiers.EXOTIC_RANDOM_MODIFIER_POOL, level));
        modifierIds.addAll(pools.modifierIdsOf(CrystalModifiers.RANDOM_MODIFIER_POOL, level));
        modifierIds.remove(NO_MODIFIER_ID);
        List<Row> rows = new ArrayList<>();
        for (ResourceLocation modifierId : modifierIds) {
            VaultModifierRegistry.getOpt(modifierId).ifPresent(modifier -> rows.add(rowOf((VaultModifier<?>) modifier, level, pools)));
        }
        return List.copyOf(rows);
    }

    private static Row rowOf(VaultModifier<?> modifier, int level, VaultModifierPoolsConfig pools) {
        ResourceLocation modifierId = modifier.getId();
        return new Row(
                modifier.getIcon().map(location -> TextureAtlasRegion.of(ModTextureAtlases.MODIFIERS, location)),
                modifier.getDisplayName(),
                modifier.getDisplayTextColor().getValue(),
                modifier.getDisplayDescriptionFormatted(1),
                pools.chanceOf(CrystalModifiers.RANDOM_MODIFIER_POOL, level, modifierId),
                pools.chanceOf(CrystalModifiers.EXOTIC_RANDOM_MODIFIER_POOL, level, modifierId));
    }

    private static int shownLevel() {
        Minecraft minecraft = Minecraft.getInstance();
        int playerLevel = minecraft.player == null ? 0 : SidedHelper.getVaultLevel(minecraft.player);
        return Math.max(playerLevel, ModConfigs.VAULT_ALTAR.EXOTIC_CHOICE_MIN_LEVEL);
    }

    private static String percent(double chance) {
        if (chance <= 0.0) {
            return "-";
        }
        double shown = chance * 100.0;
        return shown < 10.0 ? String.format(Locale.ROOT, "%.1f%%", shown) : Math.round(shown) + "%";
    }

    private static String fitText(String text, int maxWidth) {
        Font font = Minecraft.getInstance().font;
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && font.width(cut + ELLIPSIS) > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + ELLIPSIS;
    }

    private static List<Component> tooltipOf(Row row) {
        return List.of(
                new TextComponent(row.name()).withStyle(style -> style.withColor(row.nameColor())),
                new TextComponent(row.description()).withStyle(style -> style.withColor(LABEL)));
    }
}
