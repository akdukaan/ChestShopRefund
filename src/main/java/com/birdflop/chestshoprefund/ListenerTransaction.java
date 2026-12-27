package com.birdflop.chestshoprefund;

import com.Acrobot.ChestShop.Database.Account;
import com.Acrobot.ChestShop.Events.Economy.CurrencyTransferEvent;
import com.Acrobot.ChestShop.Events.TransactionEvent;
import com.Acrobot.ChestShop.UUIDs.NameManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class ListenerTransaction implements Listener {

    // ChestShop moves the money while the TransactionEvent is being handled
    private CurrencyTransferEvent lastTransfer = null;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onTransactionStart(TransactionEvent event) {
        lastTransfer = null;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTransfer(CurrencyTransferEvent event) {
        if (event.wasHandled()) lastTransfer = event;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTransaction(TransactionEvent event) {
        ChestShopRefund.transactions.put(event.hashCode(), event);
        ChestShopRefund.transfers.put(event.hashCode(), lastTransfer);
        // ChestShop pays taxes to the server economy account, if there is one
        Account serverAccount = NameManager.getServerEconomyAccount();
        if (serverAccount != null) ChestShopRefund.taxAccounts.put(event.hashCode(), serverAccount.getUuid());
        Player player = event.getClient();
        if (player.hasPermission("chestshoprefund.command.refund")) {
            String message = "<click:run_command:/csrefund refund " + event.hashCode() + ">" + Lang.CLICK_TO_UNDO;
            Lang.sendMessage(player, message);
        }
    }
}
