package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideQuest;
import com.masuary.vaultquestguide.client.model.QuestIcons;
import com.masuary.vaultquestguide.client.model.QuestStatus;
import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.GuiTextures;
import com.masuary.vaultquestguide.client.render.PanelInk;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.quest.base.Quest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The selected quest: header, scrolling body (goal, lesson text, preview, rewards) and the action buttons. */
final class QuestDetailView {

    static final int TEXT = 0x192022;
    static final int HIGHLIGHT = 0x123866;
    static final int MUTED = 0x5B6466;
    static final int READY = 0x2E6B12;
    static final int WARNING = 0x74311F;
    private static final int LABEL_ON_GREY = 0x2A3233;
    private static final int GOAL_LINE_HEIGHT = 10;
    private static final int REWARD_ROW = 19;
    private static final int TRACK_WIDTH = 56;
    private static final int RECIPES_WIDTH = 60;
    private static final int CLAIM_WIDTH = 70;
    private static final int BUTTON_GAP = 4;

    private static final Map<String, String> TYPE_LABELS = Map.ofEntries(
            Map.entry("apply_jewel", "Apply jewel"),
            Map.entry("block_interact", "Use a block"),
            Map.entry("bounty_complete", "Bounty"),
            Map.entry("checkmark", "Lesson"),
            Map.entry("collection", "Collect"),
            Map.entry("complete_vault", "Complete a vault"),
            Map.entry("craft_crystal", "Craft crystal"),
            Map.entry("enter_vault", "Enter a vault"),
            Map.entry("forge_gear", "Forge"),
            Map.entry("greed_progress", "Greed"),
            Map.entry("level_up", "Level up"),
            Map.entry("mining", "Mining"),
            Map.entry("modify_gear", "Modify gear"),
            Map.entry("task", "Tasks"),
            Map.entry("upgrade_card", "Upgrade card"));

    interface Actions {
        void claim(GuideQuest quest);

        void completeLesson(GuideQuest quest);

        void toggleTrack(GuideQuest quest);

        void showRecipes(GuideQuest quest);

        boolean isTracked(GuideQuest quest);
    }

    private final ScrollArea scroll = new ScrollArea(GuiTextures.INSET_GREY);
    private final QuestPreviewRenderer previews = new QuestPreviewRenderer();
    private final GuideAnimations animations;
    private final List<QuestPreviewRenderer.Hit> previewHits = new ArrayList<>();
    private int originX;
    private int originY;
    private int footerY;
    private int detailWidth;
    private ItemStack hoveredItem = ItemStack.EMPTY;
    private List<Component> hoveredTooltip = List.of();

    QuestDetailView(GuideAnimations animations) {
        this.animations = animations;
    }

    ScrollArea scroll() {
        return scroll;
    }

    ItemStack hoveredItem() {
        return hoveredItem;
    }

    List<Component> hoveredTooltip() {
        return hoveredTooltip;
    }

    void place(int windowX, int windowY, GuideLayout layout) {
        originX = windowX + GuideLayout.DETAIL_X;
        originY = windowY + GuideLayout.DETAIL_Y;
        footerY = windowY + layout.footerY();
        detailWidth = layout.detailWidth();
        scroll.place(originX, windowY + GuideLayout.DETAIL_CONTENT_TOP, detailWidth, layout.detailContentHeight());
    }

    List<GuideButton> render(PoseStack pose, GuideQuest quest, Actions actions, int mouseX, int mouseY, long now) {
        hoveredItem = ItemStack.EMPTY;
        hoveredTooltip = List.of();
        previewHits.clear();
        float appear = animations.detailAppear(now);
        pose.pushPose();
        pose.translate(4.0F * (1.0F - appear), 0.0, 0.0);
        renderHeader(pose, quest);
        renderBody(pose, quest, mouseX, mouseY, now);
        pose.popPose();
        List<GuideButton> buttons = buttons(quest, actions);
        for (GuideButton button : buttons) {
            button.render(pose, mouseX, mouseY, now);
        }
        return buttons;
    }

    private void renderHeader(PoseStack pose, GuideQuest quest) {
        GuiPainter.nineSlice(pose, GuiTextures.INSET_DARK, originX, originY, 36, 36);
        QuestIcons.draw(pose, quest.quest(), originX + 2, originY + 2, 32, 1.0F);
        List<FormattedCharSequence> title = font().split(new TextComponent(quest.quest().getName()), detailWidth - 42);
        int lineY = originY + 2;
        for (FormattedCharSequence line : title.subList(0, Math.min(2, title.size()))) {
            GuiPainter.text(pose, line, originX + 42, lineY, PanelInk.readable(TEXT), false);
            lineY += 9;
        }
        int infoY = lineY + 2;
        int textWidth = detailWidth - 42;
        GuiPainter.text(pose, new TextComponent(GuiPainter.fitted(TYPE_LABELS.getOrDefault(quest.quest().getType(), quest.quest().getType()), textWidth)), originX + 42, infoY, PanelInk.readable(MUTED), false);
        GuiPainter.text(pose, GuiPainter.fitted(statusLine(quest), textWidth), originX + 42, infoY + 11, PanelInk.readable(statusColor(quest.status())), false);
    }

    private static Component statusLine(GuideQuest quest) {
        String step = "Step " + quest.step() + " of " + quest.stepCount();
        return new TextComponent(switch (quest.status()) {
            case DONE -> "Completed";
            case READY -> quest.isLesson() ? "Read. Claim your reward." : "Done! Claim your reward.";
            case ACTIVE -> step + "  -  in progress";
            case OPEN -> step;
            case LOCKED -> "Requires level " + quest.requiredLevel();
        });
    }

    private static int statusColor(QuestStatus status) {
        return switch (status) {
            case DONE -> MUTED;
            case READY -> READY;
            case LOCKED -> WARNING;
            default -> HIGHLIGHT;
        };
    }

    private void renderBody(PoseStack pose, GuideQuest quest, int mouseX, int mouseY, long now) {
        int width = scroll.viewportWidth();
        List<FormattedCharSequence> goalLines = font().split(new TextComponent(quest.quest().getPresentation().goal()), width - 10);
        List<FormattedCharSequence> description = font().split(quest.quest().getDescription(), width - 2);
        int goalHeight = 11 + goalLines.size() * GOAL_LINE_HEIGHT + (quest.isLesson() ? 2 : 14);
        int previewHeight = previews.height(quest.quest(), width);
        List<ItemStack> rewards = quest.quest().getReward() == null ? List.of() : quest.quest().getReward().getItems();
        int vaultExperience = quest.quest().getReward() == null ? 0 : quest.quest().getReward().getVaultExp();
        int rewardRows = Math.max(1, rewards.size()) + (vaultExperience > 0 ? 1 : 0);
        int contentHeight = goalHeight + 4 + description.size() * 10 + 6 + (previewHeight > 0 ? previewHeight + 6 : 0) + 12 + rewardRows * REWARD_ROW;
        scroll.setContentHeight(contentHeight);

        int x = scroll.x();
        int y = scroll.y() - scroll.offset();
        GuiPainter.scissor(scroll.x(), scroll.y(), width, scroll.height());
        GuiPainter.nineSlice(pose, GuiTextures.INSET_GREY, x, y, width, goalHeight);
        GuiPainter.smallText(pose, new TextComponent(quest.isLesson() ? "LESSON" : "GOAL"), x + 5, y + 3, PanelInk.readable(LABEL_ON_GREY), false);
        int lineY = y + 10;
        for (FormattedCharSequence line : goalLines) {
            GuiPainter.text(pose, line, x + 5, lineY, PanelInk.readable(TEXT), false);
            lineY += GOAL_LINE_HEIGHT;
        }
        if (!quest.isLesson()) {
            renderGoalBar(pose, quest, x + 5, lineY + 1, width - 10, now);
        }
        y += goalHeight + 4;
        for (FormattedCharSequence line : description) {
            GuiPainter.text(pose, line, x, y, PanelInk.readable(TEXT), false);
            y += 10;
        }
        y += 6;
        if (previewHeight > 0) {
            previewHits.addAll(previews.render(pose, quest.quest(), x, y, width, mouseX, mouseY, now));
            if (!previews.hoveredItem().isEmpty() && scroll.viewportContains(mouseX, mouseY)) {
                hoveredItem = previews.hoveredItem();
            }
            if (scroll.viewportContains(mouseX, mouseY)) {
                hoveredTooltip = previews.hoveredTooltip();
            }
            GuiPainter.scissor(scroll.x(), scroll.y(), width, scroll.height());
            y += previewHeight + 6;
        }
        renderRewards(pose, rewards, vaultExperience, x, y, mouseX, mouseY);
        GuiPainter.endScissor();
        scroll.renderBar(pose);
    }

    private void renderGoalBar(PoseStack pose, GuideQuest quest, int x, int y, int width, long now) {
        float target = quest.quest().getTargetProgress();
        float shown = quest.status() == QuestStatus.DONE || quest.status() == QuestStatus.READY ? target : quest.progress();
        float fraction = animations.easedBar("goal:" + quest.id(), quest.progressFraction(), now);
        GuiPainter.progressBar(pose, x, y, width, 10, fraction, GuiPainter.PROGRESS_BLUE, GuiPainter.PROGRESS_BLUE_TOP);
        GuiPainter.textCentered(pose, new TextComponent(amount(shown) + " / " + amount(target)), x + width / 2.0F, y + 1, 0xFFFFFF, true);
    }

    private void renderRewards(PoseStack pose, List<ItemStack> rewards, int vaultExperience, int x, int y, int mouseX, int mouseY) {
        GuiPainter.smallText(pose, new TextComponent("REWARD"), x, y + 2, PanelInk.readable(MUTED), false);
        int rowY = y + 10;
        if (rewards.isEmpty() && vaultExperience == 0) {
            GuiPainter.text(pose, new TextComponent("Knowledge only"), x, rowY + 5, PanelInk.readable(MUTED), false);
            return;
        }
        for (ItemStack reward : rewards) {
            GuiPainter.sprite(pose, GuiTextures.ITEM_SLOT, x, rowY);
            GuiPainter.itemWithCount(pose, reward, x + 1, rowY + 1);
            GuiPainter.text(pose, GuiPainter.fitted(new TextComponent(reward.getCount() + "x ").append(reward.getHoverName()), scroll.viewportWidth() - 22), x + 22, rowY + 5, PanelInk.readable(TEXT), false);
            if (mouseX >= x && mouseX < x + scroll.viewportWidth() && mouseY >= rowY && mouseY < rowY + 18 && scroll.viewportContains(mouseX, mouseY)) {
                hoveredItem = reward;
            }
            rowY += REWARD_ROW;
        }
        if (vaultExperience > 0) {
            GuiPainter.text(pose, new TextComponent("+" + vaultExperience + " Vault XP"), x + 22, rowY + 5, PanelInk.readable(HIGHLIGHT), false);
        }
    }

    private List<GuideButton> buttons(GuideQuest quest, Actions actions) {
        boolean lessonOpen = quest.isLesson() && quest.status().isWorkable();
        boolean tracked = actions.isTracked(quest);
        Quest vaultQuest = quest.quest();
        boolean hasRecipeTarget = !quest.isLesson() && !QuestIcons.itemStack(vaultQuest.getTargetId().toString()).isEmpty();
        Component claimLabel = new TextComponent(quest.status() == QuestStatus.DONE ? "Claimed" : lessonOpen ? "Got it" : "Claim");
        Runnable claimAction = lessonOpen ? () -> actions.completeLesson(quest) : () -> actions.claim(quest);
        int secondaryRoom = detailWidth - CLAIM_WIDTH - 2 * BUTTON_GAP;
        int trackWidth = Math.min(TRACK_WIDTH, secondaryRoom / 2);
        int recipesWidth = Math.min(RECIPES_WIDTH, secondaryRoom - trackWidth);
        return List.of(
                new GuideButton(originX, footerY, trackWidth, 20, new TextComponent(tracked ? "Untrack" : "Track"), false, quest.status() != QuestStatus.DONE, false, () -> actions.toggleTrack(quest)),
                new GuideButton(originX + trackWidth + BUTTON_GAP, footerY, recipesWidth, 20, new TextComponent("Recipes"), false, hasRecipeTarget, false, () -> actions.showRecipes(quest)),
                new GuideButton(originX + detailWidth - CLAIM_WIDTH, footerY, CLAIM_WIDTH, 20, claimLabel, true, quest.status() == QuestStatus.READY || lessonOpen, quest.status() == QuestStatus.READY, claimAction));
    }

    boolean mouseClicked(double mouseX, double mouseY) {
        if (scroll.mouseClicked(mouseX, mouseY)) {
            return true;
        }
        if (!scroll.viewportContains(mouseX, mouseY)) {
            return false;
        }
        for (QuestPreviewRenderer.Hit hit : previewHits) {
            if (hit.contains(mouseX, mouseY)) {
                hit.action().run();
                return true;
            }
        }
        return false;
    }

    private static String amount(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
