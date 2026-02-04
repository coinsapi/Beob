package dev.calisto.beob.game

import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.inventory.Inventory

class ShopListener : Listener {

    @EventHandler
    fun onShopInteract(event: PlayerInteractEntityEvent) {
        val entity = event.rightClicked
        if (!entity.hasMetadata("bedwarsShop")) {
            return
        }
        event.isCancelled = true
        val player = event.player
        val team = GameManager.getTeam(player) ?: return
        ShopManager.openShop(player, team)
    }

    @EventHandler
    fun onShopClick(event: InventoryClickEvent) {
        val inventory: Inventory = event.inventory
        if (inventory.title != "BedWars Shop") {
            return
        }
        event.isCancelled = true
        val player = event.whoClicked as? org.bukkit.entity.Player ?: return
        val team = GameManager.getTeam(player) ?: return
        ShopManager.handlePurchase(player, inventory, event.rawSlot, team)
    }
}
