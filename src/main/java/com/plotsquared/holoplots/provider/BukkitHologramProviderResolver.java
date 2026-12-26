package com.plotsquared.holoplots.provider;

import com.plotsquared.holoplots.HoloPlots;
import com.plotsquared.holoplots.provider.impl.CMIProvider;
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
        // Checked last, as CMI is often installed for its other features next to a dedicated hologram plugin
        if (Bukkit.getPluginManager().isPluginEnabled(CMIProvider.PLUGIN_NAME) && CMIProvider.isHologramModuleEnabled()) {
            return Optional.of(new CMIProvider());
        }
        return Optional.empty();
    }

}
