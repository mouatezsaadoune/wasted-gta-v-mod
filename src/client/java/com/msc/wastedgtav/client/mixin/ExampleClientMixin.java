package com.msc.wastedgtav.client.mixin;

import com.msc.wastedgtav.client.WastedGtaVByMSCClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public class ExampleClientMixin {

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void hideRedDeathBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (WastedGtaVByMSCClient.isWastedActive) {
            ci.cancel();
        }
    }
}
