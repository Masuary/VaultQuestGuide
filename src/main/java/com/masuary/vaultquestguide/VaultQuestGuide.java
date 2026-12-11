package com.masuary.vaultquestguide;

import com.masuary.vaultquestguide.client.ClientSetup;
import com.masuary.vaultquestguide.client.GuideConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(VaultQuestGuide.MOD_ID)
public final class VaultQuestGuide {

    public static final String MOD_ID = "vaultquestguide";

    public VaultQuestGuide() {
        ModLoadingContext context = ModLoadingContext.get();
        context.registerExtensionPoint(IExtensionPoint.DisplayTest.class, IExtensionPoint.DisplayTest.IGNORE_SERVER_VERSION);
        context.registerConfig(ModConfig.Type.CLIENT, GuideConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientSetup::register);
    }
}
