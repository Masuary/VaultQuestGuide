package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.model.GuideSnapshot;
import com.masuary.vaultquestguide.client.model.QuestStatus;
import iskallia.vault.client.gui.helper.GuiMotion;
import java.util.HashMap;
import java.util.Map;

/** Timing for the guide's motion; every value collapses to its end state when Vault Hunters' GUI motion option is off. */
final class GuideAnimations {

    private static final long LANE_STAGGER_MS = 45L;
    private static final long LANE_APPEAR_MS = 260L;
    private static final long DETAIL_SLIDE_MS = 160L;
    private static final long TICK_POP_MS = 380L;
    private static final long CONNECTOR_DELAY_MS = 150L;
    private static final long CONNECTOR_FILL_MS = 500L;
    private static final float BAR_RATE = 9.0F;

    private final Map<String, Long> completedAt = new HashMap<>();
    private final Map<String, Float> barValues = new HashMap<>();
    private final Map<String, Long> barUpdatedAt = new HashMap<>();
    private long chapterShownAt;
    private long selectionShownAt;

    void chapterShown(long now) {
        chapterShownAt = now;
    }

    void selectionShown(long now) {
        selectionShownAt = now;
    }

    /** Records quests that became done between two syncs, so only fresh completions animate. */
    void compare(GuideSnapshot previous, GuideSnapshot current, long now) {
        if (previous == null) {
            return;
        }
        current.chapters().forEach(chapter -> chapter.quests().forEach(quest -> {
            if (quest.status() == QuestStatus.DONE) {
                previous.quest(quest.id())
                        .filter(before -> before.status() != QuestStatus.DONE)
                        .ifPresent(before -> completedAt.put(quest.id(), now));
            }
        }));
    }

    float laneAppear(int laneIndex, long now) {
        return eased(GuiMotion.progressAfter(now - chapterShownAt, GuiMotion.scaledMs(laneIndex * LANE_STAGGER_MS), GuiMotion.scaledMs(LANE_APPEAR_MS)));
    }

    float detailAppear(long now) {
        return eased(GuiMotion.progress(now - selectionShownAt, GuiMotion.scaledMs(DETAIL_SLIDE_MS)));
    }

    float tickPop(String questId, long now) {
        Long at = completedAt.get(questId);
        if (at == null || GuiMotion.isOff()) {
            return 1.0F;
        }
        float progress = GuiMotion.progress(now - at, GuiMotion.scaledMs(TICK_POP_MS));
        return progress < 0.7F ? 1.4F * progress / 0.7F : 1.4F - 0.4F * (progress - 0.7F) / 0.3F;
    }

    float connectorFill(String previousQuestId, long now) {
        Long at = completedAt.get(previousQuestId);
        if (at == null) {
            return 1.0F;
        }
        return eased(GuiMotion.progressAfter(now - at, GuiMotion.scaledMs(CONNECTOR_DELAY_MS), GuiMotion.scaledMs(CONNECTOR_FILL_MS)));
    }

    /** Moves a displayed bar towards its target fraction at a fixed rate, so progress changes slide instead of jumping. */
    float easedBar(String key, float target, long now) {
        if (GuiMotion.isOff()) {
            return target;
        }
        Float shown = barValues.get(key);
        Long updated = barUpdatedAt.get(key);
        barUpdatedAt.put(key, now);
        if (shown == null || updated == null) {
            barValues.put(key, target);
            return target;
        }
        float seconds = Math.min(0.25F, (now - updated) / 1000.0F);
        float next = shown + (target - shown) * GuiMotion.springShare(seconds, BAR_RATE);
        if (Math.abs(target - next) < 0.002F) {
            next = target;
        }
        barValues.put(key, next);
        return next;
    }

    private static float eased(float progress) {
        float inverse = 1.0F - progress;
        return 1.0F - inverse * inverse * inverse;
    }
}
