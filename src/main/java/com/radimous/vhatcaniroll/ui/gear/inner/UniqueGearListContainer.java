package com.radimous.vhatcaniroll.ui.gear.inner;

import com.radimous.vhatcaniroll.Config;
import com.radimous.vhatcaniroll.logic.ModifierCategory;
import iskallia.vault.client.gui.framework.ScreenTextures;
import iskallia.vault.client.gui.framework.element.FakeItemSlotElement;
import iskallia.vault.client.gui.framework.element.LabelElement;
import iskallia.vault.client.gui.framework.element.NineSliceElement;
import iskallia.vault.client.gui.framework.element.VerticalScrollClipContainer;
import iskallia.vault.client.gui.framework.screen.layout.ScreenLayout;
import iskallia.vault.client.gui.framework.spatial.Padding;
import iskallia.vault.client.gui.framework.spatial.Spatials;
import iskallia.vault.client.gui.framework.spatial.spi.ISpatial;
import iskallia.vault.client.gui.framework.text.LabelTextStyle;
import iskallia.vault.config.UniqueGearConfig;
import iskallia.vault.config.gear.VaultGearTierConfig;
import iskallia.vault.gear.VaultGearRarity;
import iskallia.vault.gear.VaultGearState;
import iskallia.vault.gear.attribute.VaultGearModifier;
import iskallia.vault.gear.data.VaultGearData;
import iskallia.vault.gear.tooltip.UniqueRollLines;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModGearAttributes;
import iskallia.vault.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;
import org.apache.commons.lang3.text.WordUtils;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.radimous.vhatcaniroll.VHatCanIRoll.ERROR_STYLE;

public class UniqueGearListContainer extends VerticalScrollClipContainer<UniqueGearListContainer> implements InnerGearScreen {

    Map<ResourceLocation, Integer> scrollPositions = new HashMap<>();
    int maxHeight = 1;
    private boolean eePossible;
    private boolean eeActive;

    public UniqueGearListContainer(ISpatial spatial, int lvl, ModifierCategory modifierCategory, ItemStack gearPiece) {
        super(spatial, Padding.ZERO, ScreenTextures.INSET_BLACK_BACKGROUND);
        int labelX = 9;
        int labelY = 7;

        Map<ResourceLocation, UniqueGearConfig.Entry> uniqueRegistry = ModConfigs.UNIQUE_GEAR.getRegistry();
        var goodEntries = uniqueRegistry.entrySet().stream().filter(entry -> gearPiece.getItem() ==  entry.getValue().getItem()).toList();

        var uniqueConfig = ModConfigs.VAULT_GEAR_CONFIG.get(VaultGearTierConfig.UNIQUE_ITEM);

        for (Map.Entry<ResourceLocation, UniqueGearConfig.Entry> entry : goodEntries) {
            UniqueGearConfig.Entry value = entry.getValue();
            String name = value.getName();
            if (name == null) {
                continue;
            }
            Map<UniqueGearConfig.AffixTargetType, List<ResourceLocation>> modifierIdentifiers = value.getModifierIdentifiers();
            if (modifierIdentifiers == null) {
                continue;
            }
            int iconHeight = labelY;

            labelY += 5;
            LabelElement<?> nameLabel = new LabelElement<>(
                Spatials.positionXY(labelX + 20, labelY).width(this.innerWidth() - labelX).height(15),
                new TextComponent(name), LabelTextStyle.defaultStyle()
            );
            this.addElement(nameLabel);
            labelY += 20;

            ItemStack displayStack = new ItemStack(gearPiece.getItem());
            VaultGearData gearData = VaultGearData.read(displayStack);
            if (gearPiece.getItem() == ModItems.JEWEL) {
                gearData.setRarity(VaultGearRarity.UNIQUE);
                gearData.createOrReplaceAttributeValue(ModGearAttributes.UNIQUE_ITEM_KEY, value.getId());
            }
            gearData.setState(VaultGearState.IDENTIFIED);
            gearData.write(displayStack);
            var startTime = System.currentTimeMillis();
            var models = value.getModels();
            scrollPositions.put(value.getId(), iconHeight);
            List<ResourceLocation> modelList = models == null ? null : models.keySet().stream().filter(Objects::nonNull).toList();
            AtomicBoolean appliedOnce = new AtomicBoolean(false);
            this.addElement(new FakeItemSlotElement<>(Spatials.positionXY(labelX - 4, iconHeight).width(16).height(16), () -> {
                long elapsed = System.currentTimeMillis() - startTime;
                if (appliedOnce.get() && (modelList == null || modelList.size() <= 1)) {
                    return displayStack;
                }

                // apply model
                if (modelList != null) {
                    gearData.createOrReplaceAttributeValue(ModGearAttributes.GEAR_MODEL, modelList.get((int) ((elapsed / 3000) % modelList.size())));
                } else {
                    // jewel colors
                    for (var mod : modifierIdentifiers.entrySet()) {
                        for(ResourceLocation id : mod.getValue()) {
                            VaultGearModifier<?> modifier = uniqueConfig.generateModifier(id, lvl, new Random());
                            if (modifier != null) {
                                mod.getKey().apply(gearData, modifier);
                            }
                        }
                    }
                }
                gearData.write(displayStack);
                appliedOnce.set(true);
                return displayStack;
            }, () -> false, ScreenTextures.EMPTY, ScreenTextures.EMPTY));

            List<Component> mlist = UniqueRollLines.forUnique(entry.getKey(), lvl, LogicalSide.CLIENT);
            for (int lineIndex = 1; lineIndex < mlist.size(); lineIndex++) {
                Component line = mlist.get(lineIndex);
                LabelElement<?> wrappedLine = new LabelElement<>(
                    Spatials.positionXY(labelX, labelY).width(this.innerWidth() - labelX).height(9),
                    Spatials.width(this.innerWidth() - labelX * 2 - 6).height(9),
                    line, LabelTextStyle.wrap());
                this.addElement(wrappedLine);
                labelY += Math.max(wrappedLine.getTextStyle().calculateLines(line, wrappedLine.width()) * 10, 10);
            }
            this.addElement(new NineSliceElement<>(
                Spatials.positionXY(0, labelY).width(this.innerWidth()).height(3),
                ScreenTextures.BUTTON_EMPTY));
            labelY += 10;
            maxHeight = labelY;
        }
        if (goodEntries.isEmpty()) {
            String itemName = "Item";
            var regName = gearPiece.getItem().getRegistryName();
            if (regName != null) {
                itemName = regName.getPath().replace("_", " ");
            }
            itemName = WordUtils.capitalize(itemName);

            this.addElement(new LabelElement<>(
                Spatials.positionXY(labelX, labelY).width(this.innerWidth() - labelX).height(15),
                new TextComponent("No unique " + itemName).withStyle(ERROR_STYLE), LabelTextStyle.defaultStyle()));
            labelY += 10;
            eePossible = true;
        }
        if (Config.DEBUG_UNIQUE_GEAR.get()) {
            var badEntries = uniqueRegistry.entrySet().stream().filter(entry -> gearPiece.getItem() == entry.getValue().getItem()).toList();
            this.addElement(new LabelElement<>(
                Spatials.positionXY(labelX, labelY).width(this.innerWidth() - labelX).height(15),
                new TextComponent("[DEBUG] BAD ENTRIES:").withStyle(ERROR_STYLE), LabelTextStyle.defaultStyle()));
            labelY += 10;
            for (Map.Entry<ResourceLocation, UniqueGearConfig.Entry> entry : badEntries) {
                this.addElement(new LabelElement<>(
                    Spatials.positionXY(labelX, labelY).width(this.innerWidth() - labelX).height(15),
                    new TextComponent("ID: " + entry.getKey().toString()).withStyle(ERROR_STYLE),
                    LabelTextStyle.defaultStyle()));
                labelY += 10;
                UniqueGearConfig.Entry value = entry.getValue();
                if (value == null) {
                    continue;
                }
                this.addElement(new LabelElement<>(
                    Spatials.positionXY(labelX, labelY).width(this.innerWidth() - labelX).height(15),
                    new TextComponent("Models: " + value.getModels()).withStyle(ERROR_STYLE),
                    LabelTextStyle.defaultStyle()));
                labelY += 16;
            }
        }
    }

    public float getScroll() {
        return this.verticalScrollBarElement.getValue();
    }

    public void setScroll(float scroll) {
        this.verticalScrollBarElement.setValue(scroll);
    }

    @Override
    public InnerGearScreen create(ISpatial spatial, int lvl, ModifierCategory modifierCategory, ItemStack gearPiece, boolean mythic) {
        return new UniqueGearListContainer(spatial, lvl, modifierCategory, gearPiece);
    }

    @Override public Component getTitle() {
        return new TranslatableComponent("vhatcaniroll.screen.title.unique").withStyle(ChatFormatting.BLACK);
    }

    @Override public boolean enableCategoryButtons() {
        return false;
    }

    public void scrollToUnique(ResourceLocation uniqueId) {
        Integer pos = scrollPositions.get(uniqueId);
        if (pos == null) {
            return;
        }
        int scrollPos = Math.max(0, pos - 3);
        int maxScroll = Math.max(1, maxHeight - innerHeight());

        float scrollRatio = (float) scrollPos / maxScroll;
        setScroll(Mth.clamp(scrollRatio, 0, 1));
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int buttonIndex) {
        if (eePossible && !eeActive) {
            eeActive = true;
            Hmmmmm.cookieDialog(this::addElement, this::removeElement, this::innerWidth, this::innerHeight);
            ScreenLayout.requestLayout();
        }
        return super.onMouseClicked(mouseX, mouseY, buttonIndex);
    }
}