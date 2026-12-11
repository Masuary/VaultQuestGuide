package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.model.QuestIcons;
import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.PanelInk;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import iskallia.vault.client.gui.framework.ScreenRenderers;
import iskallia.vault.client.gui.framework.render.spi.IElementRenderer;
import iskallia.vault.client.gui.helper.GuiMotion;
import iskallia.vault.client.gui.helper.ObjectiveHudPreview;
import iskallia.vault.client.gui.helper.ScreenDrawHelper;
import iskallia.vault.client.gui.screen.options.ui.OptionsCanvas;
import iskallia.vault.client.render.ChampionRenderer;
import iskallia.vault.client.render.champion.ChampionBadgeTextures;
import iskallia.vault.entity.champion.ChampionAura;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.quest.base.Quest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Ports of QuestDisplayContainer's quest previews for a narrow pane; objective previews call Vault Hunters' own animated renderer. */
final class QuestPreviewRenderer {

    private static final int PANEL = 0xEB17201C;
    private static final int LABEL = 0xDDDDDD;
    private static final int ACCENT = 0x91D0B2;
    private static final int GOLD = 0xFCB903;
    private static final int ITEM_CELL = 42;

    private final OptionsCanvas canvas = new OptionsCanvas();
    private final ExoticModifierOdds modifierOdds = new ExoticModifierOdds();
    private ChampionAura selectedAura = ChampionAura.ETHEREAL;
    private ItemStack hoveredItem = ItemStack.EMPTY;

    record Hit(int x, int y, int width, int height, Runnable action) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    ItemStack hoveredItem() {
        return hoveredItem;
    }

    List<Component> hoveredTooltip() {
        return modifierOdds.hoveredTooltip();
    }

    int height(Quest quest, int width) {
        Quest.Presentation presentation = quest.getPresentation();
        if ("none".equals(presentation.visualStyle())) {
            return 0;
        }
        String preview = presentation.preview();
        if (ExoticModifierOdds.PREVIEW_ID.equals(preview)) {
            return modifierOdds.height();
        }
        if ("champion".equals(preview)) {
            return 132 + font().split(new TextComponent(championEffect()), width - 16).size() * 12;
        }
        if ("stash".equals(preview)) {
            return 140;
        }
        if ("tiers".equals(preview)) {
            return 84;
        }
        List<ItemStack> items = previewItems(quest);
        if (items.size() == 1) {
            return Math.max(80, 48 + font().split(items.get(0).getHoverName(), width).size() * 12);
        }
        int columns = Math.max(1, width / ITEM_CELL);
        return Math.max(80, (items.size() + columns - 1) / columns * ITEM_CELL + 8);
    }

    List<Hit> render(PoseStack pose, Quest quest, int x, int y, int width, int mouseX, int mouseY, long now) {
        hoveredItem = ItemStack.EMPTY;
        int height = height(quest, width);
        String preview = quest.getPresentation().preview();
        Optional<ObjectiveHudPreview.Kind> objective = objectiveKind(preview);
        List<Hit> hits = new ArrayList<>();
        if (objective.isPresent()) {
            GuiComponent.fill(pose, x, y, x + width, y + height, PANEL);
            drawObjective(pose, objective.get(), x, y, width, height, now);
        } else if (ExoticModifierOdds.PREVIEW_ID.equals(preview)) {
            modifierOdds.render(pose, x, y, width, mouseX, mouseY);
        } else if ("champion".equals(preview)) {
            GuiComponent.fill(pose, x, y, x + width, y + height, PANEL);
            drawChampion(pose, x, y, width, mouseX, now, hits);
        } else if ("stash".equals(preview)) {
            GuiComponent.fill(pose, x, y, x + width, y + height, PANEL);
            drawStash(pose, quest, x, y, width, height, mouseX, mouseY);
        } else if ("tiers".equals(preview)) {
            GuiComponent.fill(pose, x, y, x + width, y + height, PANEL);
            drawTiers(pose, x, y, width);
        } else {
            drawItems(pose, quest, x, y, width, mouseX, mouseY);
        }
        return hits;
    }

    private static Optional<ObjectiveHudPreview.Kind> objectiveKind(String preview) {
        return switch (preview) {
            case "elixir" -> Optional.of(ObjectiveHudPreview.Kind.ELIXIR);
            case "braziers" -> Optional.of(ObjectiveHudPreview.Kind.BRAZIERS);
            case "scavenger" -> Optional.of(ObjectiveHudPreview.Kind.SCAVENGER);
            case "chaos" -> Optional.of(ObjectiveHudPreview.Kind.CHAOS);
            case "rune_boss" -> Optional.of(ObjectiveHudPreview.Kind.RUNE_BOSS);
            case "bingo" -> Optional.of(ObjectiveHudPreview.Kind.BINGO);
            case "collector" -> Optional.of(ObjectiveHudPreview.Kind.COLLECTOR);
            case "vessel" -> Optional.of(ObjectiveHudPreview.Kind.VESSEL);
            case "greed" -> Optional.of(ObjectiveHudPreview.Kind.GREED);
            default -> Optional.empty();
        };
    }

    private void drawObjective(PoseStack pose, ObjectiveHudPreview.Kind kind, int x, int y, int width, int height, long now) {
        IElementRenderer renderer = ScreenRenderers.getImmediate();
        renderer.beginFrame();
        canvas.beginFrame(renderer, pose);
        ObjectiveHudPreview.draw(canvas, kind, 3, x, y, width, height, now);
        canvas.endFrame();
        renderer.endFrame();
        RenderSystem.enableDepthTest();
    }

    private void drawChampion(PoseStack pose, int x, int y, int width, int mouseX, long now, List<Hit> hits) {
        int color = ModConfigs.CHAMPIONS.aura(selectedAura).getColor();
        float centreX = x + width / 2.0F;
        float centreY = y + 62.0F;
        float radius = 42.0F;
        float alpha = GuiMotion.isOff() ? 0.8F : 0.7F + 0.2F * GuiMotion.pulse(now, 3500L);
        pose.pushPose();
        pose.translate(centreX, centreY, 0.0);
        pose.scale(1.0F, 0.32F, 1.0F);
        ScreenDrawHelper.drawRing(pose, 0.0F, 0.0F, radius, Math.round(alpha * 255.0F) << 24 | color);
        pose.popPose();
        ChampionBadgeTextures.badge(selectedAura, color).ifPresent(texture -> {
            MultiBufferSource.BufferSource buffer = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
            ChampionRenderer.drawSized(pose, buffer, texture, centreX, centreY - 29.0F, 15.0F);
            buffer.endBatch();
        });
        float markerX = Math.max(centreX - radius - 10.0F, Math.min(centreX + radius + 10.0F, mouseX));
        boolean inside = Math.abs(markerX - centreX) < radius;
        GuiComponent.fill(pose, Math.round(markerX - 2), Math.round(centreY - 5), Math.round(markerX + 2), Math.round(centreY + 5), 0xFFFFFFFF);
        GuiPainter.textCentered(pose, new TextComponent(inside ? "Inside the aura" : "Outside the aura"), centreX, y + 82, inside ? color : 0xA9CDBE, true);
        int buttonY = y + 100;
        GuideButton button = new GuideButton(x + 8, buttonY, width - 16, 20, new TextComponent(auraName(selectedAura)), false, true, false, this::nextAura);
        button.render(pose, mouseX, -1, now);
        hits.add(new Hit(button.x(), button.y(), button.width(), button.height(), this::nextAura));
        int lineY = buttonY + 26;
        for (FormattedCharSequence line : font().split(new TextComponent(championEffect()), width - 16)) {
            GuiPainter.text(pose, line, x + 8, lineY, LABEL, true);
            lineY += 12;
        }
    }

    private void nextAura() {
        ChampionAura[] auras = ChampionAura.values();
        selectedAura = auras[(selectedAura.ordinal() + 1) % auras.length];
    }

    private static String auraName(ChampionAura aura) {
        String[] words = aura.getId().toLowerCase(Locale.ROOT).split("_");
        StringBuilder name = new StringBuilder();
        for (String word : words) {
            if (!name.isEmpty()) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    private String championEffect() {
        return switch (selectedAura) {
            case ETHEREAL -> "Nearby enemies become invulnerable. Deal with the champion.";
            case HEALING -> "Heals nearby enemies. Remove the source of healing.";
            case SPEED -> "Nearby enemies move faster.";
            case DAMAGE -> "Nearby enemies deal more damage.";
            case AEGIS -> "Nearby enemies gain a shield.";
            case POISONOUS -> "Poisons players inside the ring. Step out.";
            case CHILLING -> "Slows players inside the ring.";
            case MANA_STEAL -> "Drains mana while you stay inside.";
            case BLAST_WAVE -> "Charges a blast. Get clear before it fires.";
            case REFLECT -> "Reflects part of your damage. Watch the aura.";
        };
    }

    private void drawStash(PoseStack pose, Quest quest, int x, int y, int width, int height, int mouseX, int mouseY) {
        float centre = x + width / 2.0F;
        List<ItemStack> materials = quest.getPresentation().items();
        for (int index = 0; index < materials.size(); index++) {
            float itemX = centre + (index - (materials.size() - 1) / 2.0F) * 28.0F - 10.0F;
            drawHoverableItem(pose, materials.get(index), itemX, y + 12, 20, mouseX, mouseY);
        }
        GuiPainter.textCentered(pose, new TextComponent("Your materials"), centre, y + 40, 0xEEEEEE, true);
        GuiPainter.textCentered(pose, new TextComponent("↓"), centre, y + 57, ACCENT, true);
        ItemStack station = QuestIcons.itemStack("the_vault:crystal_workbench");
        drawHoverableItem(pose, station, centre - 12, y + 76, 24, mouseX, mouseY);
        GuiPainter.textCentered(pose, new TextComponent("Station"), centre, y + 106, 0xEEEEEE, true);
        GuiPainter.textCentered(pose, new TextComponent("Carry + Stash"), centre, y + height - 12, ACCENT, true);
    }

    private static void drawTiers(PoseStack pose, int x, int y, int width) {
        String[] labels = {"Highest", "Selected", "Rush depth"};
        String[] values = {"3", "1", "+2"};
        for (int index = 0; index < labels.length; index++) {
            GuiPainter.text(pose, new TextComponent(labels[index]), x + 8, y + 12 + index * 24, LABEL, true);
            GuiPainter.textRight(pose, new TextComponent(values[index]), x + width - 8, y + 12 + index * 24, GOLD, true);
        }
    }

    private void drawItems(PoseStack pose, Quest quest, int x, int y, int width, int mouseX, int mouseY) {
        List<ItemStack> items = previewItems(quest);
        int columns = Math.max(1, width / ITEM_CELL);
        for (int index = 0; index < items.size(); index++) {
            int rowCount = Math.min(columns, items.size() - index / columns * columns);
            float itemX = x + width / 2.0F + (index % columns - (rowCount - 1) / 2.0F) * ITEM_CELL - 16.0F;
            float itemY = y + 4.0F + index / columns * ITEM_CELL;
            drawHoverableItem(pose, items.get(index), itemX, itemY, 32, mouseX, mouseY);
        }
        if (items.size() == 1) {
            int lineY = y + 44;
            for (FormattedCharSequence line : font().split(items.get(0).getHoverName(), width - 8)) {
                GuiPainter.text(pose, line, x + width / 2.0F - font().width(line) / 2.0F, lineY, PanelInk.readable(QuestDetailView.TEXT), false);
                lineY += 12;
            }
        }
    }

    private void drawHoverableItem(PoseStack pose, ItemStack stack, float x, float y, int size, int mouseX, int mouseY) {
        GuiPainter.item(pose, stack, x, y, size);
        if (mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size) {
            hoveredItem = stack;
        }
    }

    private static List<ItemStack> previewItems(Quest quest) {
        List<ItemStack> items = quest.getPresentation().items();
        if (!items.isEmpty()) {
            return items;
        }
        Item target = ForgeRegistries.ITEMS.getValue(quest.getTargetId());
        return target == null || target == Items.AIR ? List.of() : List.of(new ItemStack(target));
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
