package dev.calisto.beob.game

import dev.calisto.beob.Beob
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.entity.Player
import java.util.UUID

object GameManager {

    private lateinit var plugin: Beob
    private val teams: MutableList<Team> = mutableListOf()
    private val playerTeams: MutableMap<UUID, Team> = mutableMapOf()
    private val activePlayers: MutableSet<UUID> = mutableSetOf()
    private val shopEntities: MutableSet<UUID> = mutableSetOf()
    var state: GameState = GameState.WAITING
        private set

    fun init(plugin: Beob) {
        this.plugin = plugin
        loadTeams()
    }

    fun shutdown() {
        removeShops()
    }

    fun reload() {
        loadTeams()
    }

    fun isConfigured(): Boolean = teams.size == 2

    fun getTeam(player: Player): Team? = playerTeams[player.uniqueId]

    fun getTeams(): List<Team> = teams.toList()

    fun addShopEntity(entityId: UUID) {
        shopEntities.add(entityId)
    }

    fun startGame(): Boolean {
        if (state != GameState.WAITING) {
            return false
        }
        if (!isConfigured()) {
            return false
        }
        val players = Bukkit.getOnlinePlayers().toList()
        if (players.size < 2) {
            return false
        }
        state = GameState.STARTING
        assignPlayers(players.take(2))
        teams.forEach { it.isBedBroken = false }
        spawnShops()
        activePlayers.clear()
        activePlayers.addAll(playerTeams.keys)
        players.take(2).forEach { player ->
            val team = playerTeams[player.uniqueId] ?: return@forEach
            preparePlayer(player, team)
        }
        state = GameState.IN_GAME
        broadcast("${ChatColor.GREEN}Das 1v1 BedWars Spiel hat begonnen!")
        return true
    }

    fun stopGame(reason: String? = null) {
        if (state == GameState.WAITING) {
            return
        }
        reason?.let { broadcast(it) }
        endGame()
    }

    fun handleBedBreak(team: Team) {
        if (team.isBedBroken) {
            return
        }
        team.isBedBroken = true
        broadcast("${team.getDisplayName()}${ChatColor.RED} Bett wurde zerstört!")
    }

    fun handlePlayerEliminated(player: Player) {
        activePlayers.remove(player.uniqueId)
        player.gameMode = org.bukkit.GameMode.SPECTATOR
        broadcast("${ChatColor.RED}${player.name} wurde eliminiert.")
        checkWinCondition()
    }

    fun handlePlayerQuit(player: Player) {
        if (!activePlayers.contains(player.uniqueId)) {
            return
        }
        activePlayers.remove(player.uniqueId)
        checkWinCondition()
    }

    fun respawnPlayer(player: Player) {
        val team = playerTeams[player.uniqueId] ?: return
        preparePlayer(player, team)
    }

    fun getShopLocationFor(player: Player): Location? {
        return playerTeams[player.uniqueId]?.shopLocation
    }

    private fun loadTeams() {
        teams.clear()
        val config = plugin.config
        val red = createTeam(
            name = "Rot",
            color = ChatColor.RED,
            teamColor = Color.RED,
            bedMaterial = Material.RED_BED,
            woolMaterial = Material.RED_WOOL,
            prefix = "teams.red",
            config = config
        )
        val blue = createTeam(
            name = "Blau",
            color = ChatColor.AQUA,
            teamColor = Color.AQUA,
            bedMaterial = Material.BLUE_BED,
            woolMaterial = Material.BLUE_WOOL,
            prefix = "teams.blue",
            config = config
        )
        listOfNotNull(red, blue).forEach(teams::add)
        if (!isConfigured()) {
            plugin.logger.warning("BedWars is not fully configured. Use /bw set <team> <spawn|bed|shop>.")
        }
    }

    private fun createTeam(
        name: String,
        color: ChatColor,
        teamColor: Color,
        bedMaterial: Material,
        woolMaterial: Material,
        prefix: String,
        config: FileConfiguration
    ): Team? {
        val spawn = readLocation(config, "$prefix.spawn")
        val bed = readLocation(config, "$prefix.bed")
        val shop = readLocation(config, "$prefix.shop")
        if (spawn == null || bed == null || shop == null) {
            return null
        }
        return Team(
            name = name,
            color = color,
            teamColor = teamColor,
            bedMaterial = bedMaterial,
            woolMaterial = woolMaterial,
            spawnLocation = spawn,
            bedLocation = bed,
            shopLocation = shop
        )
    }

    private fun assignPlayers(players: List<Player>) {
        playerTeams.clear()
        players.forEachIndexed { index, player ->
            val team = teams.getOrNull(index) ?: return@forEachIndexed
            playerTeams[player.uniqueId] = team
            player.sendMessage("${ChatColor.GRAY}Du bist im Team ${team.getDisplayName()}")
        }
    }

    private fun preparePlayer(player: Player, team: Team) {
        player.inventory.clear()
        player.teleport(team.spawnLocation)
        player.gameMode = org.bukkit.GameMode.SURVIVAL
        player.health = player.maxHealth
        player.foodLevel = 20
        player.inventory.addItem(org.bukkit.inventory.ItemStack(Material.WOODEN_SWORD))
        player.inventory.addItem(org.bukkit.inventory.ItemStack(team.woolMaterial, 32))
    }

    private fun spawnShops() {
        removeShops()
        teams.forEach { team ->
            val villager = team.shopLocation.world?.spawn(team.shopLocation, org.bukkit.entity.Villager::class.java)
            if (villager != null) {
                villager.customName = "${ChatColor.GOLD}Shop"
                villager.isCustomNameVisible = true
                villager.isInvulnerable = true
                villager.isAI = false
                villager.removeWhenFarAway = false
                villager.setMetadata("bedwarsShop", org.bukkit.metadata.FixedMetadataValue(plugin, true))
                shopEntities.add(villager.uniqueId)
            }
        }
    }

    private fun removeShops() {
        val worldEntities = Bukkit.getWorlds().flatMap { it.entities }
        worldEntities.filter { shopEntities.contains(it.uniqueId) }.forEach { it.remove() }
        shopEntities.clear()
    }

    private fun checkWinCondition() {
        if (state != GameState.IN_GAME) {
            return
        }
        if (activePlayers.size <= 1) {
            val winnerId = activePlayers.firstOrNull()
            val winner = winnerId?.let { Bukkit.getPlayer(it) }
            val message = if (winner != null) {
                "${ChatColor.GOLD}${winner.name} hat das Spiel gewonnen!"
            } else {
                "${ChatColor.YELLOW}Spiel beendet."
            }
            broadcast(message)
            endGame()
        }
    }

    private fun endGame() {
        state = GameState.ENDING
        removeShops()
        playerTeams.clear()
        activePlayers.clear()
        Bukkit.getOnlinePlayers().forEach { player ->
            player.inventory.clear()
            player.gameMode = org.bukkit.GameMode.SURVIVAL
            player.teleport(player.world.spawnLocation)
        }
        state = GameState.WAITING
    }

    private fun broadcast(message: String) {
        Bukkit.getOnlinePlayers().forEach { it.sendMessage(message) }
    }

    fun saveLocation(config: FileConfiguration, path: String, location: Location) {
        config.set("$path.world", location.world?.name)
        config.set("$path.x", location.x)
        config.set("$path.y", location.y)
        config.set("$path.z", location.z)
        config.set("$path.yaw", location.yaw.toDouble())
        config.set("$path.pitch", location.pitch.toDouble())
    }

    private fun readLocation(config: FileConfiguration, path: String): Location? {
        val worldName = config.getString("$path.world") ?: return null
        val world = Bukkit.getWorld(worldName) ?: return null
        val x = config.getDouble("$path.x")
        val y = config.getDouble("$path.y")
        val z = config.getDouble("$path.z")
        val yaw = config.getDouble("$path.yaw").toFloat()
        val pitch = config.getDouble("$path.pitch").toFloat()
        return Location(world, x, y, z, yaw, pitch)
    }
}
