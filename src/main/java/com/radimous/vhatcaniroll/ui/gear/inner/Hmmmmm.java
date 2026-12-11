package com.radimous.vhatcaniroll.ui.gear.inner;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.atlas.TextureAtlasRegion;
import iskallia.vault.client.gui.framework.ScreenTextures;
import iskallia.vault.client.gui.framework.element.ButtonElement;
import iskallia.vault.client.gui.framework.element.DynamicLabelElement;
import iskallia.vault.client.gui.framework.element.FakeItemSlotElement;
import iskallia.vault.client.gui.framework.element.LabelElement;
import iskallia.vault.client.gui.framework.element.spi.IElement;
import iskallia.vault.client.gui.framework.render.spi.IElementRenderer;
import iskallia.vault.client.gui.framework.screen.layout.ScreenLayout;
import iskallia.vault.client.gui.framework.spatial.Spatials;
import iskallia.vault.client.gui.framework.spatial.spi.IPosition;
import iskallia.vault.client.gui.framework.spatial.spi.ISpatial;
import iskallia.vault.client.gui.framework.text.LabelTextStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static iskallia.vault.client.gui.framework.ScreenTextures.BUTTON_EMPTY_16_48_TEXTURES;


public class Hmmmmm {
    // :)
    public static void cookieDialog(Consumer<IElement> addFn, Consumer<IElement> rmFn, Supplier<Integer> innerWidth, Supplier<Integer> innerHeight){
        var noModifiers = new LabelElement<>(Spatials.positionXY(innerWidth.get()/2 - 60, 20).width(18).height(18), new TextComponent("No crafted modifiers found."), LabelTextStyle.defaultStyle().border4().center());
        var wantCookie = new LabelElement<>(Spatials.positionXY(innerWidth.get()/2 - 54, 80).width(18).height(18), new TextComponent("Would you like a cookie?"), LabelTextStyle.defaultStyle().border4().center());
        var yesBtn = new ButtonElement<>(Spatials.positionXY(innerWidth.get()/2 - 20, 100).width(100).height(20), BUTTON_EMPTY_16_48_TEXTURES, () -> {});
        var noBtn = new ButtonElement<>(Spatials.positionXY(innerWidth.get()/2 - 20, 120).width(100).height(20), BUTTON_EMPTY_16_48_TEXTURES, () -> { /* sad cookie monster noises */});
        var yesLabel = new LabelElement<>(Spatials.positionXY(innerWidth.get()/2 - 6, 105).width(18).height(18), new TextComponent("Yes"), LabelTextStyle.defaultStyle().border4().center());
        var noLabel = new LabelElement<>(Spatials.positionXY(innerWidth.get()/2 - 3, 125).width(18).height(18), new TextComponent("No"), LabelTextStyle.defaultStyle().border4().center());
        var sadCookie = new LabelElement<>(Spatials.positionXY(innerWidth.get()/2 - 65, 145).width(18).height(18), new TextComponent("*Sad cookie monster noises*").withStyle(ChatFormatting.GRAY), LabelTextStyle.defaultStyle().center());
        yesBtn.setOnClick(() -> {
            rmFn.accept(noModifiers);
            rmFn.accept(wantCookie);
            rmFn.accept(yesBtn);
            rmFn.accept(noBtn);
            rmFn.accept(yesLabel);
            rmFn.accept(noLabel);
            rmFn.accept(sadCookie);
            ScreenLayout.requestLayout();
            cookie(addFn, innerWidth, innerHeight);
        });

        noBtn.setOnClick(() -> {
            addFn.accept(sadCookie);
            noBtn.setDisabled(true);
            ScreenLayout.requestLayout();
        });
        addFn.accept(wantCookie);
        addFn.accept(yesLabel);
        addFn.accept(noLabel);
        addFn.accept(noBtn);
        addFn.accept(yesBtn);


    }
    private static void cookie(Consumer<IElement> addFn, Supplier<Integer> innerWidth, Supplier<Integer> innerHeight){
        AtomicInteger counter = new AtomicInteger(0);
            var slot = new ScaledFakeItemSlotElement<>(Spatials.positionXY(innerWidth.get()/2, innerHeight.get()/2), () -> new ItemStack(Items.COOKIE), () -> false, ScreenTextures.EMPTY, ScreenTextures.EMPTY,8*16,8*16, 8f);
        slot.whenClicked(isDisabled -> counter.getAndIncrement());
        addFn.accept(slot);
        addFn.accept(new CookieLabelElement(Spatials.positionXY(innerWidth.get() / 2, innerHeight.get() / 2 - 70).width(18).height(18), counter::get, LabelTextStyle.defaultStyle().border4().center()));
    }

    private static class CookieLabelElement extends DynamicLabelElement<Integer, CookieLabelElement>{
        public CookieLabelElement(IPosition position,
                                  Supplier<Integer> valueSupplier, LabelTextStyle.Builder labelTextStyle) {
            super(position, valueSupplier, labelTextStyle);
        }

        @Override protected void onValueChanged(Integer count) {
            this.set(new TextComponent(count.toString()));
        }

        @Override public void render(IElementRenderer renderer, @NotNull PoseStack poseStack, int mouseX, int mouseY,
                                     float partialTick) {
            if (this.valueSupplier.get() == 0) {
                return;
            }
            PoseStack viewStack = RenderSystem.getModelViewStack();
            viewStack.pushPose();
            float scale = 2f;
            viewStack.scale(scale, scale, scale);
            viewStack.translate(-getWorldSpatial().x() * (1 - 1/scale), -getWorldSpatial().y() * (1 - 1/scale), 0);
            RenderSystem.applyModelViewMatrix();

            super.render(renderer, poseStack, mouseX, mouseY, partialTick);
            viewStack.popPose();

        }
    }

    private static class ScaledFakeItemSlotElement <E extends ScaledFakeItemSlotElement<E>> extends FakeItemSlotElement<E> {
        private float scale;
        private long lastClicked = 0;
        public ScaledFakeItemSlotElement(ISpatial spatial, Supplier<ItemStack> itemStack, Supplier<Boolean> disabled, TextureAtlasRegion slotTexture, TextureAtlasRegion disabledSlotTexture, int width, int height, float scale) {
            super(Spatials.positionX((int) (spatial.x() - (scale * 9))).positionY((int) (spatial.y() - (scale * 9))), itemStack, disabled, slotTexture, disabledSlotTexture, width, height);
            this.scale = scale;
        }

        @Override public void render(IElementRenderer renderer, @NotNull PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
            float originalScale = scale;
            long msDiff = System.currentTimeMillis() - lastClicked;
            if (msDiff < 150) {
                scale *= 1 + msDiff * 0.001f;
            } else if (msDiff < 300) {
                scale *= 1 + (300 - msDiff) * 0.001f;
            }
            PoseStack viewStack = RenderSystem.getModelViewStack();
            viewStack.pushPose();
            viewStack.translate(- (scale - originalScale) * originalScale, - (scale - originalScale) * originalScale, 0);
            viewStack.scale(scale, scale, 1);
            viewStack.translate(-getWorldSpatial().x() * (1 - 1/scale), -getWorldSpatial().y() * (1 - 1/scale), 0);
            RenderSystem.applyModelViewMatrix();
            super.render(renderer, poseStack, mouseX, mouseY, partialTick);
            viewStack.popPose();
            scale = originalScale;
        }

        @Override public boolean mouseClicked(double mouseX, double mouseY, int buttonIndex) {
            if (this.isEnabled() && this.containsMouse(mouseX, mouseY) && buttonIndex == 0)
                lastClicked = System.currentTimeMillis();
            return super.mouseClicked(mouseX, mouseY, buttonIndex);
        }
    }
}