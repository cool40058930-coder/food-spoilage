package com.foodspoilage;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;

public class FoodSpoilageMod implements ModInitializer {
    public static final String MOD_ID = "foodspoilage";

    public static final ComponentType<Long> SPOIL_END_TICK = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "spoil_end_tick"),
            ComponentType.<Long>builder()
                    .codec(Codec.LONG)
                    .packetCodec(PacketCodecs.VAR_LONG)
                    .build()
    );

    @Override
    public void onInitialize() {
        ServerTickEvents.END_WORLD_TICK.register(this::onWorldTick);
    }

    private void onWorldTick(ServerWorld world) {
        long time = world.getTime();

        for (ServerPlayerEntity player : world.getPlayers()) {
            processInventory(player.getInventory(), time, false);
            processInventory(player.getEnderChestInventory(), time, false);
        }

        if (time % 2 == 0) {
            for (ServerPlayerEntity player : world.getPlayers()) {
                ChunkPos center = player.getChunkPos();
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        if (world.isChunkLoaded(center.x + dx, center.z + dz)) {
                            for (BlockEntity be : world.getWorldChunk(center.x + dx, center.z + dz).getBlockEntities().values()) {
                                if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity) {
                                    processInventory((Inventory) be, time, true);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void processInventory(Inventory inv, long currentTime, boolean isStorage) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty() || !isSpoilableFood(stack)) {
                continue;
            }

            Long endTick = stack.get(SPOIL_END_TICK);
            if (endTick == null) {
                long duration = getSpoilDurationTicks(stack.getItem());
                stack.set(SPOIL_END_TICK, currentTime + duration);
                inv.markDirty();
                continue;
            }

            if (isStorage) {
                endTick += 1L;
                stack.set(SPOIL_END_TICK, endTick);
                inv.markDirty();
            }

            if (currentTime >= endTick) {
                inv.setStack(i, new ItemStack(Items.ROTTEN_FLESH, stack.getCount()));
                inv.markDirty();
            }
        }
    }

    public static boolean isSpoilableFood(ItemStack stack) {
        if (!stack.contains(DataComponentTypes.FOOD)) {
            return false;
        }
        Item item = stack.getItem();
        return item != Items.DRIED_KELP
                && item != Items.ENCHANTED_GOLDEN_APPLE
                && item != Items.ROTTEN_FLESH
                && item != Items.HONEY_BOTTLE;
    }

    public static long getSpoilDurationTicks(Item item) {
        if (item == Items.COOKED_CHICKEN) {
            return 5 * 60 * 20L;
        }
        if (item == Items.BEEF || item == Items.PORKCHOP || item == Items.MUTTON
                || item == Items.CHICKEN || item == Items.RABBIT || item == Items.COD
                || item == Items.SALMON || item == Items.TROPICAL_FISH || item == Items.PUFFERFISH) {
            return 3 * 60 * 20L;
        }
        if (item == Items.GOLDEN_APPLE || item == Items.GOLDEN_CARROT) {
            return 10 * 60 * 20L;
        }
        if (item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP || item == Items.COOKED_MUTTON
                || item == Items.COOKED_RABBIT || item == Items.COOKED_COD || item == Items.COOKED_SALMON
                || item == Items.MUSHROOM_STEW || item == Items.RABBIT_STEW || item == Items.BEETROOT_SOUP
                || item == Items.SUSPICIOUS_STEW || item == Items.PUMPKIN_PIE) {
            return 7 * 60 * 20L;
        }
        return 5 * 60 * 20L;
    }
                  }
