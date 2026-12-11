package com.masuary.vaultquestguide.client.model;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public enum QuestStatus {
    DONE,
    READY,
    ACTIVE,
    OPEN,
    LOCKED;

    public static QuestStatus of(boolean completed, boolean readyToClaim, boolean levelLocked, float progress) {
        if (completed) {
            return DONE;
        }
        if (readyToClaim) {
            return READY;
        }
        if (levelLocked) {
            return LOCKED;
        }
        return progress > 0.0F ? ACTIVE : OPEN;
    }

    public boolean isWorkable() {
        return this == ACTIVE || this == OPEN;
    }

    /** Port of QuestOverviewElementScreen.recommendedQuest: a waiting reward first, then the first quest that is not done or level locked. */
    public static <T> Optional<T> recommended(List<T> quests, Function<T, QuestStatus> statusOf) {
        for (T quest : quests) {
            if (statusOf.apply(quest) == READY) {
                return Optional.of(quest);
            }
        }
        for (T quest : quests) {
            if (statusOf.apply(quest).isWorkable()) {
                return Optional.of(quest);
            }
        }
        return Optional.empty();
    }
}
