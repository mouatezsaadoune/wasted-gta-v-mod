package com.msc.wastedgtav.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.lang.reflect.Method;

public class WastedGtaVByMSCClient implements ClientModInitializer {

    private static final Identifier WASTED_SOUND_ID = Identifier.fromNamespaceAndPath("wasted-gta-v-by-msc", "wasted_sound");
    private static final SoundEvent WASTED_SOUND = SoundEvent.createVariableRangeEvent(WASTED_SOUND_ID);
    private static final Identifier DESATURATE_SHADER = Identifier.withDefaultNamespace("desaturate");

    public static final long INTRO_DURATION_MS = 4500L;

    public static boolean isWastedActive = false;
    public static boolean isDeathScreenOpen = false;
    public static long deathStartTimeMs = 0L;
    private CameraType previousCamera = CameraType.FIRST_PERSON;
    private boolean shaderApplied = false;

    @Override
    public void onInitializeClient() {
        // 1. مراقبة الموت، تفعيل فلتر الأبيض والأسود، الكاميرا، الصوت، والحركة البطيئة
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                resetWastedState(client);
                return;
            }

            boolean isDead = client.player.isDeadOrDying() || client.player.getHealth() <= 0.0F;

            if (isDead && !isWastedActive) {
                isWastedActive = true;
                isDeathScreenOpen = false;
                deathStartTimeMs = System.currentTimeMillis();
                previousCamera = client.options.getCameraType();

                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                client.getSoundManager().play(SimpleSoundInstance.forUI(WASTED_SOUND, 1.0F));

                if (client.getSingleplayerServer() != null) {
                    client.getSingleplayerServer().tickRateManager().setTickRate(5.0F);
                }

                // تفعيل فلتر الأبيض والأسود تلقائياً (Desaturate Shader)
                applyDesaturateShader(client, true);

            } else if (!isDead && isWastedActive) {
                resetWastedState(client);
            }

            if (isWastedActive) {
                client.player.setYRot(client.player.getYRot() + 0.5F);
            }
        });

        // 2. إنزال أزرار الريسباون للأسفل وإبقاؤها مخفية حتى ينتهي الإنترو، مع بقاء WASTED في المنتصف
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof DeathScreen && isWastedActive) {
                isDeathScreenOpen = true;
                int buttonIndex = 0;
                for (var child : screen.children()) {
                    if (child instanceof AbstractWidget widget) {
                        widget.setY(scaledHeight - 12 + (buttonIndex * 24));
                        widget.visible = false;
                        widget.active = false;
                        buttonIndex++;
                    }
                }

                ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                    long elapsed = System.currentTimeMillis() - deathStartTimeMs;
                    boolean introFinished = elapsed >= INTRO_DURATION_MS;

                    s.children().forEach(child -> {
                        if (child instanceof AbstractWidget widget) {
                            widget.visible = introFinished;
                            widget.active = introFinished;
                        }
                    });

                    renderWastedOverlay(client, graphics, elapsed);
                });
            }
        });

        // 3. رسم التأثير في الـ HUD قبل ظهور شاشة DeathScreen
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("wasted-gta-v-by-msc", "wasted_overlay"),
            (GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) -> {
                Minecraft client = Minecraft.getInstance();
                if (client.player == null || !isWastedActive || isDeathScreenOpen) return;

                long elapsed = System.currentTimeMillis() - deathStartTimeMs;
                renderWastedOverlay(client, graphics, elapsed);
            }
        );
    }

    private void applyDesaturateShader(Minecraft client, boolean enable) {
        try {
            if (enable) {
                for (Method m : GameRenderer.class.getDeclaredMethods()) {
                    if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == Identifier.class) {
                        m.setAccessible(true);
                        m.invoke(client.gameRenderer, DESATURATE_SHADER);
                        shaderApplied = true;
                        break;
                    }
                }
            } else if (shaderApplied) {
                for (Method m : GameRenderer.class.getDeclaredMethods()) {
                    if (m.getParameterCount() == 0 && (m.getName().contains("clear") || m.getName().contains("shutdown") || m.getName().contains("Effect"))) {
                        m.setAccessible(true);
                        m.invoke(client.gameRenderer);
                    }
                }
                shaderApplied = false;
            }
        } catch (Exception ignored) {}
    }

    private void renderWastedOverlay(Minecraft client, GuiGraphicsExtractor graphics, long elapsed) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        // تظليل سينمائي عالي التباين
        graphics.fill(0, 0, width, height, 0x55101010);

        // عند ضربة الصوت (تين!) عند الثانية 2.2، تظهر لافتة WASTED وتبقى حتى الريسباون
        if (elapsed >= 2200L) {
            if (elapsed <= 2320L) {
                graphics.fill(0, 0, width, height, 0x88FFFFFF);
            }

            int barHeight = 62;
            int barTop = (height / 2) - (barHeight / 2);
            graphics.fill(0, barTop, width, barTop + barHeight, 0xDD000000);

            graphics.pose().pushMatrix();
            float scale = 4.5F;
            graphics.pose().scale(scale, scale);

            Component text = Component.literal("WASTED").withStyle(style -> style.withBold(true));
            int textWidth = client.font.width(text);
            int x = (int) ((width / (2.0F * scale)) - (textWidth / 2.0F));
            int y = (int) ((height / (2.0F * scale)) - (client.font.lineHeight / 2.0F));

            int black = 0xFF000000;
            graphics.text(client.font, text, x - 1, y, black, false);
            graphics.text(client.font, text, x + 1, y, black, false);
            graphics.text(client.font, text, x, y - 1, black, false);
            graphics.text(client.font, text, x, y + 1, black, false);

            graphics.text(client.font, text, x, y, 0xFFE63935, false);
            graphics.pose().popMatrix();
        }
    }

    private void resetWastedState(Minecraft client) {
        if (isWastedActive) {
            isWastedActive = false;
            isDeathScreenOpen = false;
            deathStartTimeMs = 0L;
            client.options.setCameraType(previousCamera);
            if (client.getSingleplayerServer() != null) {
                client.getSingleplayerServer().tickRateManager().setTickRate(20.0F);
            }
            applyDesaturateShader(client, false);
        }
    }
}
