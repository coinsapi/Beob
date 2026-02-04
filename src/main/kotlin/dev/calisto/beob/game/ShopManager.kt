package dev.calisto.beob.game

import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta

object ShopManager {

    private const val TITLE = "BedWars Shop"

    private data class ShopItem(
        val displayName: String,
        val costMaterial: Material,
        val costAmount: Int,
        val result: ItemStack
    )

    private val items = listOf(
        ShopItem("16x Wolle", Material.IRON_INGOT, 4, ItemStack(Material.WHITE_WOOL, 16)),
        ShopItem("Steinschwert", Material.IRON_INGOT, 8, ItemStack(Material.STONE_SWORD)),
        ShopItem("Eisenschwert", Material.GOLD_INGOT, 4, ItemStack(Material.IRON_SWORD)),
        ShopItem("Bogen", Material.GOLD_INGOT, 8, ItemStack(Material.BOW)),
        ShopItem("Pfeile x8", Material.GOLD_INGOT, 2, ItemStack(Material.ARROW, 8))
    )

    fun openShop(player: Player, team: Team) {
        val inventory = player.server.createInventory(null, 27, TITLE)
        items.forEachIndexed { index, item ->
            val stack = item.result.clone()
            stack.amount = item.result.amount
            val meta = stack.itemMeta
            meta?.setDisplayName("${ChatColor.GREEN}${item.displayName}")
            meta?.lore = listOf(
                "${ChatColor.GRAY}Kosten: ${item.costAmount} ${formatCost(item.costMaterial)}",
                "${ChatColor.YELLOW}Klicke zum Kaufen"
            )
            stack.itemMeta = meta
            inventory.setItem(index, stack)
        }
        val woolItem = ItemStack(team.woolMaterial, 16)
        val woolMeta = woolItem.itemMeta
        woolMeta?.setDisplayName("${ChatColor.GREEN}16x Team-Wolle")
        woolMeta?.lore = listOf(
            "${ChatColor.GRAY}Kosten: 4 ${formatCost(Material.IRON_INGOT)}",
            "${ChatColor.YELLOW}Klicke zum Kaufen"
        )
        woolItem.itemMeta = woolMeta
        inventory.setItem(18, woolItem)
        player.openInventory(inventory)
    }

    fun handlePurchase(player: Player, inventory: Inventory, slot: Int, team: Team) {
        if (inventory.title != TITLE) {
            return
        }
        val clicked = inventory.getItem(slot) ?: return
        val itemMeta: ItemMeta = clicked.itemMeta ?: return
        val shopItem = if (slot == 18) {
            ShopItem("Team-Wolle", Material.IRON_INGOT, 4, ItemStack(team.woolMaterial, 16))
        } else {
            items.getOrNull(slot)
        } ?: return
        if (!hasCost(player, shopItem.costMaterial, shopItem.costAmount)) {
            player.sendMessage("${ChatColor.RED}Nicht genug ${formatCost(shopItem.costMaterial)}.")
            return
        }
        removeCost(player, shopItem.costMaterial, shopItem.costAmount)
        player.inventory.addItem(shopItem.result)
        player.sendMessage("${ChatColor.GREEN}${itemMeta.displayName} gekauft.")
    }

    private fun hasCost(player: Player, material: Material, amount: Int): Boolean {
        return player.inventory.all(material).values.sumOf { it.amount } >= amount
    }

    private fun removeCost(player: Player, material: Material, amount: Int) {
        var remaining = amount
        val inventory = player.inventory
        for (slot in 0 until inventory.size) {
            val stack = inventory.getItem(slot) ?: continue
            if (stack.type != material) continue
            if (stack.amount > remaining) {
                stack.amount -= remaining
                inventory.setItem(slot, stack)
                return
            }
            remaining -= stack.amount
            inventory.clear(slot)
            if (remaining <= 0) return
        }
    }

    private fun formatCost(material: Material): String {
        return when (material) {
            Material.IRON_INGOT -> "Eisen"
            Material.GOLD_INGOT -> "Gold"
            else -> material.name.lowercase()
        }
    }
}
