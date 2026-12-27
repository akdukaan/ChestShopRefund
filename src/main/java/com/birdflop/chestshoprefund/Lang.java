package com.birdflop.chestshoprefund;

import com.google.common.base.Throwables;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.KeybindComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

public class Lang {
    private static YamlConfiguration config;

    // Not configurable
    public static String DEBUG_ENABLED = "<green>Debug enabled.";
    public static String DEBUG_DISABLED = "<green>Debug disabled.";
    public static String COMMAND_PLAYERS_ONLY = "<red>That command can only be used by players.";
    public static String RELOAD_SUCCESS = "<gold>Plugin reloaded!";

    // Configurable
    public static String CLICK_TO_UNDO = "<green>[Shop] <gray>Click here to undo.";
    public static String YOU_UNBOUGHT = "<green>[Shop] <white>You sold back {item} to {player} for {price}.";
    public static String YOU_UNSOLD = "<green>[Shop] <white>You bought back {item} from {player} for {price}.";
    public static String SOMEONE_UNBOUGHT = "<green>[Shop] <white>{player} sold back {item} for {price}.";
    public static String SOMEONE_UNSOLD = "<green>[Shop] <white>{player} bought back {item} for {price}.";
    public static String NOT_REFUNDABLE = "<green>[Shop] <white>That transaction has already been refunded.";

    private static void init() {
        CLICK_TO_UNDO = getString("click-to-undo", CLICK_TO_UNDO);
        YOU_UNBOUGHT = getString("you-unbought", YOU_UNBOUGHT);
        YOU_UNSOLD = getString("you-unsold", YOU_UNSOLD);
        SOMEONE_UNBOUGHT = getString("someone-unbought", SOMEONE_UNBOUGHT);
        SOMEONE_UNSOLD = getString("someone-unsold", SOMEONE_UNSOLD);
        NOT_REFUNDABLE = getString("not-refundable", NOT_REFUNDABLE);
    }

    // ######################################################################################

    /**
     * Reload the language file
     */
    public static void reload() {
        File langFile = new File(ChestShopRefund.plugin.getDataFolder(), "lang.yml");
        config = new YamlConfiguration();
        try {
            config.load(langFile);
        } catch (IOException ignore) {
        } catch (InvalidConfigurationException ex) {
            Bukkit.getLogger().log(Level.SEVERE, "Could not load " + "lang.yml", ex);
            throw Throwables.propagate(ex);
        }
        config.options().header("This is the language file for " + ChestShopRefund.plugin.getName());
        config.options().copyDefaults(true);

        Lang.init();

        try {
            config.save(langFile);
        } catch (IOException ex) {
            Bukkit.getLogger().log(Level.SEVERE, "Could not save " + langFile, ex);
        }
    }

    private static String getString(String path, String def) {
        config.addDefault(path, def);
        return config.getString(path, config.getString(path));
    }

    /**
     * Sends a message to a recipient
     *
     * @param recipient Recipient of message
     * @param message   Message to send
     */
    public static void sendMessage(@NotNull CommandSender recipient, String message) {
        Component component = MiniMessage.miniMessage().deserialize(message);
        recipient.spigot().sendMessage(toBungee(component));
    }

    /**
     * Makes text safe to insert into a MiniMessage string, which can't contain legacy color codes
     */
    public static String escape(String text) {
        return MiniMessage.miniMessage().escapeTags(ChatColor.stripColor(text));
    }

    /**
     * Spigot doesn't have Adventure, but both Spigot and Paper can send these components
     */
    private static BaseComponent toBungee(Component component) {
        BaseComponent result;
        if (component instanceof TextComponent) {
            result = new net.md_5.bungee.api.chat.TextComponent(((TextComponent) component).content());
        } else if (component instanceof TranslatableComponent) {
            TranslatableComponent translatable = (TranslatableComponent) component;
            result = new net.md_5.bungee.api.chat.TranslatableComponent(translatable.key(),
                    translatable.arguments().stream().map(arg -> toBungee(arg.asComponent())).toArray());
        } else if (component instanceof KeybindComponent) {
            result = new net.md_5.bungee.api.chat.KeybindComponent(((KeybindComponent) component).keybind());
        } else {
            result = new net.md_5.bungee.api.chat.TextComponent("");
        }

        if (component.color() != null) result.setColor(ChatColor.of(component.color().asHexString()));
        result.setBold(toBoolean(component, TextDecoration.BOLD));
        result.setItalic(toBoolean(component, TextDecoration.ITALIC));
        result.setUnderlined(toBoolean(component, TextDecoration.UNDERLINED));
        result.setStrikethrough(toBoolean(component, TextDecoration.STRIKETHROUGH));
        result.setObfuscated(toBoolean(component, TextDecoration.OBFUSCATED));
        result.setInsertion(component.insertion());

        net.kyori.adventure.text.event.ClickEvent click = component.clickEvent();
        if (click != null) {
            try {
                result.setClickEvent(new ClickEvent(ClickEvent.Action.valueOf(click.action().name()), click.value()));
            } catch (IllegalArgumentException | UnsupportedOperationException ignored) {
                // This click action doesn't exist on this server version
            }
        }
        HoverEvent<?> hover = component.hoverEvent();
        if (hover != null && hover.value() instanceof Component) {
            result.setHoverEvent(new net.md_5.bungee.api.chat.HoverEvent(net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                    new net.md_5.bungee.api.chat.hover.content.Text(new BaseComponent[]{toBungee((Component) hover.value())})));
        }

        for (Component child : component.children()) {
            result.addExtra(toBungee(child));
        }
        return result;
    }

    private static Boolean toBoolean(Component component, TextDecoration decoration) {
        TextDecoration.State state = component.decoration(decoration);
        return state == TextDecoration.State.NOT_SET ? null : Boolean.valueOf(state == TextDecoration.State.TRUE);
    }

    public static void debug(String message) {
        if (ChestShopRefund.debug) {
            ChestShopRefund.plugin.getLogger().log(Level.INFO, message);
        }
    }
}