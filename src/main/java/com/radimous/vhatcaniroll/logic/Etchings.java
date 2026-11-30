package com.radimous.vhatcaniroll.logic;

import com.radimous.vhatcaniroll.Config;
import com.radimous.vhatcaniroll.logic.modifiervalues.EtchingModifierValues;
import com.radimous.vhatcaniroll.logic.modifiervalues.ModifierValues;
import iskallia.vault.config.UniqueGearConfig;
import iskallia.vault.config.gear.EtchingTierConfig;
import iskallia.vault.config.gear.VaultEtchingConfig;
import iskallia.vault.config.gear.VaultGearTierConfig;
import iskallia.vault.gear.attribute.VaultGearAttributeRegistry;
import iskallia.vault.init.ModConfigs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Etchings {
    public static List<Component> getEtchingInfo(VaultEtchingConfig.EtchingEntry etching, int greedTier) {
        ArrayList<Component> modList = new ArrayList<>();
        var attributes = etching.getAttributes();
        for (EtchingTierConfig.EtchingModifierTierGroup modTierGroup: attributes) {
            if (Config.DEBUG_ETCHINGS.get()) {
                modList.add(new TextComponent("ID: " + modTierGroup.getIdentifier().toString()));
            }
            var atr = VaultGearAttributeRegistry.getAttribute(modTierGroup.getAttribute());
            // just a safe typecast that looks awful
            ArrayList<EtchingTierConfig.EtchingModifierTier<?>> filteredTiers = modTierGroup.getModifiersForGreedTier(greedTier) instanceof ArrayList<EtchingTierConfig.EtchingModifierTier<?>> list ? list : new ArrayList<>();
            modList.add(EtchingModifierValues.getEtchingComponent(etching, atr, filteredTiers));
        }

        return modList;
    }

    public static String getTier(VaultEtchingConfig.EtchingEntry etching, int greedTier){
        var highestMinTier = -1;
        var attributes = etching.getAttributes();
        for (EtchingTierConfig.EtchingModifierTierGroup modTierGroup: attributes) {
            var atr = VaultGearAttributeRegistry.getAttribute(modTierGroup.getAttribute());
            // just a safe typecast that looks awful
            ArrayList<EtchingTierConfig.EtchingModifierTier<?>> filteredTiers = modTierGroup.getModifiersForGreedTier(greedTier) instanceof ArrayList<EtchingTierConfig.EtchingModifierTier<?>> list ? list : new ArrayList<>();
            for (var t: filteredTiers) {
                if (t.getMinGreedTier() > highestMinTier) {
                    highestMinTier = t.getMinGreedTier();
                }
            }
        }
        if (highestMinTier == -1){
            return "";
        }
        return highestMinTier + "";

    }
}
