package su.nightexpress.excellentcrates.util;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import su.nightexpress.nightcore.config.FileConfig;
import su.nightexpress.nightcore.integration.item.AbstractIdentifiableProvider;
import su.nightexpress.nightcore.integration.item.AdaptedItem;
import su.nightexpress.nightcore.integration.item.ItemBridge;
import su.nightexpress.nightcore.integration.item.ItemBridgeProvider;
import su.nightexpress.nightcore.integration.item.ItemProvider;
import su.nightexpress.nightcore.integration.item.bukkit.BukkitItemProvider;
import su.nightexpress.nightcore.integration.item.data.ItemIdData;
import su.nightexpress.nightcore.integration.item.data.ItemSnbtData;
import su.nightexpress.nightcore.util.ItemTag;
import su.nightexpress.nightcore.util.Version;

import java.util.Optional;

public class ItemHelper {

    @NotNull
    public static AdaptedItem readOrPlaceholder(@NotNull FileConfig config, @NotNull String path) {
        return read(config, path).orElse(vanilla(CrateUtils.getQuestionStack()));
    }

    @NotNull
    public static Optional<AdaptedItem> read(@NotNull FileConfig config, @NotNull String path) {
        String oldType = config.getString(path + ".Type");
        if (oldType != null) {
            AdaptedItem adaptedItem = null;

            if (oldType.equalsIgnoreCase("vanilla")) {
                String itemTag = config.getString(path + ".ItemTag");
                if (itemTag != null) {
                    ItemTag tag = new ItemTag(itemTag, Version.MC_1_21.getDataVersion());
                    config.set(path + ".Tag", tag);
                    config.remove(path + ".ItemTag");
                }

                if (config.contains(path + ".Tag")) {
                    ItemTag tag = ItemTag.read(config, path + ".Tag");
                    adaptedItem = snbt(tag);
                    config.remove(path + ".Tag");
                }
            }
            else if (oldType.equalsIgnoreCase("custom")) {
                String handlerName = config.getString(path + ".Handler", "null");
                String itemId = config.getString(path + ".ItemId", "null");
                int amount = config.getInt(path + ".Amount");

                config.remove(path + ".Handler");
                config.remove(path + ".ItemId");
                config.remove(path + ".Amount");

                ItemProvider<?> provider = ItemBridge.get().getProvider(handlerName);
                if (provider instanceof AbstractIdentifiableProvider identifiableProvider) {
                    adaptedItem = AdaptedItem.of(identifiableProvider, new ItemIdData(itemId, amount));
                }
                else if (provider == null) {
                    // Provider plugin is not installed (yet): keep the data in the
                    // current nightcore format so it resolves once it is present.
                    config.set(path + ".provider", handlerName);
                    config.set(path + ".item_id", itemId);
                    config.set(path + ".amount", amount);
                }
            }

            config.remove(path + ".Type");

            if (adaptedItem != null) {
                config.set(path, adaptedItem);
            }
        }

        return config.getOptional(path, AdaptedItem.class);
    }

    @NotNull
    public static ItemStack toItemStack(@NotNull AdaptedItem item) {
        return Optional.ofNullable(item.createItem()).orElseGet(CrateUtils::getQuestionStack);
    }

    public static boolean isVanilla(@NotNull AdaptedItem item) {
        return ItemBridge.get().isNative(item.getProvider());
    }

    public static boolean isCustom(@NotNull AdaptedItem item) {
        return !isVanilla(item);
    }

    public static boolean isCustom(@NotNull ItemStack itemStack) {
        ItemBridgeProvider bridge = ItemBridge.get();
        return !bridge.isNative(bridge.getProvider(itemStack));
    }

    @NotNull
    public static AdaptedItem vanilla(@NotNull ItemStack itemStack) {
        return AdaptedItem.of(BukkitItemProvider.INSTANCE, new ItemSnbtData(ItemTag.of(itemStack), itemStack.getAmount()));
    }

    @NotNull
    private static AdaptedItem snbt(@NotNull ItemTag tag) {
        ItemStack itemStack = tag.getItemStack();
        int amount = itemStack == null ? 1 : itemStack.getAmount();
        return AdaptedItem.of(BukkitItemProvider.INSTANCE, new ItemSnbtData(tag, amount));
    }

    @NotNull
    public static AdaptedItem adapt(@NotNull ItemStack itemStack) {
        ItemBridgeProvider bridge = ItemBridge.get();
        return bridge.adapt(itemStack, bridge.getProvider(itemStack)).orElseGet(() -> vanilla(itemStack));
    }

    @NotNull
    public static AdaptedItem adapt(@NotNull ItemStack itemStack, boolean allowCustoms) {
        return allowCustoms ? adapt(itemStack) : vanilla(itemStack);
    }
}
