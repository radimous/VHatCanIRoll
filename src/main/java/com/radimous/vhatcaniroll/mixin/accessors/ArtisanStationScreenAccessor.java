package com.radimous.vhatcaniroll.mixin.accessors;

import iskallia.vault.client.gui.screen.block.artisan.ArtisanStationScreen;
import iskallia.vault.container.ArtisanTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ArtisanStationScreen.class, remap = false)
public interface ArtisanStationScreenAccessor {
    @Accessor
    ArtisanTab getTab();
}
