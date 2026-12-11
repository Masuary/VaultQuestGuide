package com.masuary.vaultquestguide.client;

import com.masuary.vaultquestguide.client.hud.TrackedQuestHudModule;
import com.masuary.vaultquestguide.client.screen.QuestGuideScreen;
import iskallia.vault.client.gui.screen.quest.QuestOverviewElementScreen;
import iskallia.vault.client.hud.HudGroup;
import iskallia.vault.client.hud.HudModuleRegistration;
import iskallia.vault.client.hud.VaultHud;
import net.minecraftforge.client.event.ScreenOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ClientSetup {

    private ClientSetup() {
    }

    public static void register() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientSetup::onClientSetup);
        MinecraftForge.EVENT_BUS.addListener(ClientSetup::onScreenOpen);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> VaultHud.registerModule(HudModuleRegistration.of(HudGroup.ADDONS, TrackedQuestHudModule::new)
                .title("Tracked Quest")
                .addedBy("Vault Quest Guide")));
    }

    /** Every Vault Hunters path to the quest book (item, keybind, statistics tab) builds a QuestOverviewElementScreen; swap it here. */
    private static void onScreenOpen(ScreenOpenEvent event) {
        if (event.getScreen() instanceof QuestOverviewElementScreen && GuideConfig.REPLACE_QUEST_BOOK.get()) {
            event.setScreen(new QuestGuideScreen());
        }
    }
}
