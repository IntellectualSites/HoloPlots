package com.plotsquared.holoplots.provider.impl;

import com.plotsquared.core.plot.Plot;
import com.plotsquared.holoplots.provider.HologramProvider;
import de.oliver.fancyholograms.api.FancyHologramsPlugin;
import de.oliver.fancyholograms.api.HologramManager;
import de.oliver.fancyholograms.api.data.HologramData;
import de.oliver.fancyholograms.api.data.ItemHologramData;
import de.oliver.fancyholograms.api.data.TextHologramData;
import de.oliver.fancyholograms.api.hologram.Hologram;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Objects;

/**
 * Uses the v2 API of FancyHolograms. A hologram there is either a text or an item, so the skull is a second hologram, which
 * floats above the text.
 * <p>
 * This class must stay loadable without the v2 API, so that {@link #validateVersion(String)} can reject FancyHolograms 3.x with a
 * readable message. Passing a subclass of {@link HologramData} to the API directly would break that.
 */
public class FancyHologramsProvider implements HologramProvider {

    public static final String PLUGIN_NAME = "FancyHolograms";
    private static final String HOLOGRAM_NAME_FORMAT = "HoloPlots__%s_%s_%s";
    private static final String SKULL_NAME_SUFFIX = "__skull";

    // FancyHolograms joins all lines before parsing them, strict mode closes every tag so that no style leaks into the next line
    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().strict(true).build();

    // Height of a line in a text display
    private static final double LINE_HEIGHT = 0.25;
    // A skull is rendered in the half block below the origin of its item display, the remainder is the gap to the text
    private static final double SKULL_OFFSET = 0.75;

    @Override
    public void createHologram(
            final Location location,
            final Plot plot,
            final List<Component> lines,
            @Nullable final ItemStack skull
    ) throws IllegalArgumentException {
        // Text displays grow upwards, but the passed location is the top of the text
        final Location textLocation = location.clone().subtract(0, lines.size() * LINE_HEIGHT, 0);
        final HologramData data = new TextHologramData(formatHologramName(plot), textLocation)
                .setText(serializeLines(lines))
                // HoloPlots spawns the holograms on its own, they must not end up in the storage of FancyHolograms
                .setPersistent(false);

        final HologramManager manager = manager();
        manager.addHologram(manager.create(data));
        updateSkull(plot, textLocation, lines.size(), skull);
    }

    @Override
    public boolean updateHologram(final Plot plot, final List<Component> lines, @Nullable final ItemStack skull) {
        final Hologram hologram = manager().getHologram(formatHologramName(plot)).orElse(null);
        if (hologram == null || !(hologram.getData() instanceof TextHologramData data)) {
            return false;
        }
        // The lines are configured globally, so their amount and thereby the location of the text never changes
        final List<String> text = serializeLines(lines);
        if (!text.equals(data.getText())) {
            data.setText(text);
            hologram.queueUpdate();
        }
        updateSkull(plot, data.getLocation(), lines.size(), skull);
        return true;
    }

    @Override
    public boolean removeHologram(final Plot plot) {
        final String name = formatHologramName(plot);
        removeHologram(name + SKULL_NAME_SUFFIX);
        return removeHologram(name);
    }

    @Override
    public String getName() {
        return PLUGIN_NAME;
    }

    @Override
    public @Nullable String validateVersion(final String version) {
        final String requiredVersion = "2.x (2.2.0 or newer)";
        final String[] segments = version.split("\\.");
        if (segments.length < 2) {
            return requiredVersion;
        }
        try {
            // The API was reworked in 2.2.0 and moved to another package in 3.x
            return Integer.parseInt(segments[0]) == 2 && Integer.parseInt(segments[1]) >= 2 ? null : requiredVersion;
        } catch (NumberFormatException ignored) {
            return requiredVersion;
        }
    }

    /**
     * Creates, updates or removes the skull of a plot, depending on whether it exists and should exist.
     *
     * @param textLocation The location of the text hologram
     * @param lineCount    The amount of lines, above which the skull floats
     */
    private void updateSkull(final Plot plot, final Location textLocation, final int lineCount, @Nullable final ItemStack skull) {
        final String name = formatHologramName(plot) + SKULL_NAME_SUFFIX;
        if (skull == null) {
            removeHologram(name);
            return;
        }
        final HologramManager manager = manager();
        final Hologram hologram = manager.getHologram(name).orElse(null);
        if (hologram != null && hologram.getData() instanceof ItemHologramData data) {
            if (!skull.equals(data.getItemStack())) {
                data.setItemStack(skull.clone());
                hologram.queueUpdate();
            }
            return;
        }

        final HologramData data = new ItemHologramData(name, textLocation)
                .setItemStack(skull.clone())
                // Both holograms tilt towards the player. The skull has to share the location of the text and be moved up by the
                // translation, which tilts as well. Otherwise, the text covers the skull when looking at it from below.
                .setTranslation(new Vector3f(0, (float) (lineCount * LINE_HEIGHT + SKULL_OFFSET), 0))
                // Item displays show the back of a skull to the player. Mirroring both horizontal axes equals a rotation by
                // 180 degrees, which can't be set directly.
                .setScale(new Vector3f(-1, 1, -1))
                .setPersistent(false);
        manager.addHologram(manager.create(data));
    }

    private boolean removeHologram(final String name) {
        final HologramManager manager = manager();
        final Hologram hologram = manager.getHologram(name).orElse(null);
        if (hologram == null) {
            return false;
        }
        manager.removeHologram(hologram);
        return true;
    }

    private static List<String> serializeLines(final List<Component> lines) {
        return lines.stream().map(MINI_MESSAGE::serialize).toList();
    }

    private static HologramManager manager() {
        return FancyHologramsPlugin.get().getHologramManager();
    }

    private static String formatHologramName(final Plot plot) {
        return HOLOGRAM_NAME_FORMAT.formatted(
                Objects.requireNonNull(plot.getArea(), "PlotArea is null").getWorldName(),
                plot.getArea().getId(),
                plot.getId().toDashSeparatedString()
        );
    }

}
