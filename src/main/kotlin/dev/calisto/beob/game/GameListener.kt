package dev.calisto.beob.game

import dev.calisto.beob.Beob
import org.bukkit.ChatColor
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.scheduler.BukkitRunnable

class GameListener(private val plugin: Beob) : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        if (GameManager.state == GameState.IN_GAME) {
            event.player.sendMessage("${ChatColor.RED}Ein Spiel läuft bereits.")
            event.player.gameMode = GameMode.SPECTATOR
        }
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        GameManager.handlePlayerQuit(event.player)
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        val player = event.player
        val team = GameManager.getTeam(player) ?: return
        if (team.isBedBroken) {
            player.gameMode = GameMode.SPECTATOR
            return
        }
        event.respawnLocation = team.spawnLocation
        object : BukkitRunnable() {
            override fun run() {
                GameManager.respawnPlayer(player)
            }
        }.runTask(plugin)
    }

    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        val player = event.entity
        val team = GameManager.getTeam(player) ?: return
        if (team.isBedBroken) {
            GameManager.handlePlayerEliminated(player)
        }
    }

    @EventHandler
    fun onBedBreak(event: BlockBreakEvent) {
        if (GameManager.state != GameState.IN_GAME) {
            return
        }
        val block = event.block
        if (!block.type.name.endsWith("_BED")) {
            return
        }
        val player = event.player
        val targetTeam = GameManager.getTeams().firstOrNull { isBedBlock(it, block) } ?: return
        val playerTeam = GameManager.getTeam(player)
        if (playerTeam != null && playerTeam == targetTeam) {
            player.sendMessage("${ChatColor.RED}Du kannst dein eigenes Bett nicht zerstören.")
            event.isCancelled = true
            return
        }
        event.isDropItems = false
        GameManager.handleBedBreak(targetTeam)
    }

    @EventHandler
    fun onVoidDamage(event: EntityDamageEvent) {
        if (event.entity !is Player) return
        val player = event.entity as Player
        if (event.cause != EntityDamageEvent.DamageCause.VOID) return
        val team = GameManager.getTeam(player) ?: return
        if (team.isBedBroken) {
            GameManager.handlePlayerEliminated(player)
        } else {
            player.teleport(team.spawnLocation)
        }
        event.isCancelled = true
    }

    private fun isBedBlock(team: Team, block: Block): Boolean {
        val bedLocation = team.bedLocation
        return block.world == bedLocation.world
            && block.location.blockX == bedLocation.blockX
            && block.location.blockY == bedLocation.blockY
            && block.location.blockZ == bedLocation.blockZ
            && block.type != Material.AIR
    }
}
