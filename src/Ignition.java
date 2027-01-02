package cz.sturc.caliburn;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Grows and recedes the effects of Caliburn and of the swords, bows and crossbows of the Frost, Ember, Venom, Void, Celestial, Solar, Lunar, Hell, Drake, Ocean, Crypt, Fallen, Crimson, Warlord, Pharaoh, Dwarf, Phoenix, Titan, Druid, Soul, Bastion, Ink, Jester, Chitin, Paladin, Legion, Rajah, Viking, Sultan, Cyber, Nomad, Sparta, Samurai and Athena sets, of the great bows Dracolich, Thunderwyrn, Magmawyrm, Sanquinedragon, Soulwyrm and Oathstring and of the great sword Oathkeeper when the key is pressed. Visual only. */
public final class Ignition implements ClientModInitializer {
    public static final int STEPS = 20, FANG_STEPS = 24, PIERCE_STEPS = 24;
    public static final float LIGHT_MS = 1600, FADE_MS = 900, FANG_LIGHT_MS = 2200, FANG_FADE_MS = 1200, PIERCE_LIGHT_MS = 2200, PIERCE_FADE_MS = 1200;

    public static LongSupplier clock = Util::getMillis;
    // The effect models borrow textures from the resource pack, so each effect waits until its own are there.
    public static final Ignition FIRE = blade("Caliburn", "caliburn", "ignite", 0, "textures/item/caliburn_flames.png"),
        FROST = blade("Frostbane", "caliburn", "frost", 1, "textures/item/frostbane_runes.png"), EMBER = blade("Emberbane", "emberfire", "blade", 1, "textures/item/emberbane_runes.png"), VENOM = blade("Venombane", "venomfire", "blade", 1, "textures/item/venombane_runes.png"), VOID = blade("Voidbane", "voidfire", "blade", 1, "textures/item/voidbane_lite.png"), LIGHT = blade("Lightbringer", "celestialfire", "blade", 1, "textures/item/lightbringer_runes.png"), SUN = blade("Sunblade", "solarfire", "blade", 1, "textures/item/sunblade_runes.png"), MOON = blade("Moonblade", "lunarfire", "blade", 1, "textures/item/moonblade_runes.png"), HELL = blade("Hellbrand", "hellfire", "blade", 1, "textures/item/hellbrand_runes.png"), DRAKE = blade("Dragonflame", "drakefire", "blade", 1, "textures/item/dragonflame_runes.png"), OCEAN = blade("Tidecaller", "oceanfire", "blade", 1, "textures/item/tidecaller_runes.png"), CRYPT = blade("Soulreaper", "cryptfire", "blade", 1, "textures/item/soulreaper_runes.png"), FALLEN = blade("Gracefall", "fallenfire", "blade", 1, "textures/item/gracefall_runes.png"), CRIMSON = blade("Bloodthirst", "crimsonfire", "blade", 1, "textures/item/bloodthirst_runes.png"), WARLORD = blade("Onikiri", "warlordfire", "blade", 1, "textures/item/onikiri_runes.png"), PHARAOH = blade("Anubisblade", "pharaohfire", "blade", 1, "textures/item/anubisblade_runes.png"), DWARF = blade("Runeblade", "dwarffire", "blade", 1, "textures/item/runeblade_runes.png"), PHOENIX = blade("Rebirth", "phoenixfire", "blade", 1, "textures/item/rebirth_runes.png"), TITAN = blade("Titanblade", "titanfire", "blade", 1, "textures/item/titanblade_runes.png"), DRUID = blade("Elderthorn", "druidwood", "blade", 1, "textures/item/elderthorn_runes.png"), SOUL = blade("Soulbrand", "soulfire", "blade", 1, "textures/item/soulbrand_hilt.png"),
        FANG = fang("Frostfang", "caliburn"), EMBER_FANG = fang("Emberfang", "emberfire"), VENOM_FANG = fang("Venomfang", "venomfire"), VOID_FANG = fang("Voidfang", "voidfire", "voidfang", "bow_0_lite"), LIGHT_FANG = fang("Dawnstring", "celestialfire"), SUN_FANG = fang("Solarbow", "solarfire", "apollon"), MOON_FANG = fang("Moonstring", "lunarfire"), HELL_FANG = fang("Cinderstring", "hellfire"), DRAKE_FANG = fang("Infernodrake", "drakefire"), OCEAN_FANG = fang("Tidalstring", "oceanfire"), CRYPT_FANG = fang("Wraithstring", "cryptfire"), FALLEN_FANG = fang("Ravenstring", "fallenfire"), CRIMSON_FANG = fang("Veinstring", "crimsonfire"), WARLORD_FANG = fang("Wavestring", "warlordfire"), PHARAOH_FANG = fang("Nilestring", "pharaohfire"), DWARF_FANG = fang("Runestring", "dwarffire"), PHOENIX_FANG = fang("Firebird", "phoenixfire"), TITAN_FANG = fang("Crystalstring", "titanfire"), DRUID_FANG = fang("Vinestring", "druidwood"), DRACOLICH = fang("Dracolich", "dracofire"), THUNDERWYRN = fang("Thunderwyrn", "thunderfire"), MAGMAWYRM = fang("Magmawyrm", "magmafire"), SANQUINEDRAGON = fang("Sanquinedragon", "bloodfire"), SOUL_FANG = fang("Soulstring", "soulfire", "soulstring", "bow_0_lite"), SOULWYRM = fang("Soulwyrm", "soulwyrmfire", "soulwyrm", "bow_0_held"), PIERCE = pierce("Frostpiercer", "caliburn"), EMBER_PIERCE = pierce("Emberpiercer", "emberfire"), VENOM_PIERCE = pierce("Venompiercer", "venomfire"), VOID_PIERCE = pierce("Voidpiercer", "voidfire", "stock_lite"), LIGHT_PIERCE = pierce("Sunpiercer", "celestialfire"), SUN_PIERCE = pierce("Sunshot", "solarfire"), MOON_PIERCE = pierce("Moonshot", "lunarfire"), HELL_PIERCE = pierce("Infernalbolt", "hellfire"), DRAKE_PIERCE = pierce("Drakebolt", "drakefire"), OCEAN_PIERCE = pierce("Tidebolt", "oceanfire"), CRYPT_PIERCE = pierce("Cryptbolt", "cryptfire"), FALLEN_PIERCE = pierce("Fallenbolt", "fallenfire"), CRIMSON_PIERCE = pierce("Crimsonbolt", "crimsonfire"), WARLORD_PIERCE = pierce("Shogunbolt", "warlordfire"), PHARAOH_PIERCE = pierce("Scarabbolt", "pharaohfire"), DWARF_PIERCE = pierce("Stonebolt", "dwarffire"), PHOENIX_PIERCE = pierce("Phoenixbolt", "phoenixfire"), TITAN_PIERCE = pierce("Shardbolt", "titanfire"), DRUID_PIERCE = pierce("Thornbolt", "druidwood"), SOUL_PIERCE = pierce("Soulbolt", "soulfire", "stock_lite"),
        BASTION = blade("Bastionbrand", "bastionfire", "blade", 1, "textures/item/bastionbrand_hilt.png"), INK = blade("Inkbrand", "inkfire", "blade", 1, "textures/item/inkbrand_hilt.png"), JESTER = blade("Jesterbrand", "jesterfire", "blade", 1, "textures/item/jesterbrand_hilt.png"), CHITIN = blade("Chitinbrand", "chitinfire", "blade", 1, "textures/item/chitinbrand_hilt.png"), PALADIN = blade("Paladinbrand", "paladinfire", "blade", 1, "textures/item/paladinbrand_hilt.png"), OATH = blade("Oathkeeper", "oathfire", "blade", 1, "textures/item/oathkeeper_lite.png"),
        BASTION_FANG = fang("Bastionstring", "bastionfire", "bastionstring", "bow_0_lite"), INK_FANG = fang("Inkstring", "inkfire", "inkstring", "bow_0_lite"), JESTER_FANG = fang("Jesterstring", "jesterfire", "jesterstring", "bow_0_lite"), CHITIN_FANG = fang("Chitinstring", "chitinfire", "chitinstring", "bow_0_lite"), PALADIN_FANG = fang("Paladinstring", "paladinfire", "paladinstring", "bow_0_lite"), OATH_FANG = fang("Oathstring", "oathfire", "oathstring", "bow_0_lite"),
        BASTION_PIERCE = pierce("Bastionbolt", "bastionfire", "stock_lite"), INK_PIERCE = pierce("Inkbolt", "inkfire", "stock_lite"), JESTER_PIERCE = pierce("Jesterbolt", "jesterfire", "stock_lite"), CHITIN_PIERCE = pierce("Chitinbolt", "chitinfire", "stock_lite"), PALADIN_PIERCE = pierce("Paladinbolt", "paladinfire", "stock_lite"),
        LEGION = blade("Legionbrand", "legionfire", "blade", 1, "textures/item/legionbrand_hilt.png"), RAJAH = blade("Rajahbrand", "rajahfire", "blade", 1, "textures/item/rajahbrand_hilt.png"), VIKING = blade("Vikingbrand", "vikingfire", "blade", 1, "textures/item/vikingbrand_hilt.png"), SULTAN = blade("Sultanbrand", "sultanfire", "blade", 1, "textures/item/sultanbrand_hilt.png"), CYBER = blade("Cyberbrand", "cyberfire", "blade", 1, "textures/item/cyberbrand_hilt.png"),
        LEGION_FANG = fang("Legionstring", "legionfire", "legionstring", "bow_0_lite"), RAJAH_FANG = fang("Rajahstring", "rajahfire", "rajahstring", "bow_0_lite"), VIKING_FANG = fang("Vikingstring", "vikingfire", "vikingstring", "bow_0_lite"), SULTAN_FANG = fang("Sultanstring", "sultanfire", "sultanstring", "bow_0_lite"), CYBER_FANG = fang("Cyberstring", "cyberfire", "cyberstring", "bow_0_lite"),
        LEGION_PIERCE = pierce("Legionbolt", "legionfire", "stock_lite"), RAJAH_PIERCE = pierce("Rajahbolt", "rajahfire", "stock_lite"), VIKING_PIERCE = pierce("Vikingbolt", "vikingfire", "stock_lite"), SULTAN_PIERCE = pierce("Sultanbolt", "sultanfire", "stock_lite"), CYBER_PIERCE = pierce("Cyberbolt", "cyberfire", "stock_lite"),
        NOMAD = blade("Nomadbrand", "nomadfire", "blade", 1, "textures/item/nomadbrand_hilt.png"), SPARTA = blade("Spartabrand", "spartafire", "blade", 1, "textures/item/spartabrand_hilt.png"), SAMURAI = blade("Samuraibrand", "samuraifire", "blade", 1, "textures/item/samuraibrand_hilt.png"), ATHENA = blade("Athenabrand", "athenafire", "blade", 1, "textures/item/athenabrand_hilt.png"),
        NOMAD_FANG = fang("Nomadstring", "nomadfire", "nomadstring", "bow_0_lite"), SPARTA_FANG = fang("Spartastring", "spartafire", "spartastring", "bow_0_lite"), SAMURAI_FANG = fang("Samuraistring", "samuraifire", "samuraistring", "bow_0_lite"), ATHENA_FANG = fang("Athenastring", "athenafire", "athenastring", "bow_0_lite"),
        NOMAD_PIERCE = pierce("Nomadbolt", "nomadfire", "stock_lite"), SPARTA_PIERCE = pierce("Spartabolt", "spartafire", "stock_lite"), SAMURAI_PIERCE = pierce("Samuraibolt", "samuraifire", "stock_lite"), ATHENA_PIERCE = pierce("Athenabolt", "athenafire", "stock_lite");
    private static final List<Ignition> ALL = List.of(FIRE, FROST, EMBER, VENOM, VOID, LIGHT, SUN, MOON, HELL, DRAKE, OCEAN, CRYPT, FALLEN, CRIMSON, WARLORD, PHARAOH, DWARF, PHOENIX, TITAN, DRUID, SOUL, FANG, EMBER_FANG, VENOM_FANG, VOID_FANG, LIGHT_FANG, SUN_FANG, MOON_FANG, HELL_FANG, DRAKE_FANG, OCEAN_FANG, CRYPT_FANG, FALLEN_FANG, CRIMSON_FANG, WARLORD_FANG, PHARAOH_FANG, DWARF_FANG, PHOENIX_FANG, TITAN_FANG, DRUID_FANG, DRACOLICH, THUNDERWYRN, MAGMAWYRM, SANQUINEDRAGON, SOUL_FANG, SOULWYRM, PIERCE, EMBER_PIERCE, VENOM_PIERCE, VOID_PIERCE, LIGHT_PIERCE, SUN_PIERCE, MOON_PIERCE, HELL_PIERCE, DRAKE_PIERCE, OCEAN_PIERCE, CRYPT_PIERCE, FALLEN_PIERCE, CRIMSON_PIERCE, WARLORD_PIERCE, PHARAOH_PIERCE, DWARF_PIERCE, PHOENIX_PIERCE, TITAN_PIERCE, DRUID_PIERCE, SOUL_PIERCE,
        BASTION, INK, JESTER, CHITIN, PALADIN, OATH, BASTION_FANG, INK_FANG, JESTER_FANG, CHITIN_FANG, PALADIN_FANG, OATH_FANG, BASTION_PIERCE, INK_PIERCE, JESTER_PIERCE, CHITIN_PIERCE, PALADIN_PIERCE,
        LEGION, RAJAH, VIKING, SULTAN, CYBER, LEGION_FANG, RAJAH_FANG, VIKING_FANG, SULTAN_FANG, CYBER_FANG, LEGION_PIERCE, RAJAH_PIERCE, VIKING_PIERCE, SULTAN_PIERCE, CYBER_PIERCE,
        NOMAD, SPARTA, SAMURAI, ATHENA, NOMAD_FANG, SPARTA_FANG, SAMURAI_FANG, ATHENA_FANG, NOMAD_PIERCE, SPARTA_PIERCE, SAMURAI_PIERCE, ATHENA_PIERCE);
    private final String name;
    private final Predicate<ItemStack> kind;
    private final List<Identifier> models;
    private final float light, fade;
    private final Identifier texture;
    public boolean packLoaded;
    private final Flame own = new Flame();

    /** Entry point only; the effects themselves are the constants above. */
    public Ignition() { this(null, null, List.of(), 1, 1, null); }

    private static Ignition blade(String name, String mod, String models, int first, String texture) {
        return new Ignition(name, s -> s.is(ItemTags.SWORDS), models(mod, models, first, STEPS), LIGHT_MS, FADE_MS, Identifier.withDefaultNamespace(texture));
    }
    private static Ignition fang(String name, String mod) { return fang(name, mod, name.toLowerCase(Locale.ROOT)); }
    private static Ignition fang(String name, String mod, String space) { return fang(name, mod, space, "bow"); }
    private static Ignition fang(String name, String mod, String space, String texture) {
        return new Ignition(name, s -> s.is(Items.BOW), models(mod, "fang", 1, FANG_STEPS), FANG_LIGHT_MS, FANG_FADE_MS, Identifier.fromNamespaceAndPath(space, "textures/item/" + texture + ".png"));
    }
    private static Ignition pierce(String name, String mod) { return pierce(name, mod, "body"); }
    private static Ignition pierce(String name, String mod, String texture) {
        return new Ignition(name, s -> s.is(Items.CROSSBOW), models(mod, "pierce", 1, PIERCE_STEPS), PIERCE_LIGHT_MS, PIERCE_FADE_MS, Identifier.fromNamespaceAndPath(name.toLowerCase(Locale.ROOT), "textures/item/" + texture + ".png"));
    }

    private Ignition(String name, Predicate<ItemStack> kind, List<Identifier> models, float light, float fade, Identifier texture) {
        this.name = name;
        this.kind = kind;
        this.models = models;
        this.light = light;
        this.fade = fade;
        this.texture = texture;
    }

    private static List<Identifier> models(String mod, String name, int first, int count) {
        return IntStream.range(first, first + count).mapToObj(i -> Identifier.fromNamespaceAndPath(mod, (name + "_%02d").formatted(i))).toList();
    }

    @Override public void onInitializeClient() {
        var key = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.caliburn.ignite", InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            for (var effect : ALL)
                if (!effect.packLoaded || client.player.tickCount % 20 == 0) effect.packLoaded = client.getResourceManager().getResource(effect.texture).isPresent();
            while (key.consumeClick()) {
                var effect = effect(client.player.getMainHandItem());
                if (effect == null) effect = effect(client.player.getOffhandItem());
                if (effect != null && effect.packLoaded) effect.toggle();
            }
        });
    }

    private static Ignition effect(ItemStack stack) {
        var name = stack.getCustomName();
        if (name == null) return null;
        for (var effect : ALL) if (effect.name.equals(name.getString()) && effect.kind.test(stack)) return effect;
        return null;
    }

    public void toggle() {
        light(own, !own.burning);
        Others.changed();
    }

    private void light(Flame flame, boolean on) { flame.light(on, clock.getAsLong(), light, fade); }

    /** Names of the effects this player has switched on. */
    static List<String> lit() { return ALL.stream().filter(e -> e.own.burning).map(e -> e.name).toList(); }

    /** Lights the named effects of another player and puts the others out. */
    static void light(Map<Ignition, Flame> flames, Set<String> names) {
        for (var effect : ALL) {
            boolean on = names.contains(effect.name);
            if (on || flames.containsKey(effect)) effect.light(flames.computeIfAbsent(effect, e -> new Flame()), on);
        }
    }

    /** Model to draw for a stack. A fully burning sword keeps the resource pack's own Caliburn. */
    public static Object model(Object original, ItemStack stack, ItemOwner owner) {
        if (original == null) return original;
        var effect = effect(stack);
        if (effect == null || !effect.packLoaded) return original;
        var holder = owner == null ? null : owner.asLivingEntity();
        var client = Minecraft.getInstance();
        // Weapons of mobs and of players who have not told their effects stay as the pack shows them.
        var flame = holder == null || client != null && holder == client.player ? effect.own : Others.weapon(holder, effect);
        if (flame == null) return original;
        int count = effect.models.size(), step = (int) (flame.advance(clock.getAsLong(), effect.light, effect.fade) * count);
        // Caliburn burns in the pack and goes out here; the others rest in the pack and burn here.
        if (effect.name.startsWith(FIRE.name)) return step >= count ? original : effect.models.get(step);
        return step == 0 ? original : effect.models.get(step - 1);
    }
}
