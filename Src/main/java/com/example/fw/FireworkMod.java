package com.example.fw;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class FireworkMod implements ClientModInitializer {
    private static boolean enabled = false;
    private static boolean fakeSneak = false;
    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.fw.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.fw"));

        // R ile aç/kapat + sahte shift'i bırak
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.wasPressed()) {
                enabled = !enabled;
                if (mc.player != null)
                    mc.player.sendMessage(Text.literal("Fişek: " + (enabled ? "AÇIK" : "KAPALI")), true);
            }
            if (fakeSneak && mc.player != null) {
                fakeSneak = false;
                if (!mc.options.sneakKey.isPressed()) {
                    mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(
                        mc.player, ClientCommandC2SPacket.Mode.RELEASE_SHIFT_KEY));
                    mc.player.setSneaking(false);
                }
            }
        });

        // Sen bir bloğa sağ tıklayınca (mod açıksa) fişekle basar
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!enabled || !world.isClient || hand != Hand.MAIN_HAND) return ActionResult.PASS;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return ActionResult.PASS;

            int slot = -1;
            for (int i = 0; i < 9; i++) {
                if (player.getInventory().getStack(i).isOf(Items.FIREWORK_ROCKET)) { slot = i; break; }
            }
            if (slot == -1) return ActionResult.PASS;

            // Fişek slotuna geç (geri dönmez)
            if (player.getInventory().selectedSlot != slot) {
                player.getInventory().selectedSlot = slot;
                mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
            }

            // Sandık, kapı, tezgah gibi bloklar açılmasın diye bu tıklama için shift bas
            if (!mc.options.sneakKey.isPressed()) {
                mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(
                    mc.player, ClientCommandC2SPacket.Mode.PRESS_SHIFT_KEY));
                mc.player.setSneaking(true);
                fakeSneak = true;
            }
            return ActionResult.PASS; // normal sağ tık devam eder, elinde artık fişek var
        });
    }
}
