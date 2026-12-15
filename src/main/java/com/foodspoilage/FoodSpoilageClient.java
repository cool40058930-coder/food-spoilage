package com.foodspoilage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class FoodSpoilageClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!FoodSpoilageMod.isSpoilableFood(stack)) {
                return;
            }

            Long endTick = stack.get(FoodSpoilageMod.SPOIL_END_TICK);
            MinecraftClient client = MinecraftClient.getInstance();

            if (endTick == null || client.world == null) {
                long totalSeconds = FoodSpoilageMod.getSpoilDurationTicks(stack.getItem()) / 20L;
                lines.add(Text.literal("Испортится через: " + formatTime(totalSeconds)).formatted(Formatting.GREEN));
                return;
            }

            long remainingTicks = Math.max(0L, endTick - client.world.getTime());
            long remainingSeconds = remainingTicks / 20L;

            Formatting color = Formatting.GREEN;
            if (remainingSeconds <= 30) {
                color = Formatting.RED;
            } else if (remainingSeconds <= 90) {
                color = Formatting.YELLOW;
            }

            lines.add(Text.literal("Испортится через: " + formatTime(remainingSeconds)).formatted(color));
        });
    }

    private static String formatTime(long totalSeconds) {
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
}
