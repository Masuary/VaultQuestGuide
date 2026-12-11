package com.masuary.vaultquestguide.client.model;

import iskallia.vault.config.quest.QuestConfig;
import iskallia.vault.quest.QuestState;
import iskallia.vault.quest.base.Quest;
import iskallia.vault.quest.client.ClientQuestState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** One consistent view of the player's quests, rebuilt whenever Vault Hunters syncs a new QuestState or the vault level changes. */
public record GuideSnapshot(QuestState state, QuestConfig config, int vaultLevel, List<GuideChapter> chapters) {

    public record GuideQuest(Quest quest, String subjectTitle, int step, int stepCount, QuestStatus status, float progress, int requiredLevel) {

        public String id() {
            return quest.getId();
        }

        public boolean isLesson() {
            return "checkmark".equals(quest.getType());
        }

        public float progressFraction() {
            if (status == QuestStatus.DONE || status == QuestStatus.READY) {
                return 1.0F;
            }
            float target = quest.getTargetProgress();
            return target <= 0.0F ? 0.0F : Math.min(1.0F, progress / target);
        }
    }

    public record GuideSubject(String id, String title, List<GuideQuest> quests) {

        public long count(QuestStatus status) {
            return quests.stream().filter(quest -> quest.status() == status).count();
        }
    }

    public record GuideChapter(QuestConfig.Chapter chapter, boolean unlocked, List<GuideSubject> subjects) {

        public List<GuideQuest> quests() {
            return subjects.stream().flatMap(subject -> subject.quests().stream()).toList();
        }

        public long count(QuestStatus status) {
            return quests().stream().filter(quest -> quest.status() == status).count();
        }

        public Optional<GuideQuest> recommended() {
            return QuestStatus.recommended(quests(), GuideQuest::status);
        }
    }

    public static Optional<GuideSnapshot> capture(int vaultLevel) {
        QuestState state = ClientQuestState.INSTANCE.getState();
        if (state == null) {
            return Optional.empty();
        }
        QuestConfig config = ClientQuestState.INSTANCE.getConfig();
        List<GuideChapter> chapters = new ArrayList<>();
        for (QuestConfig.Chapter chapter : config.getChapters(state)) {
            chapters.add(chapterOf(state, config, vaultLevel, chapter));
        }
        return Optional.of(new GuideSnapshot(state, config, vaultLevel, List.copyOf(chapters)));
    }

    private static GuideChapter chapterOf(QuestState state, QuestConfig config, int vaultLevel, QuestConfig.Chapter chapter) {
        List<GuideSubject> subjects = new ArrayList<>();
        for (QuestConfig.Subject subject : chapter.subjects()) {
            List<GuideQuest> quests = new ArrayList<>();
            List<Quest> resolved = subject.quests().stream()
                    .map(config::<Quest>getQuestById)
                    .flatMap(Optional::stream)
                    .toList();
            for (int index = 0; index < resolved.size(); index++) {
                Quest quest = resolved.get(index);
                boolean levelLocked = !config.isUnlockedAt(quest, vaultLevel);
                QuestStatus status = QuestStatus.of(
                        state.getCompleted().contains(quest.getId()),
                        state.getReadyToComplete().contains(quest.getId()),
                        levelLocked,
                        state.getProgress(quest.getId()));
                quests.add(new GuideQuest(quest, subject.title(), index + 1, resolved.size(), status, state.getProgress(quest.getId()), config.getRequiredLevel(quest)));
            }
            if (!quests.isEmpty()) {
                subjects.add(new GuideSubject(subject.id(), subject.title(), List.copyOf(quests)));
            }
        }
        return new GuideChapter(chapter, chapter.isUnlockedAt(vaultLevel), List.copyOf(subjects));
    }

    public Optional<GuideQuest> quest(String questId) {
        return chapters.stream().flatMap(chapter -> chapter.quests().stream()).filter(quest -> quest.id().equals(questId)).findFirst();
    }

    public Optional<GuideChapter> chapterOf(String questId) {
        return chapters.stream().filter(chapter -> chapter.quests().stream().anyMatch(quest -> quest.id().equals(questId))).findFirst();
    }

    public Optional<GuideQuest> recommendedAcrossChapters() {
        return QuestStatus.recommended(chapters.stream().filter(GuideChapter::unlocked).flatMap(chapter -> chapter.quests().stream()).toList(), GuideQuest::status);
    }
}
