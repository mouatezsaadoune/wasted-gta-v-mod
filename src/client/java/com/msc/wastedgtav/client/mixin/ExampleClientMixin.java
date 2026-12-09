package com.msc.wastedgtav.client.mixin;

import com.msc.wastedgtav.client.WastedGtaVByMSCClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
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

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void renderOnlyButtonsWithoutOffset(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (WastedGtaVByMSCClient.isWastedActive) {
            long elapsed = System.currentTimeMillis() - WastedGtaVByMSCClient.deathStartTimeMs;

            if (elapsed < WastedGtaVByMSCClient.INTRO_DURATION_MS) {
                ci.cancel();
                return;
            }

            DeathScreen screen = (DeathScreen) (Object) this;
            for (var child : screen.children()) {
                if (child instanceof Renderable renderable) {
                    renderable.extractRenderState(graphics, mouseX, mouseY, delta);
                }
            }
            ci.cancel();
        }
    }
}
