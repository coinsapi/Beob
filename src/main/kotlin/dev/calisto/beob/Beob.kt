package dev.calisto.beob

import org.bukkit.plugin.java.JavaPlugin

class Beob : JavaPlugin() {

    companion object {
        @JvmStatic
        lateinit var instance: Beob
            private set
    }

    override fun onEnable() {
        instance = this



        logger.info("The BedWars Beob plugin is now enabled!")
    }

    override fun onDisable() {
        server.scheduler.cancelTasks(this)
        logger.info("The BedWars Beob plugin is now disabled!")
    }
}
