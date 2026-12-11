package com.masuary.vaultquestguide.client;

import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideQuest;
import com.masuary.vaultquestguide.client.model.QuestIcons;
import com.masuary.vaultquestguide.client.model.QuestStatus;
import iskallia.vault.client.gui.helper.RecipeViewerLink;
import iskallia.vault.init.ModNetwork;
import iskallia.vault.network.message.quest.QuestCompleteMessage;
import iskallia.vault.network.message.quest.QuestProgressMessage;
import net.minecraft.world.item.ItemStack;

/** Quest actions, sent through Vault Hunters' own quest packets so the server rules stay theirs. */
public final class GuideActions {

    public void claim(GuideQuest quest) {
        if (quest.status() != QuestStatus.READY) {
            return;
        }
        ModNetwork.sendToServer(new QuestCompleteMessage(quest.id()));
        untrackIfTracked(quest);
    }

    /** A lesson is acknowledged with QuestProgressMessage; the server then marks it ready, and the queued claim completes it in the same tick order. */
    public void completeLesson(GuideQuest quest) {
        if (!quest.isLesson() || !quest.status().isWorkable()) {
            return;
        }
        ModNetwork.sendToServer(new QuestProgressMessage(quest.id()));
        if (quest.quest().hasReward()) {
            ModNetwork.sendToServer(new QuestCompleteMessage(quest.id()));
        }
        untrackIfTracked(quest);
    }

    public void toggleTrack(GuideQuest quest) {
        GuideConfig.setTrackedQuestId(quest.id().equals(GuideConfig.trackedQuestId()) ? "" : quest.id());
    }

    public void showRecipes(GuideQuest quest) {
        ItemStack target = QuestIcons.itemStack(quest.quest().getTargetId().toString());
        RecipeViewerLink.show(target, RecipeViewerLink.Lookup.RECIPES);
    }

    private static void untrackIfTracked(GuideQuest quest) {
        if (quest.id().equals(GuideConfig.trackedQuestId())) {
            GuideConfig.setTrackedQuestId("");
        }
    }
}
