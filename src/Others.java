package cz.sturc.caliburn;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tells the server which effects this player has lit and remembers what it says about the other players.
 * The server plugin ErmorEffects passes the states on without reading them. Without it every player sees only their own effects.
 *
 * <p>A state is a version byte, 1 or 0 for the armour effect and the names of the lit weapons, one on a line.
 * The server puts the 16 bytes of the player's UUID before it; nothing after the UUID means that the player has left.
 */
public final class Others implements ClientModInitializer {
    private static final byte VERSION = 1;
    private static final int UUID_BYTES = 16;
    private static final String HIDDEN = "others=hidden";

    /** The bytes stay unread here: an exception while decoding a packet would disconnect the player. */
    private record Payload(byte[] data) implements CustomPacketPayload {
        static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("relicsofermor", "effects"));
        static final StreamCodec<FriendlyByteBuf, Payload> CODEC = StreamCodec.of((out, p) -> out.writeBytes(p.data), in -> {
            var data = new byte[in.readableBytes()];
            in.readBytes(data);
            return new Payload(data);
        });
        @Override public Type<Payload> type() { return TYPE; }
    }

    private record Lit(Flame armor, Map<Ignition, Flame> weapons) { }

    private static final Map<UUID, Lit> PLAYERS = new HashMap<>();
    private static boolean shown = true, changed;

    @Override public void onInitializeClient() {
        PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> receive(payload.data));
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> PLAYERS.clear());
        ServerboundPlayChannelEvents.REGISTER.register((listener, sender, client, channels) -> {
            if (channels.contains(Payload.TYPE.id())) client.execute(Others::changed);
        });

        var settings = FabricLoader.getInstance().getConfigDir().resolve("relics-of-ermor-animations.txt");
        shown = !read(settings).contains(HIDDEN);
        var key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.caliburn.others", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.GAMEPLAY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (key.consumeClick()) {
                shown = !shown;
                write(settings, shown ? "" : HIDDEN);
                client.player.sendOverlayMessage(Component.translatable(shown ? "caliburn.others.shown" : "caliburn.others.hidden"));
            }
            if (changed && ClientPlayNetworking.canSend(Payload.TYPE)) {
                changed = false;
                ClientPlayNetworking.send(new Payload(state(ArmorFx.OWN.burning, Ignition.lit())));
            }
        });
    }

    private static String read(Path settings) {
        try { return Files.exists(settings) ? Files.readString(settings) : ""; } catch (IOException e) { return ""; }
    }
    private static void write(Path settings, String text) {
        try { Files.writeString(settings, text); } catch (IOException e) { /* The choice then lasts only until the game is closed. */ }
    }

    /** An effect of this player was switched; the server is told at the end of the tick. */
    static void changed() { changed = true; }

    public static byte[] state(boolean armor, List<String> weapons) {
        var names = String.join("\n", weapons).getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(2 + names.length).put(VERSION).put((byte) (armor ? 1 : 0)).put(names).array();
    }

    public static void receive(byte[] data) {
        if (data.length < UUID_BYTES) return;
        var in = ByteBuffer.wrap(data);
        var player = new UUID(in.getLong(), in.getLong());
        if (!in.hasRemaining()) { PLAYERS.remove(player); return; }
        if (in.remaining() < 2 || in.get() != VERSION) return;
        var lit = PLAYERS.computeIfAbsent(player, p -> new Lit(new Flame(), new HashMap<>()));
        lit.armor.light(in.get() == 1, ArmorFx.clock.getAsLong(), ArmorFx.LIGHT_MS, ArmorFx.FADE_MS);
        // Not Set.of: it throws on a name sent twice.
        var names = new HashSet<>(List.of(StandardCharsets.UTF_8.decode(in).toString().split("\n")));
        Ignition.light(lit.weapons, names);
    }

    /** The effect of a weapon another player holds, or null when nothing is known about the player. */
    static Flame weapon(LivingEntity holder, Ignition effect) {
        var lit = shown ? PLAYERS.get(holder.getUUID()) : null;
        return lit == null ? null : lit.weapons.computeIfAbsent(effect, e -> new Flame());
    }

    static Flame armor(LivingEntity wearer) {
        var lit = shown ? PLAYERS.get(wearer.getUUID()) : null;
        return lit == null ? null : lit.armor;
    }

    static boolean armorLit() {
        for (var lit : PLAYERS.values()) if (lit.armor.burning) return true;
        return false;
    }
}
