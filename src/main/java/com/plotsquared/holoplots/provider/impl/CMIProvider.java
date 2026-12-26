package com.plotsquared.holoplots.provider.impl;

import com.Zrips.CMI.CMI;
import com.Zrips.CMI.Modules.Holograms.CMIHologram;
import com.Zrips.CMI.Modules.ModuleHandling.CMIModule;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.holoplots.provider.HologramProvider;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

/**
 * Uses the hologram module of CMI. Holograms there only consist of strings, so the skull is converted to an icon line.
 */
public class CMIProvider implements HologramProvider {

    public static final String PLUGIN_NAME = "CMI";
    private static final String HOLOGRAM_NAME_FORMAT = "HoloPlots__%s_%s_%s";
    private static final String SKULL_LINE_PREFIX = "ICON:head:";
    private static final String TEXTURE_JSON_FORMAT = "{\"textures\":{\"SKIN\":{\"url\":\"%s\"}}}";

    // The hologram API was reworked between 9.7.14.3 and 9.8.6.4
    private static final int[] MINIMUM_VERSION = {9, 8, 6, 4};

    /**
     * Must only be called if CMI is enabled.
     *
     * @return {@code true} if the hologram module of CMI is enabled, as all modules can be disabled individually
     */
    public static boolean isHologramModuleEnabled() {
        return CMIModule.holograms.isEnabled();
    }

    @Override
    public void createHologram(
            final Location location,
            final Plot plot,
            final List<Component> lines,
            @Nullable final ItemStack skull
    ) throws IllegalArgumentException {
        final CMIHologram hologram = new CMIHologram(formatHologramName(plot), location);
        // HoloPlots spawns the holograms on its own, they must not end up in the storage of CMI
        hologram.getSettings().setSaveToFile(false);
        hologram.getPages().setLines(serializeLines(lines, skull));
        hologram.show();
    }

    @Override
    public boolean updateHologram(final Plot plot, final List<Component> lines, @Nullable final ItemStack skull) {
        final CMIHologram hologram = findHologram(plot);
        if (hologram == null) {
            return false;
        }
        hologram.getPages().setLines(serializeLines(lines, skull));
        hologram.update();
        return true;
    }

    @Override
    public boolean removeHologram(final Plot plot) {
        final CMIHologram hologram = findHologram(plot);
        if (hologram == null) {
            return false;
        }
        hologram.remove();
        return true;
    }

    @Override
    public String getName() {
        return PLUGIN_NAME;
    }

    @Override
    public @Nullable String validateVersion(final String version) {
        final String requiredVersion = ">=9.8.6.4";
        final String[] segments = version.split("\\.");
        try {
            for (int i = 0; i < MINIMUM_VERSION.length; i++) {
                final int segment = i < segments.length ? Integer.parseInt(segments[i]) : 0;
                if (segment != MINIMUM_VERSION[i]) {
                    return segment > MINIMUM_VERSION[i] ? null : requiredVersion;
                }
            }
            return null;
        } catch (NumberFormatException ignored) {
            return requiredVersion;
        }
    }

    private static List<String> serializeLines(final List<Component> lines, @Nullable final ItemStack skull) {
        final List<String> serialized = new ArrayList<>(lines.size() + 1);
        final String skullLine = serializeSkull(skull);
        if (skullLine != null) {
            serialized.add(skullLine);
        }
        for (final Component line : lines) {
            serialized.add(LEGACY_COMPONENT_SERIALIZER.serialize(line));
        }
        return serialized;
    }

    /**
     * Converts the skull to an icon line, which accepts either a Base64 texture value or a player name.
     *
     * @return the line or {@code null}, if there is no skull or its owner can't be expressed as an icon line
     */
    @SuppressWarnings("deprecation") // Paper deprecation, compatibility with Spigot
    private static @Nullable String serializeSkull(@Nullable final ItemStack skull) {
        if (skull == null || !(skull.getItemMeta() instanceof SkullMeta meta)) {
            return null;
        }
        final PlayerProfile profile = meta.getOwnerProfile();
        if (profile == null) {
            return null;
        }
        final URL skin = profile.getTextures().getSkin();
        if (skin != null) {
            return SKULL_LINE_PREFIX + Base64.getEncoder().encodeToString(
                    TEXTURE_JSON_FORMAT.formatted(skin).getBytes(StandardCharsets.UTF_8)
            );
        }
        String name = profile.getName();
        if ((name == null || name.isEmpty()) && profile.getUniqueId() != null) {
            name = Bukkit.getOfflinePlayer(profile.getUniqueId()).getName();
        }
        return name == null || name.isEmpty() ? null : SKULL_LINE_PREFIX + name;
    }

    private static @Nullable CMIHologram findHologram(final Plot plot) {
        return CMI.getInstance().getHologramManager().getByName(formatHologramName(plot));
    }

    private static String formatHologramName(final Plot plot) {
        return HOLOGRAM_NAME_FORMAT.formatted(
                Objects.requireNonNull(plot.getArea(), "PlotArea is null").getWorldName(),
                plot.getArea().getId(),
                plot.getId().toDashSeparatedString()
        );
    }

}
