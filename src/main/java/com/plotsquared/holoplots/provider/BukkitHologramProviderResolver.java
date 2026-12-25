package com.plotsquared.holoplots.provider;

import com.plotsquared.holoplots.HoloPlots;
import com.plotsquared.holoplots.provider.impl.DecentHologramsProvider;
import org.bukkit.Bukkit;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Optional;

public class BukkitHologramProviderResolver implements HologramProviderResolver {

    @Override
    public Optional<@NonNull HologramProvider> findProvider(@NonNull final HoloPlots holoPlots) {
        if (!Bukkit.getPluginManager().isPluginEnabled(DecentHologramsProvider.PLUGIN_NAME)) {
            return Optional.empty();
        }
        return Optional.of(new DecentHologramsProvider());
    }

}
