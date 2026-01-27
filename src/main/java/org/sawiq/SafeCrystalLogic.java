package org.sawiq;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SafeCrystalLogic {
    private SafeCrystalLogic() {
    }

    private static final int DEATH_PROTECTION_TICKS = 40;
    private static final double DEATH_PROTECTION_EXTRA_RADIUS = 2.5;

    private static final int RECENT_DROP_TICKS = 20;
    private static final double RECENT_DROP_EXTRA_RADIUS = 2.0;
    private static final double ITEM_SCAN_Y_EXTRA = 6.0;
    private static final double ITEM_SCAN_HORIZONTAL_EXTRA = 1.0;

    private static final Map<UUID, Boolean> lastAlive = new HashMap<>();
    private static final List<RecentDeath> recentDeaths = new ArrayList<>();

    private static final Map<UUID, Long> seenItemEntities = new HashMap<>();
    private static final List<RecentDrop> recentDrops = new ArrayList<>();

    private static World lastClientWorld = null;
    private static long clientTickCounter = 0;

    private static final class RecentDeath {
        final BlockPos pos;
        final long expiresAt;

        RecentDeath(BlockPos pos, long expiresAt) {
            this.pos = pos;
            this.expiresAt = expiresAt;
        }
    }

    private static final class RecentDrop {
        final BlockPos pos;
        final long expiresAt;

        RecentDrop(BlockPos pos, long expiresAt) {
            this.pos = pos;
            this.expiresAt = expiresAt;
        }
    }

    public static void clientTick(MinecraftClient client) {
        if (client == null || client.world == null) {
            return;
        }

        World world = client.world;
        if (world != lastClientWorld) {
            lastClientWorld = world;
            clientTickCounter = 0;
            lastAlive.clear();
            recentDeaths.clear();
            seenItemEntities.clear();
            recentDrops.clear();
        }

        long now = ++clientTickCounter;
        recentDeaths.removeIf(d -> d.expiresAt <= now);
        recentDrops.removeIf(d -> d.expiresAt <= now);
        seenItemEntities.entrySet().removeIf(e -> e.getValue() + RECENT_DROP_TICKS <= now);

        for (PlayerEntity p : world.getPlayers()) {
            if (p == null) {
                continue;
            }

            UUID id = p.getUuid();
            boolean aliveNow = p.isAlive();
            Boolean aliveBefore = lastAlive.put(id, aliveNow);

            if (aliveBefore != null && aliveBefore && !aliveNow) {
                BlockPos pos = p.getBlockPos();
                recentDeaths.add(new RecentDeath(pos, now + DEATH_PROTECTION_TICKS));
            }
        }

        SafeCrystalConfig config = SafeCrystalConfigManager.get();
        if (!config.enabled) {
            return;
        }

        int radius = Math.max(0, config.radius);
        if (radius <= 0 || client.player == null) {
            return;
        }

        Box scanBox = client.player.getBoundingBox().expand(radius + 32);
        List<ItemEntity> entities = world.getEntitiesByClass(ItemEntity.class, scanBox, e -> {
            Item item = e.getStack().getItem();
            return item != Items.AIR && config.isValuableItem(item);
        });

        for (ItemEntity e : entities) {
            UUID id = e.getUuid();
            if (seenItemEntities.containsKey(id)) {
                continue;
            }
            seenItemEntities.put(id, now);
            recentDrops.add(new RecentDrop(e.getBlockPos(), now + RECENT_DROP_TICKS));
        }
    }

    public static boolean shouldBlockCrystalPlacement(World world, BlockPos placementPos) {
        SafeCrystalConfig config = SafeCrystalConfigManager.get();
        if (!config.enabled) {
            return false;
        }

        int radius = Math.max(0, config.radius);
        if (radius <= 0) {
            return false;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.world != null && client.world == world) {
            long now = clientTickCounter;
            double r = radius + DEATH_PROTECTION_EXTRA_RADIUS;
            double r2 = r * r;
            for (RecentDeath d : recentDeaths) {
                if (d.expiresAt <= now) {
                    continue;
                }
                if (d.pos.getSquaredDistance(placementPos) <= r2) {
                    return true;
                }
            }

            double rDrop = radius + RECENT_DROP_EXTRA_RADIUS;
            double rDrop2 = rDrop * rDrop;
            for (RecentDrop d : recentDrops) {
                if (d.expiresAt <= now) {
                    continue;
                }
                if (d.pos.getSquaredDistance(placementPos) <= rDrop2) {
                    return true;
                }
            }
        }

        Box box = new Box(placementPos).expand(radius + ITEM_SCAN_HORIZONTAL_EXTRA, radius + ITEM_SCAN_Y_EXTRA, radius + ITEM_SCAN_HORIZONTAL_EXTRA);
        List<ItemEntity> items = world.getEntitiesByClass(ItemEntity.class, box, e -> {
            Item item = e.getStack().getItem();
            if (item == Items.AIR) {
                return false;
            }
            return config.isValuableItem(item);
        });
        return !items.isEmpty();
    }
}
