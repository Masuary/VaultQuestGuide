package com.masuary.vaultquestguide.client.model;

import com.masuary.vaultquestguide.client.render.GuiPainter;
import com.masuary.vaultquestguide.client.render.GuiTextures;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.quest.base.Quest;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Quest icons: Vault Hunters' quest art, except where it reuses placeholder art for a quest about one specific item. */
public final class QuestIcons {

    private static final String CHAMPION_BADGE = "champion_badge";

    private static final Map<String, String> ITEM_OVERRIDES = Map.of(
            "shard_pouch", "sophisticatedbackpacks:backpack",
            "vault_stash", "the_vault:vault_stash",
            "wooden_vault_chest", "the_vault:wooden_chest",
            "complete_vault_crystal", "the_vault:vault_crystal",
            "crystal_augments", "the_vault:augment_piece",
            "training_dummy", "the_vault:training_dummy",
            "etching_codex", "the_vault:etching_application_table",
            "crystal_objectives", "the_vault:crystal_seal_sage",
            "champion_auras", CHAMPION_BADGE);

    private QuestIcons() {
    }

    public static void draw(PoseStack pose, Quest quest, int x, int y, int size, float brightness) {
        String override = ITEM_OVERRIDES.get(quest.getId());
        if (CHAMPION_BADGE.equals(override)) {
            GuiPainter.tinted(pose, GuiTextures.CHAMPION_BADGE.location(), x, y, size, brightness, brightness, brightness, 1.0F);
            return;
        }
        ItemStack item = override == null ? ItemStack.EMPTY : itemStack(override);
        if (!item.isEmpty()) {
            GuiPainter.item(pose, item, x, y, size);
            return;
        }
        ResourceLocation icon = quest.getIcon();
        GuiPainter.tinted(pose, ResourceLocation.fromNamespaceAndPath(icon.getNamespace(), "textures/" + icon.getPath() + ".png"), x, y, size, brightness, brightness, brightness, 1.0F);
    }

    public static ItemStack itemStack(String itemId) {
        Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(itemId));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
