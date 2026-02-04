package dev.calisto.beob.game

import dev.calisto.beob.Beob
import org.bukkit.ChatColor
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class BedWarsCommand(private val plugin: Beob) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty()) {
            sendUsage(sender)
            return true
        }
        when (args[0].lowercase()) {
            "set" -> handleSet(sender, args)
            "start" -> handleStart(sender)
            "stop" -> handleStop(sender)
            "reload" -> handleReload(sender)
            else -> sendUsage(sender)
        }
        return true
    }

    private fun handleSet(sender: CommandSender, args: Array<out String>) {
        if (sender !is Player) {
            sender.sendMessage("${ChatColor.RED}Nur Spieler können diese Aktion nutzen.")
            return
        }
        if (args.size < 3) {
            sender.sendMessage("${ChatColor.RED}Verwendung: /bw set <red|blue> <spawn|bed|shop>")
            return
        }
        val teamKey = args[1].lowercase()
        val targetKey = args[2].lowercase()
        val teamPath = when (teamKey) {
            "red" -> "teams.red"
            "blue" -> "teams.blue"
            else -> {
                sender.sendMessage("${ChatColor.RED}Unbekanntes Team.")
                return
            }
        }
        val targetPath = when (targetKey) {
            "spawn" -> "$teamPath.spawn"
            "bed" -> "$teamPath.bed"
            "shop" -> "$teamPath.shop"
            else -> {
                sender.sendMessage("${ChatColor.RED}Unbekannter Punkt.")
                return
            }
        }
        GameManager.saveLocation(plugin.config, targetPath, sender.location)
        plugin.saveConfig()
        GameManager.reload()
        sender.sendMessage("${ChatColor.GREEN}Position gespeichert.")
    }

    private fun handleStart(sender: CommandSender) {
        if (!sender.hasPermission("beob.start") && sender is Player) {
            sender.sendMessage("${ChatColor.RED}Keine Berechtigung.")
            return
        }
        if (!GameManager.startGame()) {
            sender.sendMessage("${ChatColor.RED}Spiel konnte nicht gestartet werden. Prüfe Konfiguration und Spieler.")
        }
    }

    private fun handleStop(sender: CommandSender) {
        if (!sender.hasPermission("beob.stop") && sender is Player) {
            sender.sendMessage("${ChatColor.RED}Keine Berechtigung.")
            return
        }
        GameManager.stopGame("${ChatColor.YELLOW}Das Spiel wurde beendet.")
    }

    private fun handleReload(sender: CommandSender) {
        if (!sender.hasPermission("beob.reload") && sender is Player) {
            sender.sendMessage("${ChatColor.RED}Keine Berechtigung.")
            return
        }
        plugin.reloadConfig()
        GameManager.reload()
        sender.sendMessage("${ChatColor.GREEN}Konfiguration neu geladen.")
    }

    private fun sendUsage(sender: CommandSender) {
        sender.sendMessage("${ChatColor.YELLOW}BedWars Befehle:")
        sender.sendMessage("${ChatColor.GRAY}/bw set <red|blue> <spawn|bed|shop>")
        sender.sendMessage("${ChatColor.GRAY}/bw start")
        sender.sendMessage("${ChatColor.GRAY}/bw stop")
        sender.sendMessage("${ChatColor.GRAY}/bw reload")
    }

    override fun onTabComplete(
        sender: CommandSender,
        command: Command,
        alias: String,
        args: Array<out String>
    ): MutableList<String> {
        return when (args.size) {
            1 -> mutableListOf("set", "start", "stop", "reload").filter { it.startsWith(args[0]) }.toMutableList()
            2 -> if (args[0].equals("set", true)) {
                mutableListOf("red", "blue").filter { it.startsWith(args[1]) }.toMutableList()
            } else {
                mutableListOf()
            }
            3 -> if (args[0].equals("set", true)) {
                mutableListOf("spawn", "bed", "shop").filter { it.startsWith(args[2]) }.toMutableList()
            } else {
                mutableListOf()
            }
            else -> mutableListOf()
        }
    }
}
