package dev.calisto.beob.game

import org.bukkit.ChatColor
import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.Material

data class Team(
    val name: String,
    val color: ChatColor,
    val teamColor: Color,
    val bedMaterial: Material,
    val woolMaterial: Material,
    val spawnLocation: Location,
    val bedLocation: Location,
    val shopLocation: Location,
    var isBedBroken: Boolean = false
) {
    fun getDisplayName(): String {
        return "${color}$name"
    }
}
