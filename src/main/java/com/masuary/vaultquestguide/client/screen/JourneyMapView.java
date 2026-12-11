package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideChapter;
import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideQuest;
import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideSubject;
import com.masuary.vaultquestguide.client.model.QuestIcons;
import com.masuary.vaultquestguide.client.model.QuestStatus;
import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.GuiTextures;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.helper.GuiMotion;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;

/** The chapter as lanes of quest nodes: one lane per subject, connectors in subject order. */
final class JourneyMapView {

    private static final int LANE_LABEL = 0x9AA3A5;
    private static final float SMALL_TEXT_SCALE = 0.75F;
    private static final int CONNECTOR = 0xFF3A3F40;
    private static final int CONNECTOR_DONE = 0xFF4FA83A;
    private static final int READY_GLOW = 0xFFD45A;
    private static final ResourceLocation CHECK = GuiTextures.questIcon("check");
    private static final ResourceLocation EXCLAMATION = GuiTextures.questIcon("exclamation_point");

    private final ScrollArea scroll = new ScrollArea(GuiTextures.INSET_DARK);
    private final GuideAnimations animations;
    private int originX;
    private int originY;
    private int mapHeight;

    JourneyMapView(GuideAnimations animations) {
        this.animations = animations;
    }

    ScrollArea scroll() {
        return scroll;
    }

    void place(int windowX, int windowY, GuideLayout layout) {
        originX = windowX + GuideLayout.MAP_X;
        originY = windowY + GuideLayout.MAP_Y;
        mapHeight = layout.mapHeight();
        scroll.place(originX + 1, originY + 1, GuideLayout.MAP_WIDTH - 2, mapHeight - 2);
    }

    void render(PoseStack pose, GuideChapter chapter, String selectedQuestId, String trackedQuestId, int mouseX, int mouseY, long now) {
        GuiPainter.nineSlice(pose, GuiTextures.INSET_BLACK, originX, originY, GuideLayout.MAP_WIDTH, mapHeight);
        scroll.setContentHeight(chapter.subjects().size() * GuideLayout.LANE_HEIGHT + 6);
        GuiPainter.scissor(scroll.x(), scroll.y(), scroll.viewportWidth(), scroll.height());
        for (int laneIndex = 0; laneIndex < chapter.subjects().size(); laneIndex++) {
            renderLane(pose, chapter.subjects().get(laneIndex), laneIndex, selectedQuestId, trackedQuestId, mouseX, mouseY, now);
        }
        GuiPainter.endScissor();
        scroll.renderBar(pose);
    }

    private int laneTop(int laneIndex) {
        return scroll.y() + 4 + laneIndex * GuideLayout.LANE_HEIGHT - scroll.offset();
    }

    private int nodeX(int index) {
        return scroll.x() + 7 + index * GuideLayout.NODE_STEP;
    }

    private void renderLane(PoseStack pose, GuideSubject subject, int laneIndex, String selectedQuestId, String trackedQuestId, int mouseX, int mouseY, long now) {
        float appear = animations.laneAppear(laneIndex, now);
        int laneY = laneTop(laneIndex);
        pose.pushPose();
        pose.translate(-6.0F * (1.0F - appear), 0.0, 0.0);
        int alpha = Math.max(4, Math.round(255 * appear)) << 24;
        String label = GuiPainter.fitted(subject.title().toUpperCase(Locale.ROOT), Math.round((scroll.viewportWidth() - 29) / SMALL_TEXT_SCALE));
        GuiPainter.smallText(pose, new TextComponent(label), scroll.x() + 5, laneY, alpha | LANE_LABEL, false);
        GuiPainter.smallText(pose, new TextComponent(subject.count(QuestStatus.DONE) + "/" + subject.quests().size()),
                scroll.x() + scroll.viewportWidth() - 20, laneY, alpha | LANE_LABEL, false);
        for (int index = 0; index < subject.quests().size(); index++) {
            GuideQuest quest = subject.quests().get(index);
            int nodeX = nodeX(index);
            int nodeY = laneY + 9;
            if (index > 0) {
                renderConnector(pose, subject.quests().get(index - 1), nodeX, nodeY, now);
            }
            boolean hovered = isOver(mouseX, mouseY, nodeX, nodeY);
            renderNode(pose, quest, nodeX, hovered ? nodeY - 1 : nodeY, quest.id().equals(selectedQuestId), quest.id().equals(trackedQuestId), now);
        }
        pose.popPose();
    }

    private void renderConnector(PoseStack pose, GuideQuest previous, int nodeX, int nodeY, long now) {
        int gap = GuideLayout.NODE_STEP - GuideLayout.NODE_SIZE;
        int left = nodeX - gap;
        int y = nodeY + 10;
        GuiComponent.fill(pose, left, y, nodeX, y + 2, CONNECTOR);
        if (previous.status() == QuestStatus.DONE) {
            int filled = Math.round(gap * animations.connectorFill(previous.id(), now));
            GuiComponent.fill(pose, left, y, left + filled, y + 2, CONNECTOR_DONE);
        }
    }

    private void renderNode(PoseStack pose, GuideQuest quest, int x, int y, boolean selected, boolean tracked, long now) {
        int size = GuideLayout.NODE_SIZE;
        if (quest.status() == QuestStatus.READY) {
            int glow = (int) (60 + 170 * GuiMotion.pulse(now, 1400L));
            GuiPainter.outline(pose, x - 1, y - 1, size + 2, size + 2, glow << 24 | READY_GLOW);
        }
        GuiPainter.nineSlice(pose, GuiTextures.INSET_DARK, x, y, size, size);
        GuiPainter.outline(pose, x, y, size, size, borderColor(quest.status()));
        if (selected) {
            GuiPainter.outline(pose, x - 2, y - 2, size + 4, size + 4, 0xFFFFFFFF);
        }
        QuestIcons.draw(pose, quest.quest(), x + 3, y + 3, 16, 1.0F);
        if (quest.status() == QuestStatus.OPEN) {
            GuiComponent.fill(pose, x + 1, y + 1, x + size - 1, y + size - 1, 0x60000000);
        } else if (quest.status() == QuestStatus.LOCKED) {
            GuiComponent.fill(pose, x + 1, y + 1, x + size - 1, y + size - 1, 0xA8000000);
            pose.pushPose();
            pose.translate(0.0, 0.0, 200.0);
            String level = "Lv" + quest.requiredLevel();
            GuiPainter.smallText(pose, new TextComponent(level), x + 11 - level.length() * 2.2F, y + 8, 0xFF7777, true);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0.0, 0.0, 200.0);
        if (quest.status() == QuestStatus.DONE) {
            float pop = animations.tickPop(quest.id(), now);
            pose.pushPose();
            pose.translate(x + 19, y + 19, 0.0);
            pose.scale(pop, pop, 1.0F);
            GuiPainter.sprite(pose, CHECK, -4, -4, 8, 8, 16, 16);
            pose.popPose();
        } else if (quest.status() == QuestStatus.READY) {
            int bounce = Math.round(GuiMotion.pulse(now, 1200L));
            GuiPainter.sprite(pose, EXCLAMATION, x + 15, y - 1 - bounce, 8, 8, 16, 16);
        }
        if (tracked) {
            GuiComponent.fill(pose, x - 2, y - 2, x + 3, y + 3, 0xFF000000);
            GuiComponent.fill(pose, x - 1, y - 1, x + 2, y + 2, 0xFFFFD45A);
        }
        if (quest.status() == QuestStatus.ACTIVE) {
            GuiComponent.fill(pose, x, y + size + 2, x + size, y + size + 5, 0xFF000000);
            int filled = Math.round(size * animations.easedBar("node:" + quest.id(), quest.progressFraction(), now));
            GuiComponent.fill(pose, x, y + size + 2, x + filled, y + size + 5, GuiPainter.PROGRESS_BLUE);
        }
        pose.popPose();
    }

    private static int borderColor(QuestStatus status) {
        return switch (status) {
            case DONE -> 0xFF4FA83A;
            case ACTIVE -> 0xFF3C78C8;
            case READY -> 0xFFFFC02E;
            case OPEN -> 0xFF5A6062;
            case LOCKED -> 0xFF303435;
        };
    }

    private static boolean isOver(int mouseX, int mouseY, int nodeX, int nodeY) {
        return mouseX >= nodeX && mouseX < nodeX + GuideLayout.NODE_SIZE && mouseY >= nodeY && mouseY < nodeY + GuideLayout.NODE_SIZE;
    }

    Optional<GuideQuest> questAt(GuideChapter chapter, double mouseX, double mouseY) {
        if (!scroll.viewportContains(mouseX, mouseY)) {
            return Optional.empty();
        }
        for (int laneIndex = 0; laneIndex < chapter.subjects().size(); laneIndex++) {
            GuideSubject subject = chapter.subjects().get(laneIndex);
            int nodeY = laneTop(laneIndex) + 9;
            for (int index = 0; index < subject.quests().size(); index++) {
                if (isOver((int) mouseX, (int) mouseY, nodeX(index), nodeY)) {
                    return Optional.of(subject.quests().get(index));
                }
            }
        }
        return Optional.empty();
    }

    void scrollTo(GuideChapter chapter, String questId) {
        for (int laneIndex = 0; laneIndex < chapter.subjects().size(); laneIndex++) {
            if (chapter.subjects().get(laneIndex).quests().stream().anyMatch(quest -> quest.id().equals(questId))) {
                int top = 4 + laneIndex * GuideLayout.LANE_HEIGHT;
                scroll.scrollIntoView(top, top + GuideLayout.LANE_HEIGHT);
                return;
            }
        }
    }
}
