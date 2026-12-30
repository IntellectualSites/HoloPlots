package com.plotsquared.holoplots;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.CaptionMap;
import com.plotsquared.core.configuration.caption.LocaleHolder;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.holoplots.config.Configuration;
import com.plotsquared.holoplots.provider.HologramProvider;
import com.plotsquared.holoplots.provider.HologramProviderResolver;
import io.papermc.lib.PaperLib;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DefaultHoloPlots implements HoloPlots {

    private static final String META_KEY_HOLOGRAM_UPDATE = "holoplots__pending_update";
    private static final boolean PAPER = PaperLib.isPaper();

    private final HoloPlotsPlugin plugin;
    private final HologramProvider provider;
    private List<String> captions;

    public DefaultHoloPlots(final HoloPlotsPlugin plugin, final HologramProviderResolver resolver) {
        this.plugin = plugin;
        this.provider = resolver.findProvider(this).orElseThrow(() -> new IllegalStateException(
                "Missing provider for spawning holograms. Check https://github.com/IntellectualSites/HoloPlots for more information"));
        //noinspection deprecation - paper deprecation, compatibility with spigot
        String requiredVersion = this.provider.validateVersion(Objects.requireNonNull(Bukkit.getPluginManager()
                .getPlugin(this.provider.getName())).getDescription().getVersion());
        if (requiredVersion != null) {
            throw new IllegalStateException(
                    this.provider.getName() + " " + requiredVersion + " is required for HoloPlots to work!" +
                            "Please update " + this.provider.getName() + " by checking out their download links at: " +
                            "https://github.com/IntellectualSites/HoloPlots"
            );
        }

    }

    @Override
    public @NonNull Logger logger() {
        return this.plugin.getLogger();
    }

    @Override
    public @NonNull HologramProvider provider() {
        return this.provider;
    }

    @Override
    public @NonNull List<@NonNull Component> translateLines(@NonNull final Plot plot, @Nullable final Caption username) throws
            NullPointerException {
        // Translate all translatable lines, or just store the raw config value
        if (this.captions == null) {
            this.captions = Configuration.LINES.stream().map(s -> {
                try {
                    return PlotSquared.get().getCaptionMap(TranslatableCaption.DEFAULT_NAMESPACE)
                            .getMessage(TranslatableCaption.of(s));
                } catch (CaptionMap.NoSuchCaptionException ignored) {
                }
                return s;
            }).toList();
        }

        List<Component> list = new ArrayList<>(Configuration.LINES.size());
        for (final String caption : this.captions) {
            list.add(MiniMessage.miniMessage().deserialize(
                    caption,
                    TagResolver.builder()
                            .tag("id", Tag.inserting(Component.text(plot.getId().toString())))
                            .tag("owner", (argumentQueue, context) -> {
                                if (username == null) {
                                    throw new NullPointerException("Expected owner replacement but received null username caption");
                                }
                                return Tag.inserting(MiniMessage
                                        .miniMessage()
                                        .deserialize(username.getComponent(LocaleHolder.console())));
                            })
                            .build()
            ));
        }
        return list;
    }

    @Override
    @SuppressWarnings("PatternValidation") // paper adds pattern annotations to method parameters for usernames...
    public @Nullable ItemStack createOwnerSkull(@NonNull final UUID ownerUuid, @Nullable final String username) {
        if (Objects.equals(ownerUuid, DBFunc.SERVER)) {
            return Configuration.SKULL_SERVER_OWNED_PARSED.itemStack();
        }
        if (Objects.equals(ownerUuid, DBFunc.EVERYONE)) {
            return Configuration.SKULL_EVERYONE_OWNED_PARSED.itemStack();
        }
        if (!Configuration.SPAWN_PLAYER_HEAD) {
            return null;
        }

        // TODO: replace with PS MinecraftVersion class
        int[] version = PlotSquared.platform().serverVersion();

        final ItemStack skull = new ItemStack(Material.PLAYER_HEAD);

        // if supported, let the client resolve the texture
        if (Configuration.USE_RESOLVABLE_PLAYER_PROFILES && PAPER &&
                (version[0] >= 26 || version[1] > 21 || (version[1] == 21 && version[2] >= 7))) {
            // A profile is only resolved if it contains either the name or the uuid. With both it's considered complete and the
            // default skin is shown. The name is preferred, as the uuid is unknown to Mojang on offline mode servers.
            // noinspection UnstableApiUsage - experimental but recommended by Paper team (and only way to do this),PatternValidation
            skull.setData(DataComponentTypes.PROFILE, username != null
                    ? ResolvableProfile.resolvableProfile().name(username)
                    : ResolvableProfile.resolvableProfile().uuid(ownerUuid));
            return skull;
        }

        final SkullMeta meta = (SkullMeta) skull.getItemMeta();
        final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(ownerUuid);
        // OfflinePlayer could be resolved from playercache and can easily be used for texture assigning
        if (offlinePlayer.hasPlayedBefore() && offlinePlayer.getName() != null) {
            meta.setOwningPlayer(offlinePlayer);
            skull.setItemMeta(meta);
            return skull;
        }

        if (username == null) {
            logger().severe("Attempted to create player head, but username required for fallback method is null");
            return null;
        }

        // create profile in offline mode exact (case-sensitive names) or ignoring username case sensitivity
        // noinspection deprecation - Paper has its own PlayerProfile, extending the Bukkit PlayerProfile
        PlayerProfile profile = Settings.UUID.OFFLINE && !Settings.UUID.FORCE_LOWERCASE ?
                Bukkit.createProfileExact(ownerUuid, username) :
                Bukkit.createProfile(ownerUuid, username);

        // noinspection deprecation - paper deprecation, should call Papers `setPlayerProfile` internally
        meta.setOwnerProfile(profile);
        skull.setItemMeta(meta);
        return skull;
    }

    @Override
    public void updatePlot(@NonNull final Plot plot) {
        // If the plot does have an owner, we can just remove the potential existing hologram
        if (plot.getOwner() == null || !plot.isBasePlot()) {
            this.provider().removeHologram(plot);
            return;
        }
        final PlotArea area = plot.getArea();
        // Single plots are entire worlds without a sign, so there is no place for a hologram
        if (area == null || area instanceof SinglePlotArea) {
            return;
        }
        final Location signLocation = area.getPlotManager().getSignLoc(plot);
        final World world = Bukkit.getWorld(area.getWorldName());
        if (world == null) {
            return;
        }
        final org.bukkit.Location hologramLocation = new org.bukkit.Location(
                world, signLocation.getX() + .5, signLocation.getY() + Configuration.OFFSET, signLocation.getZ() + .5
        );

        // Cancel potential pending update which is still loading metadata, as we want the newest change to have the highest
        // priority
        Object pending;
        if ((pending = plot.getMeta(META_KEY_HOLOGRAM_UPDATE)) != null && pending instanceof CompletableFuture<?> future) {
            future.cancel(true);
        }

        CompletableFuture<Void> future = PlotSquared.platform().playerManager().getUsernameCaption(plot.getOwner())
                .thenAcceptAsync(caption -> {
                    this.provider().createOrUpdateHologram(
                            hologramLocation, plot, this.translateLines(plot, caption),
                            this.createOwnerSkull(
                                    plot.getOwner(),
                                    // If the caption is an StaticCaption, it's definitely a username
                                    caption instanceof StaticCaption sc ? sc.getComponent(LocaleHolder.console()) : null
                            )
                    );
                    plot.deleteMeta(META_KEY_HOLOGRAM_UPDATE);
                }, TaskManager::runTask)
                .exceptionally(throwable -> {
                    this.logger().log(Level.SEVERE, "Failed to update hologram @ " + plot, throwable);
                    return null;
                });
        plot.setMeta(META_KEY_HOLOGRAM_UPDATE, future);
    }

}
