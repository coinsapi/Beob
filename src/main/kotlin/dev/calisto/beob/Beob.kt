package dev.calisto.beob

import dev.calisto.beob.game.BedWarsCommand
import dev.calisto.beob.game.GameListener
import dev.calisto.beob.game.GameManager
import dev.calisto.beob.game.ShopListener
import org.bukkit.plugin.java.JavaPlugin

class Beob : JavaPlugin() {

    companion object {
        @JvmStatic
        lateinit var instance: Beob
            private set
    }

    override fun onEnable() {
        instance = this
        saveDefaultConfig()
        GameManager.init(this)

        val command = BedWarsCommand(this)
        getCommand("bw")?.setExecutor(command)
        getCommand("bw")?.tabCompleter = command

        server.pluginManager.registerEvents(GameListener(this), this)
        server.pluginManager.registerEvents(ShopListener(), this)

        logger.info("The BedWars Beob plugin is now enabled!")
    }

    override fun onDisable() {
        server.scheduler.cancelTasks(this)
        GameManager.shutdown()
        logger.info("The BedWars Beob plugin is now disabled!")
    }
}
