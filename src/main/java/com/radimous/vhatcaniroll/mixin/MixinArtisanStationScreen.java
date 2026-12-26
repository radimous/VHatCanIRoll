package com.radimous.vhatcaniroll.mixin;

import com.radimous.vhatcaniroll.logic.Sealer;
import iskallia.vault.client.gui.screen.block.artisan.ArtisanStationScreen;
import iskallia.vault.client.gui.screen.stats.StatListGroup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = ArtisanStationScreen.class, remap = false)
public class MixinArtisanStationScreen {
    @Shadow
    private List<StatListGroup> shownGroups;

    @Shadow
    private ItemStack shownGear;

    @Inject(method = "selectTab", at = @At(value = "INVOKE", target = "Liskallia/vault/client/gui/screen/canvas/CanvasClickTwice;disarm()V"))
    private void refreshPossible(CallbackInfo callbackInfo) {
        this.shownGroups = Sealer.groups(this.shownGear);
    }

    @ModifyArg(
            method = {"showChanges", "panelView"},
            at = @At(value = "INVOKE", target = "Liskallia/vault/client/gui/screen/stats/StatListChanges;between(Ljava/util/List;Ljava/util/List;JLiskallia/vault/client/gui/screen/stats/StatListChanges$Roller;Z)Liskallia/vault/client/gui/screen/stats/StatListChanges;"),
            index = 0,
            require = 0
    )
    private List<StatListGroup> skipSealAnimation(List<StatListGroup> before) {
        return before.stream().filter(g -> !"possible_seals".equals(g.key())).toList();
    }
}
