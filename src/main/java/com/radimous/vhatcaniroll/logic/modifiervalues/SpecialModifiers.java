package com.radimous.vhatcaniroll.logic.modifiervalues;

import com.mojang.datafixers.util.Pair;
import com.radimous.vhatcaniroll.logic.ComponentUtil;
import com.radimous.vhatcaniroll.mixin.accessors.AbilityFloatValueAttributeReaderInvoker;
import iskallia.vault.config.gear.VaultGearTierConfig;
import iskallia.vault.core.vault.modifier.registry.VaultModifierRegistry;
import iskallia.vault.core.vault.modifier.spi.VaultModifier;
import iskallia.vault.gear.attribute.VaultGearAttribute;
import iskallia.vault.gear.attribute.VaultGearAttributeInstance;
import iskallia.vault.gear.attribute.VaultGearModifier;
import iskallia.vault.gear.attribute.ability.AbilityAreaOfEffectPercentAttribute;
import iskallia.vault.gear.attribute.ability.AbilityLevelAttribute;
import iskallia.vault.gear.attribute.ability.special.EntropyPoisonModification;
import iskallia.vault.gear.attribute.ability.special.FrostNovaVulnerabilityModification;
import iskallia.vault.gear.attribute.ability.special.base.SpecialAbilityConfig;
import iskallia.vault.gear.attribute.ability.special.base.SpecialAbilityGearAttribute;
import iskallia.vault.gear.attribute.ability.special.base.SpecialAbilityModification;
import iskallia.vault.gear.attribute.ability.special.base.template.FloatRangeModification;
import iskallia.vault.gear.attribute.ability.special.base.template.IntRangeModification;
import iskallia.vault.gear.attribute.ability.special.base.template.config.FloatRangeConfig;
import iskallia.vault.gear.attribute.ability.special.base.template.config.IntRangeConfig;
import iskallia.vault.gear.attribute.ability.special.base.template.value.FloatValue;
import iskallia.vault.gear.attribute.ability.special.base.template.value.IntValue;
import iskallia.vault.gear.attribute.config.ConfigurableAttributeGenerator;
import iskallia.vault.gear.attribute.config.FloatAttributeGenerator;
import iskallia.vault.gear.attribute.config.IntegerAttributeGenerator;
import iskallia.vault.gear.attribute.config.PairAttributeGenerator;
import iskallia.vault.gear.attribute.custom.RandomGodVaultModifierAttribute;
import iskallia.vault.gear.attribute.custom.ability.AbilityTriggerOnDamageAttribute;
import iskallia.vault.gear.attribute.custom.ability.ArcaneNovaOnHitAttribute;
import iskallia.vault.gear.attribute.custom.ability.BroodmotherWebAttribute;
import iskallia.vault.gear.attribute.custom.effect.EffectTrialAttribute;
import iskallia.vault.gear.attribute.custom.loot.AbilityCastOnLootAttribute;
import iskallia.vault.gear.attribute.custom.loot.ManaPerLootAttribute;
import iskallia.vault.gear.attribute.talent.RandomVaultModifierAttribute;
import iskallia.vault.gear.attribute.talent.TalentLevelAttribute;
import iskallia.vault.gear.reader.FloatValueModifierReader;
import iskallia.vault.gear.reader.IntegerValueModifierReader;
import iskallia.vault.gear.reader.VaultGearModifierReader;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModGearAttributes;
import iskallia.vault.skill.ability.AbilityType;
import iskallia.vault.skill.base.Skill;
import iskallia.vault.util.StringUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.radimous.vhatcaniroll.VHatCanIRoll.ERROR_STYLE;


/**
 * This handles very ugly parts
 */
public class SpecialModifiers {

    private static final Pattern CLOUD_PATTERN = Pattern.compile("^(?<effect>.*?) ?(?<lvl>I|II|III|IV|V|VI|VII|VIII|IX|X)? (?<suffix>Cloud.*)$");
    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("0.##");

    @SuppressWarnings("unchecked")
    static <T, C> MutableComponent getCustomComponent(VaultGearAttribute<T> atr, C minConfig,
                                            C maxConfig, String atrName, ConfigurableAttributeGenerator<T, C> atrGenerator) {

        // custom based on attribute class
        var customClassComponent = getCustomClassComponent(atr, minConfig, maxConfig, atrGenerator);
        if (customClassComponent != null) {
            return customClassComponent;
        }
        // wold's objectives without relying on wold's classes
        if (minConfig instanceof Supplier<?> supplier){
            try {
                var comp = atr.getReader().getValueDisplay((T) supplier.get());
                if (comp != null){
                    return comp.withStyle(ChatFormatting.WHITE);
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static <T, C> MutableComponent getCustomClassComponent(VaultGearAttribute<T> atr, C minConfig, C maxConfig,  ConfigurableAttributeGenerator<T, C> atrGenerator) {
        if (minConfig == null || maxConfig == null) {
            return null;
        }
        if (minConfig.getClass() != maxConfig.getClass()) {
            return null;
        }

        if (minConfig instanceof RandomGodVaultModifierAttribute.Config minGod && maxConfig instanceof RandomGodVaultModifierAttribute.Config maxGod) {
            return getRandomGodVaultModifierAttributeComponent(minGod, maxGod);
        }

        if (minConfig instanceof RandomVaultModifierAttribute.Config minTemporal && maxConfig instanceof RandomVaultModifierAttribute.Config maxTemporal) {

            var modifierId = minTemporal.getModifier();
            var modifier = VaultModifierRegistry.getOpt(modifierId).orElse(null);
            if (modifier == null) {
                return new TextComponent("modifier " + modifierId + " not found in modifier registry").withStyle(ERROR_STYLE);
            }
            return new TextComponent("+" + (minTemporal.getTime().getMin() / 20) + "s-" + (maxTemporal.getTime().getMax() / 20) + "s of ").append(modifier.getNameComponentFormatted(minTemporal.getCount())).withStyle(atr.getReader().getColoredTextStyle());
        }
        return null;
    }


    static MutableComponent getRandomGodVaultModifierAttributeComponent(RandomGodVaultModifierAttribute.Config minConfig, RandomGodVaultModifierAttribute.Config maxConfig) {
        var reader = RandomGodVaultModifierAttribute.reader();
            var type = VaultGearModifier.AffixType.PREFIX;
        var minTime = minConfig.getTime();
        var maxTime = minConfig.getTime();
        TextComponent valueDisplay;
        if (minTime == maxTime){
            valueDisplay = new TextComponent(minTime.getMin() / 20 + " seconds");
        } else {
            valueDisplay = new TextComponent((minTime.getMin() / 20) + "-" + (maxTime.getMax() / 20) + " seconds");
        }
        VaultModifier<?> modifier = VaultModifierRegistry.getOpt(minConfig.getModifier()).orElse(null);
        if (modifier == null) {
            return new TextComponent("Random Vault God Modifier - NULL ERROR when reading modifier type").withStyle(Style.EMPTY.withColor(14901010));
        }
        return (new TextComponent("")).append(type.getAffixPrefixComponent(minConfig.getCount() >= 0).withStyle(reader.getColoredTextStyle())).append(valueDisplay.withStyle(reader.getColoredTextStyle())).append(" of ").append(minConfig.getCount() > 1 ? minConfig.getCount() + "x " : "").append(modifier.getNameComponentFormatted(minConfig.getCount())).withStyle(reader.getColoredTextStyle());

    }

    private static <T, C> MutableComponent getIntegerValueComponent(VaultGearAttribute<T> atr, C minConfig, C maxConfig, ConfigurableAttributeGenerator<T,C> atrGenerator) {
        var range = atrGenerator.getConfigRangeDisplay(atr.getReader(), minConfig, maxConfig);
        if (range == null) return null;
        var reader = atr.getReader();
        if (reader instanceof IntegerValueModifierReader intReader) {
            @SuppressWarnings("unchecked")
            var inst = new VaultGearAttributeInstance<>(atr, (T)(Object)42069);
            var in = intReader.getValueDisplay(42069);
            var kk = reader.getDisplay(inst, VaultGearModifier.AffixType.PREFIX);
            if (in != null) {
                return (MutableComponent) ComponentUtil.replace(kk, in.getString(), (TextComponent) range);
            }
        }
        return null;
    }


    static MutableComponent getCloudRangeComponent(MutableComponent minConfigDisplay, MutableComponent maxConfigDisplay, VaultGearAttribute<?> atr) {
        // <Effect> [<LVL>] Cloud [when Hit]
        // Poison Cloud
        // Poison III Cloud
        String minString = minConfigDisplay.getString();
        String maxString = maxConfigDisplay.getString();

        String minLvl = getCloudLvl(minString);
        String maxLvl = getCloudLvl(maxString);

        if (minLvl.equals(maxLvl)) {
            return minConfigDisplay.withStyle(atr.getReader().getColoredTextStyle());
        }

        String cloudRange = makeCloudLvlRange(minString, minLvl, maxLvl);
        return new TextComponent(cloudRange).withStyle(atr.getReader().getColoredTextStyle());
    }

    private static String getCloudLvl(String displayString){
        Matcher matcher = CLOUD_PATTERN.matcher(displayString);
        if (matcher.find()) {
            if (matcher.group("lvl") != null) {
                return matcher.group("lvl");
            }
            return "I";
        }
        return "I";
    }

    private static String makeCloudLvlRange(String displayString, String minLvl, String maxLvl){
        Matcher matcher = CLOUD_PATTERN.matcher(displayString);
        if (matcher.find()) {
            return matcher.group("effect") + " " + minLvl + "-" + maxLvl + " " + matcher.group("suffix");
        }
        return displayString;
    }

    static MutableComponent abilityLvlComponent(MutableComponent prev, VaultGearAttribute<?> atr,
                                                AbilityLevelAttribute.Config minConfig) {

        MutableComponent abComp = new TextComponent("+").withStyle(atr.getReader().getColoredTextStyle());
        String[] parts = prev.getString().split("-");

        MutableComponent res = new TextComponent("").withStyle(prev.getStyle());
        if (parts.length == 2) {
            if (parts[0].equals(parts[1])) {
                res.append(parts[0]);
            } else {
                res.append(parts[0]);
                res.append("-");
                res.append(parts[1]);
            }
        } else {
            res.append(prev);
        }
        abComp.append(res);
        abComp.append(" to level of ");
        if (minConfig.getAbilityKey().equals("all_abilities")){
            return abComp.append(new TextComponent("All Abilities").withStyle(Style.EMPTY.withColor(14076214)));
        }
        if (AbilityType.matches(minConfig.getAbilityKey())) {
            return abComp.append("all ")
                .append(new TextComponent(StringUtils.convertToTitleCase(minConfig.getAbilityKey())).withStyle(Style.EMPTY.withColor(14076214)))
                .append(" abilities");
        }
        Optional<Skill> optSkill = ModConfigs.ABILITIES.getAbilityById(minConfig.getAbilityKey());
        if (optSkill.isEmpty()) {
            return abComp.append(new TextComponent(minConfig.getAbilityKey()).withStyle(Style.EMPTY.withColor(14076214)));
        }
        String abName = optSkill.get().getName();
        abComp.append(new TextComponent(abName).withStyle(Style.EMPTY.withColor(14076214)));
        return abComp;
    }

    static MutableComponent talentLvlComponent(MutableComponent prev, VaultGearAttribute<?> atr,
                                                TalentLevelAttribute.Config minConfig) {

        MutableComponent talComp = new TextComponent("+").withStyle(atr.getReader().getColoredTextStyle());

        String[] parts = prev.getString().split("-");

        MutableComponent res = new TextComponent("").withStyle(prev.getStyle());
        if (parts.length == 2) {
            if (parts[0].equals(parts[1])) {
                res.append(parts[0]);
            } else {
                res.append(parts[0]);
                res.append("-");
                res.append(parts[1]);
            }
        } else {
            res.append(prev);
        }
        talComp.append(res);
        talComp.append(" to level of ");
        if (minConfig.getTalent().equals("all_talents")){
            return talComp.append(new TextComponent("All Talents").withStyle(Style.EMPTY.withColor(14076214)));
        }
        Optional<Skill> optSkill = ModConfigs.TALENTS.getTalentById(minConfig.getTalent());
        if (optSkill.isEmpty()) {
            return talComp.append(new TextComponent(minConfig.getTalent()).withStyle(Style.EMPTY.withColor(14076214)));
        }
        String talName = optSkill.get().getName();
        talComp.append(new TextComponent(talName).withStyle(Style.EMPTY.withColor(14076214)));
        return talComp;
    }

}
