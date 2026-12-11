package com.masuary.vaultquestguide.client;

import net.minecraftforge.common.ForgeConfigSpec;

public final class GuideConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue REPLACE_QUEST_BOOK;
    public static final ForgeConfigSpec.ConfigValue<String> TRACKED_QUEST_ID;
    public static final ForgeConfigSpec.ConfigValue<String> HUD_POSITION;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        REPLACE_QUEST_BOOK = builder
                .comment("Open the Vault Quest Guide instead of the Vault Hunters quest book.")
                .define("replaceQuestBook", true);
        TRACKED_QUEST_ID = builder
                .comment("Quest shown on the HUD tracker; empty for none. Set from the guide with Track.")
                .define("trackedQuestId", "");
        HUD_POSITION = builder
                .comment("Tracked quest HUD position as saved by the Vault Hunters HUD editor; empty for the default spot.")
                .define("hudPosition", "");
        SPEC = builder.build();
    }

    private GuideConfig() {
    }

    public static String trackedQuestId() {
        return TRACKED_QUEST_ID.get();
    }

    public static void setTrackedQuestId(String questId) {
        TRACKED_QUEST_ID.set(questId);
        TRACKED_QUEST_ID.save();
    }

    public static void setHudPosition(String serializedPosition) {
        HUD_POSITION.set(serializedPosition);
        HUD_POSITION.save();
    }
}
