package com.plotsquared.holoplots;

import com.plotsquared.core.PlotAPI;
import com.plotsquared.holoplots.config.Configuration;
import com.plotsquared.holoplots.listener.ChunkListener;
import com.plotsquared.holoplots.listener.PlotSquaredListener;
import com.plotsquared.holoplots.provider.BukkitHologramProviderResolver;
import com.plotsquared.holoplots.provider.impl.CMIProvider;
import com.plotsquared.holoplots.provider.impl.DecentHologramsProvider;
import com.plotsquared.holoplots.provider.impl.FancyHologramsProvider;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.AdvancedPie;
import org.bstats.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class HoloPlotsPlugin extends JavaPlugin {

    private static final int BSTATS_ID = 6402;

    @Override
    public void onEnable() {
        final String psVersion = Bukkit.getPluginManager().getPlugin("PlotSquared").getDescription().getVersion();
        if (!psVersion.startsWith("7") || psVersion.split("\\.")[1].charAt(0) < 1) {
            getLogger().severe("PlotSquared 7.1.0 or higher is required for HoloPlots to work!");
            getLogger().severe("Please update PlotSquared: https://www.spigotmc.org/resources/77506/");
            getLogger().severe("Disabling HoloPlots...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        Configuration.load(new File(getDataFolder(), "settings.yml"), Configuration.class);
        Configuration.save(new File(getDataFolder(), "settings.yml"), Configuration.class);
        Configuration.deserializeSkullTextures(this.getLogger());

        final HoloPlots holoPlots = new DefaultHoloPlots(this, new BukkitHologramProviderResolver());

        getLogger().info("Using " + holoPlots.provider().getName() + " as the hologram provider");

        new PlotAPI().registerListener(new PlotSquaredListener(holoPlots));
        getServer().getPluginManager().registerEvents(new ChunkListener(holoPlots), this);

        // Enable metrics
        final Metrics metrics = new Metrics(this, BSTATS_ID);
        metrics.addCustomChart(new SimplePie(
                "hologram_provider",
                () -> holoPlots.provider().getName()
        ));
        // All supported hologram plugins on the server, including those not used as the provider
        metrics.addCustomChart(new AdvancedPie(
                "installed_hologram_plugins",
                () -> Stream.of(
                                DecentHologramsProvider.PLUGIN_NAME,
                                FancyHologramsProvider.PLUGIN_NAME,
                                CMIProvider.PLUGIN_NAME
                        )
                        .filter(Bukkit.getPluginManager()::isPluginEnabled)
                        .collect(Collectors.toMap(Function.identity(), name -> 1))
        ));
    }

}
