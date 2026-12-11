package com.masuary.vaultquestguide.client.screen;

import com.masuary.vaultquestguide.client.GuideActions;
import com.masuary.vaultquestguide.client.GuideConfig;
import com.masuary.vaultquestguide.client.model.GuideSnapshot;
import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideChapter;
import com.masuary.vaultquestguide.client.model.GuideSnapshot.GuideQuest;
import com.masuary.vaultquestguide.client.model.QuestStatus;
import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.GuiTextures;
import com.masuary.vaultquestguide.client.render.PanelInk;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.data.ClientSeenData;
import iskallia.vault.client.gui.helper.GuiMotion;
import iskallia.vault.client.gui.helper.GuiScaleFit;
import iskallia.vault.client.gui.helper.RecipeViewerLink;
import iskallia.vault.init.ModNetwork;
import iskallia.vault.network.message.quest.QuestRequestSyncMessage;
import iskallia.vault.quest.QuestState;
import iskallia.vault.quest.client.ClientQuestState;
import iskallia.vault.util.SidedHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.ItemStack;

/** The Vault Quest Guide: chapter tabs, a journey map per chapter and the selected quest's detail pane. */
public final class QuestGuideScreen extends Screen implements QuestDetailView.Actions {

    private static final String INTRODUCTION_KEY = "quest:welcome";
    private static final int TOOLTIP_STATUS_GREY = 0xAAAAAA;

    private final GuideAnimations animations = new GuideAnimations();
    private final JourneyMapView map = new JourneyMapView(animations);
    private final QuestDetailView detail = new QuestDetailView(animations);
    private final GuideActions actions = new GuideActions();
    private final IntroOverlay intro = new IntroOverlay();
    private List<GuideButton> buttons = List.of();
    private GuideSnapshot snapshot;
    private QuestState capturedState;
    private String chapterId = "";
    private String selectedQuestId = "";
    private GuideLayout layout = GuideLayout.fitting(GuideLayout.NEEDED_WIDTH, GuideLayout.NEEDED_HEIGHT);
    private int windowX;
    private int windowY;
    private boolean requestedSync;

    public QuestGuideScreen() {
        super(new TextComponent("Quest Book"));
    }

    @Override
    protected void init() {
        GuiScaleFit.fit(this, GuideLayout.NEEDED_WIDTH, GuideLayout.NEEDED_HEIGHT);
        if (minecraft != null) {
            width = minecraft.getWindow().getGuiScaledWidth();
            height = minecraft.getWindow().getGuiScaledHeight();
        }
        layout = GuideLayout.fitting(width, height);
        windowX = (width - layout.windowWidth()) / 2;
        windowY = (height - layout.windowHeight() + GuideLayout.TAB_RISE) / 2;
        map.place(windowX, windowY, layout);
        detail.place(windowX, windowY, layout);
        if (!requestedSync) {
            requestedSync = true;
            ModNetwork.sendToServer(new QuestRequestSyncMessage());
        }
        refreshSnapshot(Util.getMillis());
    }

    @Override
    public void removed() {
        GuiScaleFit.restore(this);
        super.removed();
    }

    private int vaultLevel() {
        return minecraft == null || minecraft.player == null ? 0 : SidedHelper.getVaultLevel(minecraft.player);
    }

    private void refreshSnapshot(long now) {
        QuestState state = ClientQuestState.INSTANCE.getState();
        int level = vaultLevel();
        if (state == capturedState && snapshot != null && snapshot.vaultLevel() == level) {
            return;
        }
        Optional<GuideSnapshot> next = GuideSnapshot.capture(level);
        if (next.isEmpty()) {
            return;
        }
        animations.compare(snapshot, next.get(), now);
        boolean firstSnapshot = snapshot == null;
        boolean selectedJustFinished = !firstSnapshot
                && snapshot.quest(selectedQuestId).map(quest -> quest.status() != QuestStatus.DONE).orElse(false)
                && next.get().quest(selectedQuestId).map(quest -> quest.status() == QuestStatus.DONE).orElse(false);
        snapshot = next.get();
        capturedState = state;
        if (firstSnapshot) {
            snapshot.recommendedAcrossChapters().ifPresentOrElse(
                    quest -> selectQuest(quest.id(), now),
                    () -> selectChapter(snapshot.chapters().get(0), now));
            if (ClientSeenData.hasReceived() && state.isIntroductionEligible() && ClientSeenData.isNew(INTRODUCTION_KEY)) {
                intro.start(now);
            }
        } else if (snapshot.quest(selectedQuestId).isEmpty() || selectedJustFinished) {
            selectChapter(currentChapter(), now);
        }
    }

    private GuideChapter currentChapter() {
        return snapshot.chapters().stream().filter(chapter -> chapter.chapter().id().equals(chapterId)).findFirst().orElse(snapshot.chapters().get(0));
    }

    private void selectQuest(String questId, long now) {
        snapshot.chapterOf(questId).ifPresent(chapter -> {
            if (!chapter.chapter().id().equals(chapterId)) {
                chapterId = chapter.chapter().id();
                animations.chapterShown(now);
                map.scroll().reset();
            }
            if (!questId.equals(selectedQuestId)) {
                selectedQuestId = questId;
                animations.selectionShown(now);
                detail.scroll().reset();
            }
            map.scrollTo(chapter, questId);
        });
    }

    private void selectChapter(GuideChapter chapter, long now) {
        if (!chapter.unlocked() || chapter.quests().isEmpty()) {
            return;
        }
        GuideQuest target = chapter.recommended().orElse(chapter.quests().get(0));
        selectQuest(target.id(), now);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        renderBackground(pose);
        refreshSnapshot(now);
        if (snapshot == null) {
            GuiPainter.textCentered(pose, new TextComponent("Loading quests..."), width / 2.0F, height / 2.0F, 0xFFFFFF, true);
            return;
        }
        if (intro.isActive()) {
            buttons = intro.render(pose, width, height, mouseX, mouseY, now, () -> {
                ClientSeenData.markSeen(INTRODUCTION_KEY);
                intro.finish();
            });
            return;
        }
        GuideChapter chapter = currentChapter();
        GuideQuest selected = snapshot.quest(selectedQuestId).orElse(chapter.quests().get(0));
        renderTabs(pose, chapter, false);
        GuiPainter.nineSlice(pose, GuiTextures.WINDOW, windowX, windowY, layout.windowWidth(), layout.windowHeight());
        renderTabs(pose, chapter, true);
        List<GuideButton> frameButtons = new ArrayList<>(renderHeader(pose, chapter));
        for (GuideButton button : frameButtons) {
            button.render(pose, mouseX, mouseY, now);
        }
        map.render(pose, chapter, selectedQuestId, GuideConfig.trackedQuestId(), mouseX, mouseY, now);
        frameButtons.addAll(detail.render(pose, selected, this, mouseX, mouseY, now));
        buttons = frameButtons;
        renderHoverTooltip(pose, chapter, mouseX, mouseY);
    }

    private void renderTabs(PoseStack pose, GuideChapter selected, boolean selectedPass) {
        for (int index = 0; index < snapshot.chapters().size(); index++) {
            GuideChapter chapter = snapshot.chapters().get(index);
            boolean isSelected = chapter == selected;
            if (isSelected != selectedPass) {
                continue;
            }
            int tabX = windowX + GuideLayout.PADDING + index * GuideLayout.TAB_STEP;
            String icon = chapterIcon(chapter);
            if (isSelected) {
                GuiPainter.sprite(pose, GuiTextures.TAB_TOP_SELECTED, tabX, windowY - 25);
                GuiPainter.questIcon(pose, icon, tabX + 6, windowY - 19, 16, 1.0F);
                continue;
            }
            GuiPainter.sprite(pose, chapter.unlocked() ? GuiTextures.TAB_TOP : GuiTextures.TAB_TOP_DISABLED, tabX, windowY - 21);
            GuiPainter.questIcon(pose, icon, tabX + 6, windowY - 16, 16, chapter.unlocked() ? 1.0F : 0.4F);
            if (chapter.count(QuestStatus.READY) > 0) {
                long now = Util.getMillis();
                int bounce = Math.round(GuiMotion.pulse(now, 1200L));
                GuiPainter.sprite(pose, GuiTextures.questIcon("exclamation_point"), tabX + 19, windowY - 20 - bounce, 8, 8, 16, 16);
            }
        }
    }

    private static String chapterIcon(GuideChapter chapter) {
        return switch (chapter.chapter().id()) {
            case "first_steps" -> "welcome";
            case "finding_build" -> "gear";
            case "shaping_runs" -> "crystal";
            case "expanding_options" -> "gods_quest_x";
            case "herald_road" -> "herald";
            case "beyond_herald" -> "greed";
            case "greed_rush" -> "greed_cauldron";
            default -> chapter.quests().isEmpty() ? "welcome" : chapter.quests().get(0).quest().getIcon().getPath().replace("gui/quests/", "");
        };
    }

    private List<GuideButton> renderHeader(PoseStack pose, GuideChapter chapter) {
        int left = windowX + GuideLayout.PADDING;
        int right = windowX + layout.windowWidth() - GuideLayout.PADDING;
        long done = chapter.count(QuestStatus.DONE);
        List<GuideQuest> waiting = chapter.quests().stream().filter(quest -> quest.status() == QuestStatus.READY).toList();
        String summary = done + " / " + chapter.quests().size() + (waiting.isEmpty() ? "" : "  -  " + waiting.size() + " to claim");
        int summaryRight = waiting.isEmpty() ? right : right - 64;
        int titleRoom = summaryRight - font.width(summary) - 8 - left;
        GuiPainter.text(pose, new TextComponent(GuiPainter.fitted(chapter.chapter().title(), titleRoom)), left, windowY + 9, PanelInk.readable(QuestDetailView.TEXT), false);
        GuiPainter.textRight(pose, new TextComponent(summary), summaryRight, windowY + 9, PanelInk.readable(QuestDetailView.MUTED), false);
        float fraction = animations.easedBar("chapter:" + chapter.chapter().id(), chapter.quests().isEmpty() ? 0.0F : (float) done / chapter.quests().size(), Util.getMillis());
        GuiPainter.progressBar(pose, left, windowY + 22, right - left, 5, fraction, GuiPainter.PROGRESS_GREEN, GuiPainter.PROGRESS_GREEN_TOP);
        if (waiting.isEmpty()) {
            return List.of();
        }
        return List.of(new GuideButton(right - 60, windowY + 4, 60, 16, new TextComponent("Claim all"), true, true, true, () -> waiting.forEach(this::claim)));
    }

    private void renderHoverTooltip(PoseStack pose, GuideChapter chapter, int mouseX, int mouseY) {
        ItemStack hoveredItem = detail.hoveredItem();
        if (!hoveredItem.isEmpty()) {
            renderTooltip(pose, hoveredItem, mouseX, mouseY);
            return;
        }
        if (!detail.hoveredTooltip().isEmpty()) {
            renderComponentTooltip(pose, detail.hoveredTooltip(), mouseX, mouseY);
            return;
        }
        Optional<GuideQuest> hoveredQuest = map.questAt(chapter, mouseX, mouseY);
        if (hoveredQuest.isPresent()) {
            renderComponentTooltip(pose, questTooltip(hoveredQuest.get()), mouseX, mouseY);
            return;
        }
        tabAt(mouseX, mouseY).ifPresent(tab -> renderComponentTooltip(pose, List.of(
                new TextComponent(tab.chapter().title()),
                tab.unlocked()
                        ? new TextComponent(tab.count(QuestStatus.DONE) + " / " + tab.quests().size() + " completed").withStyle(style -> style.withColor(TOOLTIP_STATUS_GREY))
                        : new TextComponent("Unlocks at level " + tab.chapter().requiredLevel()).withStyle(style -> style.withColor(0xFF5555))), mouseX, mouseY));
    }

    private static List<Component> questTooltip(GuideQuest quest) {
        Component status = switch (quest.status()) {
            case DONE -> new TextComponent("Completed").withStyle(style -> style.withColor(TOOLTIP_STATUS_GREY));
            case READY -> new TextComponent("Reward ready - click to claim").withStyle(style -> style.withColor(0x55FF55));
            case LOCKED -> new TextComponent("Requires level " + quest.requiredLevel()).withStyle(style -> style.withColor(0xFF5555));
            case ACTIVE -> new TextComponent(Math.round(quest.progress()) + " / " + Math.round(quest.quest().getTargetProgress())).withStyle(style -> style.withColor(0x55FFFF));
            case OPEN -> new TextComponent("Not started").withStyle(style -> style.withColor(TOOLTIP_STATUS_GREY));
        };
        List<Component> lines = new ArrayList<>(List.of(new TextComponent(quest.quest().getName()), status));
        List<ItemStack> rewards = quest.quest().getReward() == null ? List.of() : quest.quest().getReward().getItems();
        if (!rewards.isEmpty()) {
            TextComponent reward = new TextComponent("Reward: ");
            for (int index = 0; index < rewards.size(); index++) {
                reward.append((index > 0 ? ", " : "") + rewards.get(index).getCount() + "x ").append(rewards.get(index).getHoverName());
            }
            lines.add(reward.withStyle(style -> style.withColor(0x7FA8FF)));
        }
        return lines;
    }

    private Optional<GuideChapter> tabAt(double mouseX, double mouseY) {
        if (mouseY < windowY - 21 || mouseY >= windowY + 3) {
            return Optional.empty();
        }
        int index = (int) Math.floor((mouseX - windowX - GuideLayout.PADDING) / GuideLayout.TAB_STEP);
        if (index < 0 || index >= snapshot.chapters().size()) {
            return Optional.empty();
        }
        int tabLeft = windowX + GuideLayout.PADDING + index * GuideLayout.TAB_STEP;
        return mouseX < tabLeft + GuideLayout.TAB_WIDTH ? Optional.of(snapshot.chapters().get(index)) : Optional.empty();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (snapshot == null || button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        for (GuideButton guideButton : buttons) {
            if (guideButton.click(mouseX, mouseY)) {
                return true;
            }
        }
        if (intro.isActive()) {
            return true;
        }
        long now = Util.getMillis();
        Optional<GuideChapter> tab = tabAt(mouseX, mouseY);
        if (tab.isPresent()) {
            selectChapter(tab.get(), now);
            return true;
        }
        if (map.scroll().mouseClicked(mouseX, mouseY)) {
            return true;
        }
        Optional<GuideQuest> node = map.questAt(currentChapter(), mouseX, mouseY);
        if (node.isPresent()) {
            GuideQuest quest = node.get();
            if (quest.status() == QuestStatus.READY && quest.id().equals(selectedQuestId)) {
                claim(quest);
            } else {
                selectQuest(quest.id(), now);
            }
            return true;
        }
        return detail.mouseClicked(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return map.scroll().mouseDragged(mouseY) || detail.scroll().mouseDragged(mouseY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        map.scroll().mouseReleased();
        detail.scroll().mouseReleased();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return map.scroll().mouseScrolled(mouseX, mouseY, delta) || detail.scroll().mouseScrolled(mouseX, mouseY, delta) || super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        ItemStack hovered = detail.hoveredItem();
        if (!hovered.isEmpty()) {
            Optional<RecipeViewerLink.Lookup> lookup = RecipeViewerLink.lookupForKey(keyCode, scanCode);
            if (lookup.isPresent()) {
                RecipeViewerLink.show(hovered, lookup.get());
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void claim(GuideQuest quest) {
        actions.claim(quest);
    }

    @Override
    public void completeLesson(GuideQuest quest) {
        actions.completeLesson(quest);
    }

    @Override
    public void toggleTrack(GuideQuest quest) {
        actions.toggleTrack(quest);
    }

    @Override
    public void showRecipes(GuideQuest quest) {
        actions.showRecipes(quest);
    }

    @Override
    public boolean isTracked(GuideQuest quest) {
        return quest.id().equals(GuideConfig.trackedQuestId());
    }

}
