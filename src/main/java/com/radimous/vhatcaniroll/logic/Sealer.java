package com.radimous.vhatcaniroll.logic;

import com.radimous.vhatcaniroll.mixin.accessors.ArtisanStationScreenAccessor;
import iskallia.vault.client.gui.screen.block.artisan.ArtisanStationScreen;
import iskallia.vault.client.gui.screen.stats.StatListGroup;
import iskallia.vault.client.gui.screen.stats.StatListRow;
import iskallia.vault.client.gui.screen.stats.StatListText;
import iskallia.vault.config.gear.VaultGearCraftingConfig;
import iskallia.vault.config.gear.VaultGearTierConfig;
import iskallia.vault.container.ArtisanTab;
import iskallia.vault.core.util.WeightedList;
import iskallia.vault.gear.attribute.VaultGearModifier;
import iskallia.vault.gear.data.VaultGearData;
import iskallia.vault.gear.modification.GearRollPool;
import iskallia.vault.gear.modification.operation.SealGearModification;
import iskallia.vault.gear.tooltip.GearRangeLines;
import iskallia.vault.gear.unique.UniqueEffects;
import iskallia.vault.init.ModConfigs;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.*;

public class Sealer {


    public static boolean inSealerTab() {
        return Minecraft.getInstance().screen instanceof ArtisanStationScreen s
                && ((ArtisanStationScreenAccessor) s).getTab() == ArtisanTab.SEAL;
    }

    public static Optional<StatListGroup> getSeals(ItemStack gear){
        List<StatListRow> rows = new ArrayList<>();
        VaultGearData data = VaultGearData.read(gear);

        var possible = possibleEntries(gear);
        int affixes = 0;

        for (var p: possible) {
            StatListRow row = possibleRow(p, data.getItemLevel());
            rows.add(row);
            affixes++;
        }

        if (affixes == 0) {
            return Optional.empty();
        } else {
            return Optional.of(StatListGroup.of("possible_seals", "Possible Seals", rows).withBadge(List.of(new StatListText(String.valueOf(affixes), 5592405))).keepingZeros().startingFolded());
        }
    }

    // accessor on package private class doesn't work for static method, so we have to use reflection like retards
    // thanks iskall

    private static java.lang.reflect.Method groupsMethod;

    private static String percentText(float chance) {
        float percent = chance * 100.0F;
        String var10000 = percent == (float)Math.round(percent) ? String.valueOf(Math.round(percent)) : String.format(Locale.ROOT, "%.1f", percent);
        return var10000 + "%";
    }

    private static StatListRow possibleRow(GearRollPool.PossibleRoll roll, int itemLevel) {
        Component label =
                UniqueEffects.rangeLine(roll.tierGroup(), roll.tierGroup().getModifiersForLevel(itemLevel))
                .or(() -> GearRangeLines.rangeLine(roll.tierGroup(), roll.tierGroup().getModifiersForLevel(itemLevel), roll.type(), LogicalSide.CLIENT))
                        .orElse(new TextComponent("ERR"));
        String key = "possible_affixes:" + roll.type().name() + ":" + roll.tierGroup().getIdentifier();
        String chance = percentText((float) roll.chance());
        return StatListRow.stat(key, label.getString()).label(label).value(chance, 11184810).signature(key + "|" + chance).tooltip(() -> possibleTooltip(roll, itemLevel, label, chance));
    }

    private static List<Component> possibleTooltip(GearRollPool.PossibleRoll roll, int itemLevel, Component label, String chance) {
        List<Component> lines = new ArrayList<>();
        lines.add(label);
        return lines;
    }


    @SuppressWarnings("unchecked")
    public static List<StatListGroup> groups(ItemStack gear) {
        try {
            if (groupsMethod == null) {
                var m = Class.forName("iskallia.vault.client.gui.screen.block.artisan.ArtisanGearRows").getDeclaredMethod("groups", ItemStack.class);
                m.setAccessible(true);
                groupsMethod = m;
            }
            return (List<StatListGroup>) groupsMethod.invoke(null, gear);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static List<GearRollPool.PossibleRoll> possibleEntries(ItemStack gear) {
        var res = new ArrayList<GearRollPool.PossibleRoll>();
        WeightedList<SealGearModification.VorpalOption> vorpalOptions = sealOutcomes(gear);

        vorpalOptions.forEach((key, value) -> {
            res.add(new GearRollPool.PossibleRoll(
                    key.type(),
                    key.outcome().tierGroup(),
                    value/vorpalOptions.getTotalWeight()
            ));
        });

        return res;
    }

    // stuff below is mostly copied private stuff
    private static WeightedList<SealGearModification.VorpalOption> sealOutcomes(ItemStack stack){
        VaultGearData data = VaultGearData.read(stack);
        VaultGearTierConfig cfg = VaultGearTierConfig.getConfig(stack).orElse(null);
        if (cfg == null) {
            return new WeightedList<>();
        }
        if (cfg.getSealOutcomes().isEmpty()) {
            return fallbackSealOptions(stack, data, cfg, null);
        }

        WeightedList<SealGearModification.VorpalOption> options = new WeightedList<>();
        Set<ResourceLocation> liveUniqueEffects = ModConfigs.UNIQUE_EFFECTS.getEffectIdsOnLiveUniques(ModConfigs.UNIQUE_GEAR);
        Set<ResourceLocation> effectsAlreadyOnGear = modifierIdentifiersOn(data);

        for (VaultGearTierConfig.ModifierTierGroup outcome : cfg.getSealOutcomes()) {
            if (!effectsAlreadyOnGear.contains(outcome.getIdentifier())
                    && liveUniqueEffects.contains(outcome.getIdentifier())
                    && VaultGearCraftingConfig.ProficiencyStep.isModifierAllowed(stack, outcome.getIdentifier())) {
                List<VaultGearTierConfig.ModifierTier<?>> tiers = outcome.getModifiersForLevel(data.getItemLevel())
                        .stream()
                        .filter(tierx -> tierx.getMinLevel() < 101 && tierx.getWeight() > 0)
                        .toList();
                int outcomeWeight = tiers.stream().mapToInt(VaultGearTierConfig.ModifierTier::getWeight).sum();

                for (VaultGearTierConfig.ModifierTier<?> tier : tiers) {
                    options.add(
                            new SealGearModification.VorpalOption(outcome.getTargetAffixTagGroup().getTargetAffixType(), new VaultGearTierConfig.ModifierOutcome<>(tier, outcome)),
                            1.0 * tier.getWeight() / outcomeWeight
                    );
                }
            }
        }

        return options;
    }

    private static final List<VaultGearModifier.AffixType> SEALED_LINE_SEARCH_ORDER = List.of(
            VaultGearModifier.AffixType.PREFIX, VaultGearModifier.AffixType.SUFFIX, VaultGearModifier.AffixType.IMPLICIT
    );

    private static Set<ResourceLocation> modifierIdentifiersOn(VaultGearData data) {
        Set<ResourceLocation> identifiers = new HashSet<>();

        for (VaultGearModifier.AffixType type : SEALED_LINE_SEARCH_ORDER) {
            data.getModifiers(type).stream().map(VaultGearModifier::getModifierIdentifier).filter(Objects::nonNull).forEach(identifiers::add);
        }

        return identifiers;
    }



    private static WeightedList<SealGearModification.VorpalOption> fallbackSealOptions(
            ItemStack stack, VaultGearData data, VaultGearTierConfig cfg, @Nullable VaultGearModifier.AffixType requiredType
    ) {
        WeightedList<SealGearModification.VorpalOption> options = new WeightedList<>();
        cfg.getGenericGroupsFulfilling(group -> !group.getTags().contains("noLegendary"))
                .forEach(
                        tuple -> {
                            VaultGearTierConfig.ModifierAffixTagGroup affixGroup = tuple.getA();
                            VaultGearTierConfig.ModifierTierGroup tierGroup = tuple.getB();
                            VaultGearModifier.AffixType type = affixGroup.getTargetAffixType();
                            if (affixGroup.isGenericGroup() && type != null && (requiredType == null || type == requiredType)) {
                                if (VaultGearCraftingConfig.ProficiencyStep.isModifierAllowed(stack, tierGroup.getIdentifier())) {
                                    tierGroup.getModifiersForLevel(data.getItemLevel())
                                            .forEach(
                                                    tier -> options.add(
                                                            new SealGearModification.VorpalOption(
                                                                    type, new VaultGearTierConfig.ModifierOutcome<>((VaultGearTierConfig.ModifierTier<?>)tier, tierGroup)
                                                            ),
                                                            tier.getWeight()
                                                    )
                                            );
                                }
                            }
                        }
                );
        return options;
    }
}
