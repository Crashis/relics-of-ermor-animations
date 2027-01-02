package dev.modserver.ermoreffects;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

/**
 * Passes on which effects the players have lit. The states are not read here, so new sets in the mod need no change of the plugin.
 * A player gets a message of 16 bytes UUID and the state of that player; no state means that the player has left.
 * Players without the mod never register the channel and get nothing.
 */
public final class ErmorEffectsPlugin extends JavaPlugin implements Listener, PluginMessageListener {
    private static final String CHANNEL = "relicsofermor:effects";
    private static final int MAX_STATE_BYTES = 4096;
    private static final long SEND_EVERY_TICKS = 2;
    private static final byte[] LEFT = {};

    private final Map<UUID, byte[]> states = new HashMap<>();
    private final Set<UUID> changed = new LinkedHashSet<>();

    @Override
    public void onEnable() {
        var messenger = getServer().getMessenger();
        messenger.registerIncomingPluginChannel(this, CHANNEL, this);
        messenger.registerOutgoingPluginChannel(this, CHANNEL);
        getServer().getPluginManager().registerEvents(this, this);
        // Collecting the changes means that a player who holds the key down cannot flood the others.
        getServer().getScheduler().runTaskTimer(this, this::sendChanges, SEND_EVERY_TICKS, SEND_EVERY_TICKS);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] state) {
        if (state.length == 0 || state.length > MAX_STATE_BYTES) return;
        var id = player.getUniqueId();
        if (!Arrays.equals(states.put(id, state), state)) changed.add(id);
    }

    /** The mod of this player is ready to listen: tell it about everybody who is already here. */
    @EventHandler
    public void onRegister(PlayerRegisterChannelEvent event) {
        if (!event.getChannel().equals(CHANNEL)) return;
        var viewer = event.getPlayer();
        states.forEach((id, state) -> {
            if (!id.equals(viewer.getUniqueId())) viewer.sendPluginMessage(this, CHANNEL, message(id, state));
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        var id = event.getPlayer().getUniqueId();
        changed.remove(id);
        if (states.remove(id) != null) broadcast(id, LEFT);
    }

    private void sendChanges() {
        for (var id : changed) broadcast(id, states.get(id));
        changed.clear();
    }

    private void broadcast(UUID id, byte[] state) {
        var message = message(id, state);
        for (var viewer : getServer().getOnlinePlayers()) {
            if (!viewer.getUniqueId().equals(id)) viewer.sendPluginMessage(this, CHANNEL, message);
        }
    }

    private static byte[] message(UUID id, byte[] state) {
        return ByteBuffer.allocate(16 + state.length).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).put(state).array();
    }
}
