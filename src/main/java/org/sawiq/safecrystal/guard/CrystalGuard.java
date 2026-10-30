package org.sawiq.safecrystal.guard;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.sawiq.safecrystal.compat.ItemIds;
import org.sawiq.safecrystal.config.SafeCrystalConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Decides whether a crystal at some position could destroy valuables. Besides item entities
 * that are already visible, it remembers two short-lived hazards the client sees before the
 * loot itself: a player who just died (their drops arrive a few ticks later) and valuables
 * that just appeared and may still be flying.
 */
public final class CrystalGuard {
    private static final int DEATH_MEMORY_TICKS = 40;
    private static final double DEATH_EXTRA_RADIUS = 2.5;
    private static final int DROP_MEMORY_TICKS = 20;
    private static final double DROP_EXTRA_RADIUS = 2.0;
    private static final double SCAN_EXTRA_HORIZONTAL = 1.0;
    /** Explosions reach further up than the crystal's own block; loot on a ledge still burns. */
    private static final double SCAN_EXTRA_VERTICAL = 6.0;
    /** How far around the player new drops are tracked, beyond the protection radius. */
    private static final double TRACKING_MARGIN = 32.0;

    private record Hazard(BlockPos pos, long expiresAtTick, double extraRadius) {
    }

    private final Map<UUID, Boolean> aliveLastTick = new HashMap<>();
    private final Set<UUID> seenDrops = new HashSet<>();
    private final List<Hazard> hazards = new ArrayList<>();
    private Set<Item> valuables = Set.of();
    private Level trackedLevel;
    private long tick;

    public void updateValuables(SafeCrystalConfig config) {
        Set<Item> resolved = new HashSet<>();
        for (String id : config.valuableItemIds) {
            ItemIds.item(id).ifPresent(resolved::add);
        }
        valuables = Set.copyOf(resolved);
    }

    public void tick(Minecraft client, SafeCrystalConfig config) {
        Level level = client.level;
        if (level == null) {
            return;
        }
        if (level != trackedLevel) {
            trackedLevel = level;
            aliveLastTick.clear();
            seenDrops.clear();
            hazards.clear();
        }

        tick++;
        hazards.removeIf(hazard -> hazard.expiresAtTick() <= tick);
        rememberDeaths(level);

        if (config.enabled && config.radius > 0 && client.player != null) {
            rememberNewDrops(level, client.player.getBoundingBox().inflate(config.radius + TRACKING_MARGIN));
        }
    }

    public boolean isDangerous(Level level, BlockPos crystalPos, SafeCrystalConfig config) {
        if (!config.enabled || config.radius <= 0) {
            return false;
        }

        if (level == trackedLevel) {
            for (Hazard hazard : hazards) {
                double reach = config.radius + hazard.extraRadius();
                if (hazard.pos().distSqr(crystalPos) <= reach * reach) {
                    return true;
                }
            }
        }

        AABB area = new AABB(crystalPos).inflate(
                config.radius + SCAN_EXTRA_HORIZONTAL,
                config.radius + SCAN_EXTRA_VERTICAL,
                config.radius + SCAN_EXTRA_HORIZONTAL);
        return !level.getEntitiesOfClass(ItemEntity.class, area, this::isValuable).isEmpty();
    }

    private void rememberDeaths(Level level) {
        Set<UUID> present = new HashSet<>();
        for (Player player : level.players()) {
            UUID id = player.getUUID();
            present.add(id);
            boolean alive = player.isAlive();
            Boolean wasAlive = aliveLastTick.put(id, alive);
            if (Boolean.TRUE.equals(wasAlive) && !alive) {
                hazards.add(new Hazard(player.blockPosition(), tick + DEATH_MEMORY_TICKS, DEATH_EXTRA_RADIUS));
            }
        }
        aliveLastTick.keySet().retainAll(present);
    }

    private void rememberNewDrops(Level level, AABB area) {
        Set<UUID> present = new HashSet<>();
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, area, this::isValuable)) {
            present.add(drop.getUUID());
            if (seenDrops.add(drop.getUUID())) {
                hazards.add(new Hazard(drop.blockPosition(), tick + DROP_MEMORY_TICKS, DROP_EXTRA_RADIUS));
            }
        }
        seenDrops.retainAll(present);
    }

    private boolean isValuable(ItemEntity entity) {
        return valuables.contains(entity.getItem().getItem());
    }
}
