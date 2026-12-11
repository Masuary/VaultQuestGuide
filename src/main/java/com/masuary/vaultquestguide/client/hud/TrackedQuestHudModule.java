package com.masuary.vaultquestguide.client.hud;

import com.masuary.vaultquestguide.client.GuideConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.screen.hud.HudEditorScreen;
import iskallia.vault.client.render.HudPosition;
import iskallia.vault.client.render.hud.module.AbstractHudModule;
import iskallia.vault.client.render.hud.module.context.ModuleRenderContext;
import iskallia.vault.config.quest.QuestConfig;
import iskallia.vault.quest.QuestState;
import iskallia.vault.quest.base.Quest;
import iskallia.vault.quest.client.ClientQuestState;
import iskallia.vault.task.renderer.context.GodAltarRendererContext;
import iskallia.vault.util.Alignment;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/** The tracked quest as a Vault Hunters HUD module, drawn like VH's bounty list and moved or scaled in VH's own HUD editor. */
public final class TrackedQuestHudModule extends AbstractHudModule<ModuleRenderContext> {

    private static final String TITLE = "Tracked Quest";
    private static final int TITLE_RGB = 0xFFAA00;
    private static final int PROGRESS_RGB = 0xFFFFFF;
    private static final int READY_RGB = 0x55FF55;
    private static final int ROW_HEIGHT = 11;
    private static final int GOAL_WRAP_WIDTH = 150;
    private static final int MINIMUM_WIDTH = 130;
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
        Optional<Tracked> tracked = shown(context);
        if (tracked.isEmpty()) {
            return;
        }
        PoseStack pose = context.getPoseStack();
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(0.0, 5.0, 0.0);
        GodAltarRendererContext renderer = GodAltarRendererContext.forHud(pose, 0.0F, font);
        renderer.renderTitleBar(TITLE, TITLE_RGB, titleHint(tracked.get()));
        List<Row> rows = rows(tracked.get());
        for (int index = 0; index < rows.size(); index++) {
            Row row = rows.get(index);
            pose.pushPose();
            pose.translate(0.0, index * ROW_HEIGHT, 0.0);
            renderer.renderProgressLine(row.text(), row.hint(), row.hintRgb(), row.bullet());
            pose.popPose();
        }
        pose.popPose();
    }

    private record Row(String text, String hint, int hintRgb, boolean bullet) {
    }

    /** Same rows as Vault Hunters' bounty list: the quest with its progress, then the goal wrapped underneath. */
    private static List<Row> rows(Tracked tracked) {
        float target = tracked.quest().getTargetProgress();
        String progress = tracked.ready() ? "Claim" : amount(tracked.progress()) + " / " + amount(target);
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(tracked.quest().getName(), progress, tracked.ready() ? READY_RGB : PROGRESS_RGB, true));
        String goal = tracked.ready() ? "Open the quest book to claim" : tracked.quest().getPresentation().goal();
        for (FormattedText line : Minecraft.getInstance().font.getSplitter().splitLines(goal, GOAL_WRAP_WIDTH, Style.EMPTY)) {
            rows.add(new Row(line.getString(), null, PROGRESS_RGB, false));
        }
        return rows;
    }

    private static String titleHint(Tracked tracked) {
        float target = tracked.quest().getTargetProgress();
        if (tracked.ready()) {
            return "Ready";
        }
        return Math.round(target <= 0.0F ? 0.0F : 100.0F * Math.min(1.0F, tracked.progress() / target)) + "%";
    }

    private static String amount(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static Optional<Tracked> shown(ModuleRenderContext context) {
        return tracked().or(() -> context.isEditing() ? sample() : Optional.empty());
    }

    @Override
    protected int baseWidth(ModuleRenderContext context) {
        Optional<Tracked> tracked = shown(context);
        if (tracked.isEmpty()) {
            return MINIMUM_WIDTH;
        }
        Font font = Minecraft.getInstance().font;
        int width = font.width(TITLE + " | " + titleHint(tracked.get()));
        for (Row row : rows(tracked.get())) {
            String lead = row.bullet() ? " - " : "   ";
            width = Math.max(width, font.width(lead + row.text() + (row.hint() == null ? "" : " | " + row.hint())));
        }
        return Math.max(MINIMUM_WIDTH, width + 13);
    }

    @Override
    protected int baseHeight(ModuleRenderContext context) {
        return shown(context).map(tracked -> 12 + rows(tracked).size() * ROW_HEIGHT + 8).orElse(0);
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
