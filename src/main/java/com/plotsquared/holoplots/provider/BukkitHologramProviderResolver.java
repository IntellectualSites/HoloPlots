package com.plotsquared.holoplots.provider;

import com.plotsquared.holoplots.HoloPlots;
import com.plotsquared.holoplots.provider.impl.DecentHologramsProvider;
import com.plotsquared.holoplots.provider.impl.FancyHologramsProvider;
import org.bukkit.Bukkit;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Optional;

public class BukkitHologramProviderResolver implements HologramProviderResolver {

    @Override
    public Optional<@NonNull HologramProvider> findProvider(@NonNull final HoloPlots holoPlots) {
        if (Bukkit.getPluginManager().isPluginEnabled(DecentHologramsProvider.PLUGIN_NAME)) {
            return Optional.of(new DecentHologramsProvider());
        }
        if (Bukkit.getPluginManager().isPluginEnabled(FancyHologramsProvider.PLUGIN_NAME)) {
            return Optional.of(new FancyHologramsProvider());
        }
        return Optional.empty();
    }

}
