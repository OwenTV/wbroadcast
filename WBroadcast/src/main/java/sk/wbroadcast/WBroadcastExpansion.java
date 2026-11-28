package sk.wbroadcast;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * PlaceholderAPI placeholders provided by WBroadcast:
 *   %wbroadcast_next%        seconds until the next automatic broadcast (-1 if stopped)
 *   %wbroadcast_next_formatted%  same as mm:ss
 *   %wbroadcast_last%        ID of the last sent broadcast
 *   %wbroadcast_count%       number of loaded broadcasts
 *   %wbroadcast_running%     true / false
 *   %wbroadcast_language%    active language code
 *   %wbroadcast_active%      online players that are not AFK
 *   %wbroadcast_afk%         online players that are AFK
 *   %wbroadcast_min_players% configured minimum players
 *   %wbroadcast_is_afk%      true / false for the viewing player
 */
public final class WBroadcastExpansion extends PlaceholderExpansion {

    private final WBroadcast plugin;

    public WBroadcastExpansion(WBroadcast plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "wbroadcast";
    }

    @Override
    public String getAuthor() {
        return "owen";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        switch (params.toLowerCase(java.util.Locale.ROOT)) {
            case "next": return String.valueOf(plugin.secondsUntilNext());
            case "next_formatted": {
                long s = plugin.secondsUntilNext();
                return s < 0 ? "-" : String.format("%02d:%02d", s / 60, s % 60);
            }
            case "last": return plugin.lastBroadcastId();
            case "count": return String.valueOf(plugin.broadcastCount());
            case "running": return String.valueOf(plugin.isRunning());
            case "language": return plugin.language();
            case "active": return String.valueOf(plugin.activePlayers());
            case "afk": return String.valueOf(Math.max(0, org.bukkit.Bukkit.getOnlinePlayers().size() - plugin.activePlayers()));
            case "min_players": return String.valueOf(plugin.minPlayers());
            case "is_afk": {
                if (player == null) return "false";
                org.bukkit.entity.Player online = player.getPlayer();
                return String.valueOf(online != null && plugin.isAfk(online));
            }
            default: return null;
        }
    }
}
