package org.by1337.bauction.logg;

import com.google.common.base.Joiner;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.by1337.bauction.api.event.EventBuyItem;
import org.by1337.bauction.api.event.EventBuyItemCount;
import org.by1337.bauction.api.event.EventSellItem;
import org.by1337.bauction.api.event.EventTakeItem;
import org.by1337.bauction.api.event.EventTakeUnsoldItem;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

public class FileLogger implements Listener {
    private final File logFolder;
    private FileHandler logHandler;

    public FileLogger(File logFolder, Plugin plugin) {
        this.logFolder = logFolder;
        logFolder.mkdirs();
        try {
            iniHandlers();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void on(EventBuyItem event) {
        log(String.format(
                "Player %s[%s] bought %s[%s] from player %s[%s] for %s coins.",
                event.getBuyer().getNickName(),
                event.getBuyer().getUuid(),
                event.getSellItem().getMaterial(),
                Joiner.on(", ").join(event.getSellItem().getTags()),
                event.getSellItem().getSellerName(),
                event.getSellItem().getSellerUuid(),
                event.getSellItem().getPrice()
        ));
    }

    @EventHandler
    public void on(EventBuyItemCount event) {
        log(String.format(
                "Player %s[%s] bought %s[%s] from player %s[%s] for %s coins in the amount of %s",
                event.getBuyer().getNickName(),
                event.getBuyer().getUuid(),
                event.getSellItem().getMaterial(),
                Joiner.on(", ").join(event.getSellItem().getTags()),
                event.getSellItem().getSellerName(),
                event.getSellItem().getSellerUuid(),
                event.getSellItem().getPriceForOne() * event.getCount(),
                event.getCount()
        ));
    }

    @EventHandler
    public void on(EventSellItem event) {
        log(String.format(
                "Player %s[%s] listed for sale %sx %s[%s] for %s coins. Expires: %s",
                event.getUser().getNickName(),
                event.getUser().getUuid(),
                event.getSellItem().getAmount(),
                event.getSellItem().getMaterial(),
                Joiner.on(", ").join(event.getSellItem().getTags()),
                event.getSellItem().getPrice(),
                event.getSellItem().getRemovalDate()
        ));
    }

    @EventHandler
    public void on(EventTakeItem event) {
        log(String.format(
                "Player %s[%s] took back %sx %s[%s] from auction. Price was: %s",
                event.getUser().getNickName(),
                event.getUser().getUuid(),
                event.getSellItem().getAmount(),
                event.getSellItem().getMaterial(),
                Joiner.on(", ").join(event.getSellItem().getTags()),
                event.getSellItem().getPrice()
        ));
    }

    @EventHandler
    public void on(EventTakeUnsoldItem event) {
        log(String.format(
                "Player %s[%s] received unsold %sx %s[%s]. Was listed for: %s",
                event.getUser().getNickName(),
                event.getUser().getUuid(),
                event.getUnsoldItem().getItemStack().getAmount(),
                event.getUnsoldItem().getItemStack().getType(),
                "",
                event.getUnsoldItem().getExpired()
        ));
    }

    public void log(String log) {
        logHandler.publish(new LogRecord(Level.INFO, log));
    }

    private void iniHandlers() throws IOException {
        File logFile = LogUtil.renameIfExist(new File(logFolder, "latest.log"), logFolder);
        logHandler = new FileHandler(logFile.getPath());

        logHandler.setFormatter(LogUtil.getFormatter());
        logHandler.setLevel(Level.ALL);
        logHandler.setEncoding(StandardCharsets.UTF_8.name());
    }

    public void close() {
        logHandler.close();
        LogUtil.renameIfExist(new File(logFolder, "latest.log"), logFolder);
    }

}
