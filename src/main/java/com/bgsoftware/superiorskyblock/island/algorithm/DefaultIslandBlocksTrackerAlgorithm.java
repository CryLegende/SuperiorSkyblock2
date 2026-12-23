package com.bgsoftware.superiorskyblock.island.algorithm;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandBlocksTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.core.ServerVersion;
import com.bgsoftware.superiorskyblock.core.key.BaseKey;
import com.bgsoftware.superiorskyblock.core.key.KeyIndicator;
import com.bgsoftware.superiorskyblock.core.key.map.KeyMaps;
import com.bgsoftware.superiorskyblock.core.key.MaterialKeySource;
import com.bgsoftware.superiorskyblock.core.key.types.MaterialKey;
import com.bgsoftware.superiorskyblock.core.logging.Debug;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.values.BlockValue;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.google.common.base.Preconditions;

import java.math.BigInteger;
import java.util.Collections;
import java.util.Map;

public class DefaultIslandBlocksTrackerAlgorithm implements IslandBlocksTrackerAlgorithm {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private final KeyMap<BigInteger> blockCounts = KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL);

    private final Island island;
    private volatile boolean loadingDataMode = false;

    public DefaultIslandBlocksTrackerAlgorithm(Island island) {
        this.island = island;
    }

    @Override
    public boolean trackBlock(Key key, BigInteger amount) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        if (amount.compareTo(BigInteger.ZERO) == 0)
            return false;

        if (!ServerVersion.isLegacy() && key instanceof MaterialKey &&
                ((MaterialKey) key).getMaterialKeySource() == MaterialKeySource.ITEM)
            key = ((MaterialKey) key).toGlobalKey();

        BlockValue blockValue = plugin.getBlockValues().getBlockValue(key);
        boolean increaseAmount = blockValue != BlockValue.ZERO;

        boolean hasBlockLimit = island.getBlockLimit(key) != IslandUpgradeConstants.NO_LIMIT_VALUE;
        boolean valuesMenu = plugin.getBlockValues().isValuesMenu(key);

        if (increaseAmount || hasBlockLimit || valuesMenu) {
            Log.debug(Debug.BLOCK_PLACE, island.getOwner().getName(), key, amount);

            addCounts(key, amount);

            return true;
        }

        return false;
    }

    @Override
    public boolean untrackBlock(Key key, BigInteger amount) {
        return untrackCountedBlocks(key, amount) != null;
    }

    /**
     * Same as {@link #untrackBlock(Key, BigInteger)}, but tells how many of these blocks were counted.
     * Blocks may be broken without ever being counted: a fluid that reaches the bottom of the world flows into the
     * void air below it, a fire burns out, a block was set without any event. These must not lower the island level.
     *
     * @return The amount of blocks that left the counts, or null if the block has no value nor limit.
     */
    @Nullable
    public BigInteger untrackCountedBlocks(Key key, BigInteger amount) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        if (amount.compareTo(BigInteger.ZERO) == 0)
            return null;

        if (!ServerVersion.isLegacy() && key instanceof MaterialKey &&
                ((MaterialKey) key).getMaterialKeySource() == MaterialKeySource.ITEM)
            key = ((MaterialKey) key).toGlobalKey();

        BlockValue blockValue = plugin.getBlockValues().getBlockValue(key);

        boolean decreaseAmount = blockValue != BlockValue.ZERO;

        boolean hasBlockLimit = island.getBlockLimit(key) != IslandUpgradeConstants.NO_LIMIT_VALUE;
        boolean valuesMenu = plugin.getBlockValues().isValuesMenu(key);

        if (decreaseAmount || hasBlockLimit || valuesMenu) {
            Log.debug(Debug.BLOCK_BREAK, island.getOwner().getName(), key, amount);

            Key valueKey = plugin.getBlockValues().getBlockKey(key);
            BigInteger removedAmount = removeCounts(valueKey, amount);

            if (loadingDataMode)
                return removedAmount;

            Key limitKey = island.getBlockLimitKey(valueKey);
            Key globalKey = ((BaseKey<?>) valueKey).toGlobalKey();
            boolean limitCount = false;

            if (!limitKey.equals(valueKey)) {
                removeCounts(limitKey, amount);
                limitCount = true;
            }

            if (!globalKey.equals(valueKey) && (!limitCount || !globalKey.equals(limitKey))) {
                blockValue = plugin.getBlockValues().getBlockValue(globalKey);
                if (blockValue != BlockValue.ZERO)
                    removeCounts(globalKey, amount);
            }

            return removedAmount;
        }

        return null;
    }

    @Override
    public BigInteger getBlockCount(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return blockCounts.getOrDefault(key, BigInteger.ZERO);
    }

    @Override
    public BigInteger getExactBlockCount(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return blockCounts.getRaw(key, BigInteger.ZERO);
    }

    @Override
    public Map<Key, BigInteger> getBlockCounts() {
        return Collections.unmodifiableMap(this.blockCounts);
    }

    @Override
    public synchronized void clearBlockCounts() {
        this.blockCounts.clear();
    }

    @Override
    public void setLoadingDataMode(boolean loadingDataMode) {
        this.loadingDataMode = loadingDataMode;
    }

    private void addCounts(Key key, BigInteger amount) {
        Key valueKey = plugin.getBlockValues().getBlockKey(key);

        Log.debug(Debug.BLOCK_COUNT_INCREASE, island.getOwner().getName(), key, amount);

        increaseCount(valueKey, amount);

        if (loadingDataMode)
            return;

        Key limitKey = island.getBlockLimitKey(valueKey);
        Key globalKey = ((BaseKey<?>) valueKey).toGlobalKey();
        boolean limitCount = false;

        if (!limitKey.equals(valueKey)) {
            Log.debugResult(Debug.BLOCK_COUNT_INCREASE, "Limit Key", limitKey);
            increaseCount(limitKey, amount);
            limitCount = true;
        }

        if (!globalKey.equals(valueKey) && (!limitCount || !globalKey.equals(limitKey))) {
            BlockValue blockValue = plugin.getBlockValues().getBlockValue(globalKey);
            if (blockValue != BlockValue.ZERO) {
                Log.debugResult(Debug.BLOCK_COUNT_INCREASE, "Global Key", globalKey);
                increaseCount(globalKey, amount);
            }
        }
    }

    // The blocks of one island change on several region threads at once (two players far apart on a big island, block
    // changes reported from region threads): each count is read and written in one step, under this island's lock.
    private synchronized void increaseCount(Key key, BigInteger amount) {
        BigInteger currentAmount = blockCounts.getRaw(key, BigInteger.ZERO);
        blockCounts.put(key, currentAmount.add(amount));
    }

    // Returns the amount that was really removed: a count never goes below zero.
    private synchronized BigInteger removeCounts(Key key, BigInteger amount) {
        Log.debug(Debug.BLOCK_COUNT_DECREASE, island.getOwner().getName(), key, amount);
        BigInteger currentAmount = blockCounts.getRaw(key, BigInteger.ZERO);
        if (currentAmount.compareTo(amount) <= 0) {
            blockCounts.remove(key);
            return currentAmount;
        }

        blockCounts.put(key, currentAmount.subtract(amount));
        return amount;
    }

}
