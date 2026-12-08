package com.msc.wastedgtav.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class WastedGtaVByMSCClient implements ClientModInitializer {

    private static final Identifier WASTED_SOUND_ID = Identifier.fromNamespaceAndPath("wasted-gta-v-by-msc", "wasted_sound");
    private static final SoundEvent WASTED_SOUND = SoundEvent.createVariableRangeEvent(WASTED_SOUND_ID);

    private boolean wasDead = false;
    private int deathTicks = 0;
    private CameraType previousCamera = CameraType.FIRST_PERSON;

    @Override
    public void onInitializeClient() {
        // 1. مراقبة موت اللاعب، تفعيل منظور الشخص الثالث، الصوت، والحركة البطيئة
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                wasDead = false;
                deathTicks = 0;
                return;
            }

            boolean isDead = client.player.isDeadOrDying() || client.player.getHealth() <= 0.0F;

            if (isDead && !wasDead) {
                wasDead = true;
                deathTicks = 0;
                previousCamera = client.options.getCameraType();

                // التحول تلقائياً إلى منظور الشخص الثالث الخلفي
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);

                // تشغيل صوت GTA V Wasted
                client.getSoundManager().play(SimpleSoundInstance.forUI(WASTED_SOUND, 1.0F));

                // تفعيل الحركة البطيئة (Slow Motion) في عالم الفردي
                if (client.getSingleplayerServer() != null) {
                    client.getSingleplayerServer().tickRateManager().setTickRate(5.0F);
                }
            } else if (!isDead && wasDead) {
                wasDead = false;
                deathTicks = 0;

                // إعادة الكاميرا والسرعة الطبيعية بعد الريسباون
                client.options.setCameraType(previousCamera);
                if (client.getSingleplayerServer() != null) {
                    client.getSingleplayerServer().tickRateManager().setTickRate(20.0F);
                }
            }

            if (wasDead) {
                deathTicks++;
                // تدوير الكاميرا ببطء حول اللاعب وهو يسقط
                client.player.setYRot(client.player.getYRot() + 0.6F);
            }
        });

        // 2. رسم شاشة Wasted وتأثير GTA V فوق الشاشة
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("wasted-gta-v-by-msc", "wasted_overlay"),
            (GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) -> {
                Minecraft client = Minecraft.getInstance();
                if (client.player == null || !wasDead) return;

                int width = graphics.guiWidth();
                int height = graphics.guiHeight();

                // تظليل الشاشة بالكامل بلون رمادي/أحمر داكن مثل GTA V
                graphics.fill(0, 0, width, height, 0x66181818);

                // شريط أسود شفاف في منتصف الشاشة
                int barHeight = 54;
                int barTop = (height / 2) - (barHeight / 2);
                graphics.fill(0, barTop, width, barTop + barHeight, 0xCC000000);

                // رسم كلمة WASTED باللون الأحمر العريض في المنتصف
                graphics.pose().pushMatrix();
                float scale = 3.5F;
                graphics.pose().scale(scale, scale);

                Component text = Component.literal("WASTED");
                int textWidth = client.font.width(text);
                int x = (int) ((width / (2.0F * scale)) - (textWidth / 2.0F));
                int y = (int) ((height / (2.0F * scale)) - (client.font.lineHeight / 2.0F));

                graphics.text(client.font, text, x, y, 0xFFE53935, true);
                graphics.pose().popMatrix();
            }
        );
    }
}
