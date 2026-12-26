package com.radimous.vhatcaniroll.mixin;

import iskallia.vault.client.gui.screen.stats.StatListGroup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

import static com.radimous.vhatcaniroll.logic.Sealer.getSeals;
import static com.radimous.vhatcaniroll.logic.Sealer.inSealerTab;

@Mixin(targets = "iskallia.vault.client.gui.screen.block.artisan.ArtisanGearRows", remap = false)
public class MixinArtisanGearRows {
    @Inject(method = "possibleAffixesGroup", at = @At("HEAD"), require = 0, cancellable = true)
    private static void showSeals(ItemStack gear, int itemLevel, CallbackInfoReturnable<Optional<StatListGroup>> cir){
        if (!inSealerTab()) return;
        cir.setReturnValue(getSeals(gear));
    }
}
