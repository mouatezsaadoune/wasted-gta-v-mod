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

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void customizeDeathScreenLayout(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (WastedGtaVByMSCClient.isWastedActive) {
            long elapsed = System.currentTimeMillis() - WastedGtaVByMSCClient.deathStartTimeMs;

            if (elapsed < WastedGtaVByMSCClient.INTRO_DURATION_MS) {
                ci.cancel();
                return;
            }

            // رفع نصوص You Died بنسبة 15% من ارتفاع الشاشة لكي لا تلمس لافتة Wasted في أي حجم شاشة
            float shiftUp = graphics.guiHeight() * 0.15F;
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, -shiftUp);
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void restoreDeathScreenMatrix(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (WastedGtaVByMSCClient.isWastedActive) {
            long elapsed = System.currentTimeMillis() - WastedGtaVByMSCClient.deathStartTimeMs;
            if (elapsed >= WastedGtaVByMSCClient.INTRO_DURATION_MS) {
                graphics.pose().popMatrix();
            }
        }
    }
}
