package com.masuary.vaultquestguide.client.hud;

import com.masuary.vaultquestguide.client.GuideConfig;
import com.masuary.vaultquestguide.client.model.QuestIcons;
import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.screen.hud.HudEditorScreen;
import iskallia.vault.client.render.HudPosition;
import iskallia.vault.client.render.hud.module.AbstractHudModule;
import iskallia.vault.client.render.hud.module.context.ModuleRenderContext;
import iskallia.vault.config.quest.QuestConfig;
import iskallia.vault.quest.QuestState;
import iskallia.vault.quest.base.Quest;
import iskallia.vault.quest.client.ClientQuestState;
import iskallia.vault.util.Alignment;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.TextComponent;

/** The tracked quest as a Vault Hunters HUD module, so players move and scale it in VH's own HUD editor. */
public final class TrackedQuestHudModule extends AbstractHudModule<ModuleRenderContext> {

    private static final int WIDTH = 132;
    private static final int HEIGHT = 46;
    private static final HudPosition DEFAULT_POSITION = HudPosition.of(Alignment.Horizontal.LEFT, Alignment.Vertical.MIDDLE, 4.0F, -30.0F);

    private HudPosition position;
    private boolean positionChanged;

    public TrackedQuestHudModule() {
        super("vaultquestguide_tracked_quest", "Tracked Quest", "The quest you track in the Vault Quest Guide.");
        String saved = GuideConfig.HUD_POSITION.get();
        position = saved.isEmpty() ? DEFAULT_POSITION : HudPosition.deserialize(saved);
    }

    private record Tracked(Quest quest, float progress, boolean ready) {
    }

    private static Optional<Tracked> tracked() {
        String questId = GuideConfig.trackedQuestId();
        QuestState state = ClientQuestState.INSTANCE.getState();
        if (questId.isEmpty() || state == null || state.getCompleted().contains(questId)) {
            return Optional.empty();
        }
        QuestConfig config = ClientQuestState.INSTANCE.getConfig();
        return config.<Quest>getQuestById(questId).map(quest -> new Tracked(quest, state.getProgress(questId), state.getReadyToComplete().contains(questId)));
    }

    private static Optional<Tracked> sample() {
        QuestState state = ClientQuestState.INSTANCE.getState();
        if (state == null) {
            return Optional.empty();
        }
        QuestConfig config = ClientQuestState.INSTANCE.getConfig();
        return config.getQuests().stream().findFirst().map(quest -> new Tracked(quest, quest.getTargetProgress() / 2.0F, false));
    }

    @Override
    protected void renderModule(ModuleRenderContext context) {
        flushPositionWhenEditorClosed();
        Optional<Tracked> tracked = tracked().or(() -> context.isEditing() ? sample() : Optional.empty());
        if (tracked.isEmpty()) {
            return;
        }
        PoseStack pose = context.getPoseStack();
        Tracked shown = tracked.get();
        GuiComponent.fill(pose, 0, 0, WIDTH, HEIGHT, 0x90000000);
        GuiComponent.fill(pose, 0, 0, 2, HEIGHT, 0xFFFFD45A);
        GuiPainter.smallText(pose, new TextComponent("TRACKED QUEST"), 6, 4, 0xFFD45A, true);
        QuestIcons.draw(pose, shown.quest(), 6, 12, 16, 1.0F);
        GuiPainter.text(pose, new TextComponent(fit(shown.quest().getName(), WIDTH - 32)), 26, 12, 0xFFFFFF, true);
        String goal = shown.ready() ? "Ready - open the book to claim" : shown.quest().getPresentation().goal();
        GuiPainter.smallText(pose, new TextComponent(fit(goal, (WIDTH - 32) * 4 / 3)), 26, 22, shown.ready() ? 0x55FF55 : 0xB0B0B0, true);
        float target = shown.quest().getTargetProgress();
        float fraction = shown.ready() || target <= 0.0F ? 1.0F : Math.min(1.0F, shown.progress() / target);
        GuiPainter.progressBar(pose, 6, 33, WIDTH - 12, 8, fraction,
                shown.ready() ? GuiPainter.PROGRESS_GREEN : GuiPainter.PROGRESS_BLUE,
                shown.ready() ? GuiPainter.PROGRESS_GREEN_TOP : GuiPainter.PROGRESS_BLUE_TOP);
        String amount = amount(shown.ready() ? target : shown.progress()) + " / " + amount(target);
        GuiPainter.smallText(pose, new TextComponent(amount), WIDTH - 8 - Minecraft.getInstance().font.width(amount) * 0.75F, 34, 0xFFFFFF, true);
    }

    private static String fit(String text, int width) {
        Font font = Minecraft.getInstance().font;
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, width - font.width("...")) + "...";
    }

    private static String amount(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    protected int baseWidth(ModuleRenderContext context) {
        return WIDTH;
    }

    @Override
    protected int baseHeight(ModuleRenderContext context) {
        return HEIGHT;
    }

    @Override
    public boolean isHidden(ModuleRenderContext context) {
        flushPositionWhenEditorClosed();
        return tracked().isEmpty();
    }

    @Override
    public HudPosition getPosition() {
        return position;
    }

    /** The editor calls this on every drag step; keep it in memory and write the config once the editor closes. */
    @Override
    public void setPosition(HudPosition newPosition) {
        position = newPosition;
        positionChanged = true;
    }

    @Override
    public void resetToDefaultPosition() {
        setPosition(DEFAULT_POSITION);
    }

    private void flushPositionWhenEditorClosed() {
        if (positionChanged && !(Minecraft.getInstance().screen instanceof HudEditorScreen)) {
            positionChanged = false;
            GuideConfig.setHudPosition(position.serialize());
        }
    }
}
