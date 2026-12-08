package com.msc.wastedgtav.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class WastedGtaVByMSCClient implements ClientModInitializer {

    private static final Identifier WASTED_SOUND_ID = Identifier.fromNamespaceAndPath("wasted-gta-v-by-msc", "wasted_sound");
    private static final SoundEvent WASTED_SOUND = SoundEvent.createVariableRangeEvent(WASTED_SOUND_ID);
    private static final Identifier DESATURATE_SHADER = Identifier.withDefaultNamespace("desaturate");

    public static boolean isWastedActive = false;
    public static long deathStartTimeMs = 0L;
    private CameraType previousCamera = CameraType.FIRST_PERSON;
    private boolean shaderApplied = false;

    @Override
    public void onInitializeClient() {
        // 1. مراقبة الموت، تفعيل الأبيض والأسود، الكاميرا، والحركة البطيئة
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                resetWastedState(client);
                return;
            }

            boolean isDead = client.player.isDeadOrDying() || client.player.getHealth() <= 0.0F;

            if (isDead && !isWastedActive) {
                isWastedActive = true;
                deathStartTimeMs = System.currentTimeMillis();
                previousCamera = client.options.getCameraType();

                // التحول لمنظور الشخص الثالث
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);

                // تشغيل صوت GTA V من البداية
                client.getSoundManager().play(SimpleSoundInstance.forUI(WASTED_SOUND, 1.0F));

                // تفعيل الحركة البطيئة (Slow Motion)
                if (client.getSingleplayerServer() != null) {
                    client.getSingleplayerServer().tickRateManager().setTickRate(5.0F);
                }

                // تفعيل فلتر الأبيض والأسود الحقيقي للعبة
                try {
                    client.gameRenderer.setPostEffect(DESATURATE_SHADER);
                    shaderApplied = true;
                } catch (Exception ignored) {}

            } else if (!isDead && isWastedActive) {
                resetWastedState(client);
            }

            if (isWastedActive) {
                // دوران الكاميرا السينمائي البطيء حول اللاعب
                client.player.setYRot(client.player.getYRot() + 0.5F);
            }
        });

        // 2. إخفاء شاشة You Died الحمراء الافتراضية أثناء عرض Wasted
        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof DeathScreen && isWastedActive) {
                // إخفاء الأزرار مؤقتاً في أول 3.5 ثانية لكي ترى سقوط الشخصية بوضوح
                ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                    long elapsed = System.currentTimeMillis() - deathStartTimeMs;
                    if (elapsed < 3500L) {
                        s.children().forEach(child -> {
                            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                                widget.visible = false;
                            }
                        });
                    } else {
                        s.children().forEach(child -> {
                            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                                widget.visible = true;
                            }
                        });
                    }
                });
            }
        });

        // 3. رسم تأثير Wasted متزامناً مع ضربة الصوت (تين!) عند الثانية 2.2
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("wasted-gta-v-by-msc", "wasted_overlay"),
            (GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) -> {
                Minecraft client = Minecraft.getInstance();
                if (client.player == null || !isWastedActive) return;

                long elapsed = System.currentTimeMillis() - deathStartTimeMs;
                int width = graphics.guiWidth();
                int height = graphics.guiHeight();

                // تظليل سينمائي خفيف في البداية
                graphics.fill(0, 0, width, height, 0x33000000);

                // انتظار 2200 ملي ثانية (2.2 ثانية) حتى تأتي ضربة الصوت (تين!)
                if (elapsed >= 2200L) {
                    // وميض أبيض خاطف جداً (120 ملي ثانية) لحظة ضربة الصوت مثل GTA V
                    if (elapsed <= 2320L) {
                        graphics.fill(0, 0, width, height, 0x55FFFFFF);
                    }

                    // الشريط الأسود الأفقي في منتصف الشاشة
                    int barHeight = 58;
                    int barTop = (height / 2) - (barHeight / 2);
                    graphics.fill(0, barTop, width, barTop + barHeight, 0xCC000000);

                    // رسم كلمة WASTED بتصميم GTA V (حدود سوداء سميكة + لون أحمر ساطع)
                    graphics.pose().pushMatrix();
                    float scale = 4.2F;
                    graphics.pose().scale(scale, scale);

                    Component text = Component.literal("WASTED").withStyle(style -> style.withBold(true));
                    int textWidth = client.font.width(text);
                    int x = (int) ((width / (2.0F * scale)) - (textWidth / 2.0F));
                    int y = (int) ((height / (2.0F * scale)) - (client.font.lineHeight / 2.0F));

                    // رسم إطار أسود سميك حول الحروف (Outline) لتطابق شعار GTA V
                    int black = 0xFF000000;
                    graphics.text(client.font, text, x - 1, y, black, false);
                    graphics.text(client.font, text, x + 1, y, black, false);
                    graphics.text(client.font, text, x, y - 1, black, false);
                    graphics.text(client.font, text, x, y + 1, black, false);

                    // النص الأحمر الأصلي لـ GTA V في المنتصف
                    graphics.text(client.font, text, x, y, 0xFFE63935, false);
                    graphics.pose().popMatrix();
                }
            }
        );
    }

    private void resetWastedState(Minecraft client) {
        if (isWastedActive) {
            isWastedActive = false;
            deathStartTimeMs = 0L;
            client.options.setCameraType(previousCamera);
            if (client.getSingleplayerServer() != null) {
                client.getSingleplayerServer().tickRateManager().setTickRate(20.0F);
            }
            if (shaderApplied) {
                try {
                    client.gameRenderer.clearPostEffect();
                } catch (Exception ignored) {}
                shaderApplied = false;
            }
        }
    }
}
