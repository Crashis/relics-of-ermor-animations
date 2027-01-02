package cz.sturc.caliburn;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Effects around the worn armour of every set in OUTFITS, switched with a key. Every worn piece brings its own part. Visual only. */
public final class ArmorFx implements ClientModInitializer {
    public static final float LIGHT_MS = 2600, FADE_MS = 1300;
    /** Farther than this many blocks the effects of other players are not drawn. */
    private static final int RANGE = 48;
    private static final int BRIGHT = 0xF000F0;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Name of the effect, namespace of the armour in the pack, names of helmet, chestplate, leggings and boots. */
    public record Outfit(String name, String space, List<String> pieces) {
        public Identifier probe() { return Identifier.fromNamespaceAndPath(space, "models/item/" + pieces.get(1).toLowerCase(java.util.Locale.ROOT) + ".json"); }
    }
    public static final List<Outfit> OUTFITS = List.of(
        new Outfit("celestial", "celestialarmor", List.of("Seraphcrown", "Dawnheart", "Skyguard", "Skywalker")),
        new Outfit("fallen", "fallenarmor", List.of("Fallencrown", "Fallenheart", "Fallenguard", "Fallenwalker")),
        new Outfit("soul", "soulfirearmor", List.of("Soulcrown", "Soulheart", "Soulguard", "Soulwalker")),
        new Outfit("frost", "frostarmor", List.of("Frostcrown", "Frostguard", "Frostgreaves", "Frostboots")),
        new Outfit("void", "voidarmor", List.of("Voidcrown", "Voidheart", "Voidguard", "Voidwalker")),
        new Outfit("ember", "emberarmor", List.of("Embercrown", "Emberheart", "Emberguard", "Emberwalker")),
        new Outfit("venom", "venomarmor", List.of("Venomcrown", "Venomheart", "Venomguard", "Venomwalker")),
        new Outfit("solar", "solararmor", List.of("Solarcrown", "Solarheart", "Solarguard", "Sunwalker")),
        new Outfit("lunar", "lunararmor", List.of("Moonveil", "Lunarheart", "Moonguard", "Moonwalker")),
        new Outfit("hell", "hellarmor", List.of("Hellcrown", "Furnaceheart", "Hellguard", "Ashwalker")),
        new Outfit("drake", "drakearmor", List.of("Dragonlord", "Wyrmheart", "Emberscale", "Flameclaw")),
        new Outfit("ocean", "oceanarmor", List.of("Abyssal Crown", "Oceanheart", "Reefguard", "Seaborn")),
        new Outfit("crypt", "cryptarmor", List.of("Cryptlord", "Soulcage", "Boneguard", "Gravewalker")),
        new Outfit("crimson", "crimsonarmor", List.of("Crimsoncrown", "Crimsonheart", "Crimsonguard", "Crimsonwalker")),
        new Outfit("warlord", "warlordarmor", List.of("Onicrown", "Shogunheart", "Shogunguard", "Roninwalker")),
        new Outfit("pharaoh", "pharaoharmor", List.of("Anubiscrown", "Pharaohheart", "Pharaohguard", "Sandwalker")),
        new Outfit("dwarf", "dwarfarmor", List.of("Dwarfcrown", "Dwarfheart", "Dwarfguard", "Forgewalker")),
        new Outfit("phoenix", "phoenixarmor", List.of("Phoenixcrown", "Phoenixheart", "Phoenixguard", "Dawnwalker")),
        new Outfit("titan", "titanarmor", List.of("Titancrown", "Titanheart", "Titanguard", "Titanwalker")),
        new Outfit("druid", "druidarmor", List.of("Antlercrown", "Oakheart", "Barkguard", "Mosswalker")),
        new Outfit("bastion", "bastionarmor", List.of("Bastioncrown", "Bastionheart", "Bastionguard", "Bastionwalker")),
        new Outfit("ink", "inkarmor", List.of("Inkcrown", "Inkheart", "Inkguard", "Inkwalker")),
        new Outfit("jester", "jesterarmor", List.of("Jestercrown", "Jesterheart", "Jesterguard", "Jesterwalker")),
        new Outfit("chitin", "chitinarmor", List.of("Chitincrown", "Chitinheart", "Chitinguard", "Chitinwalker")),
        new Outfit("paladin", "paladinarmor", List.of("Paladincrown", "Paladinheart", "Paladinguard", "Paladinwalker")),
        new Outfit("legion", "legionarmor", List.of("Legioncrown", "Legionheart", "Legionguard", "Legionwalker")),
        new Outfit("rajah", "rajaharmor", List.of("Rajahcrown", "Rajahheart", "Rajahguard", "Rajahwalker")),
        new Outfit("viking", "vikingarmor", List.of("Vikingcrown", "Vikingheart", "Vikingguard", "Vikingwalker")),
        new Outfit("sultan", "sultanarmor", List.of("Sultancrown", "Sultanheart", "Sultanguard", "Sultanwalker")),
        new Outfit("cyber", "cyberarmor", List.of("Cybercrown", "Cyberheart", "Cyberguard", "Cyberwalker")),
        new Outfit("nomad", "nomadarmor", List.of("Nomadcrown", "Nomadheart", "Nomadguard", "Nomadwalker")),
        new Outfit("sparta", "spartaarmor", List.of("Spartacrown", "Spartaheart", "Spartaguard", "Spartawalker")),
        new Outfit("samurai", "samuraiarmor", List.of("Samuraicrown", "Samuraiheart", "Samuraiguard", "Samuraiwalker")),
        new Outfit("athena", "athenaarmor", List.of("Athenacrown", "Athenaheart", "Athenaguard", "Athenawalker")));

    /** Flat pictures of one part: x0 y0 z0 x1 y1 z1 u0 v0 u1 v1 for each, and the axis they are square to. All frames lie on one texture. */
    public record Mesh(Identifier texture, int w, int h, int cols, int rows, int frames, float[][] quads, int[] axes) { }
    /** A mesh, the piece of armour and the bone it belongs to, when it grows and how it moves. */
    public record Part(Mesh mesh, int slot, String bone, float from, float to, float at, char[] kinds, float[][] moves) { }

    public static LongSupplier clock = Util::getMillis;
    private static final Map<String, List<Part>> EFFECTS = new HashMap<>();
    public static final boolean[] PRESENT = new boolean[OUTFITS.size()];
    public static final Flame OWN = new Flame();

    @Override public void onInitializeClient() {
        var key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.caliburn.armor", InputConstants.KEY_C, KeyMapping.Category.GAMEPLAY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) { OWN.reset(); return; }
            while (key.consumeClick()) {
                look(client);
                if (OWN.burning || worn(client)) toggle();
            }
            if (client.player.tickCount % 20 == 0 && (OWN.burning || Others.armorLit())) look(client);
        });
    }

    /** The effects belong to the armour of the resource pack, so they wait until it is there. */
    private static void look(Minecraft client) {
        for (int i = 0; i < PRESENT.length; i++) PRESENT[i] = client.getResourceManager().getResource(OUTFITS.get(i).probe()).isPresent();
    }

    private static boolean worn(Minecraft client) {
        for (int slot = 0; slot < SLOTS.length; slot++) if (outfit(client.player.getItemBySlot(SLOTS[slot]), slot) >= 0) return true;
        return false;
    }

    /** Number of the set a piece in this place belongs to, or -1. */
    public static int outfit(ItemStack stack, int slot) {
        var name = stack.getCustomName();
        if (name == null) return -1;
        var text = name.getString();
        for (int i = 0; i < PRESENT.length; i++) if (PRESENT[i] && OUTFITS.get(i).pieces().get(slot).equals(text)) return i;
        return -1;
    }

    public static void toggle() {
        OWN.light(!OWN.burning, clock.getAsLong(), LIGHT_MS, FADE_MS);
        Others.changed();
    }

    /** Called after the armour of a humanoid has been drawn. */
    public static void render(AvatarRenderState state, HumanoidModel<?> model, PoseStack pose, SubmitNodeCollector nodes) {
        var client = Minecraft.getInstance();
        if (client.player == null || state.isInvisible || state.isSpectator || state.isBaby) return;
        boolean own = state.id == client.player.getId();
        if (!own && state.distanceToCameraSq > RANGE * RANGE) return;
        if (!((own ? client.player : client.player.level().getEntity(state.id)) instanceof Player wearer)) return;
        var flame = own ? OWN : Others.armor(wearer);
        if (flame == null || flame.rests()) return;
        var worn = new ItemStack[SLOTS.length];
        for (int slot = 0; slot < worn.length; slot++) worn[slot] = wearer.getItemBySlot(SLOTS[slot]);
        draw(flame, worn, state, model, pose, nodes);
    }

    /** Draws the parts of the worn pieces: helmet, chestplate, leggings, boots. */
    public static void draw(Flame flame, ItemStack[] worn, AvatarRenderState state, HumanoidModel<?> model, PoseStack pose, SubmitNodeCollector nodes) {
        long now = clock.getAsLong();
        float grown = flame.advance(now, LIGHT_MS, FADE_MS);
        if (grown == 0) return;
        double time = (now - flame.started) / 1000.0;
        float walk = Math.clamp(state.walkAnimationSpeed, 0f, 1f);
        boolean stands = !state.isVisuallySwimming && !state.isFallFlying && !state.isPassenger && !state.isAutoSpinAttack && state.bedOrientation == null;
        // The model hangs upside down; all planes are lit as if they looked up, so they shine evenly.
        var up = pose.last().transformNormal(0, -1, 0, new Vector3f());
        for (int slot = 0; slot < SLOTS.length; slot++) {
            int outfit = outfit(worn[slot], slot);
            if (outfit < 0) continue;
            for (var part : effect(OUTFITS.get(outfit).name())) {
                if (part.slot != slot || !stands && part.bone.equals("ground")) continue;
                var moved = matrix(part, grown, time, walk);
                if (moved == null) continue;
                pose.pushPose();
                try {
                    hold(part.bone, model, pose);
                    pose.mulPose(moved);
                    submit(part, time, up, pose, nodes);
                } finally {
                    pose.popPose();
                }
            }
        }
    }

    /** From the model to the space of the parts: 1/16 block, 8 8 8 the middle of the torso, y up and z ahead. */
    private static void hold(String bone, HumanoidModel<?> model, PoseStack pose) {
        ModelPart part = switch (bone) { case "head" -> model.head; case "body" -> model.body; case "right_leg" -> model.rightLeg; case "left_leg" -> model.leftLeg; default -> null; };
        if (part == null) pose.translate(0, 6 / 16f, 0);
        else {
            part.translateAndRotate(pose);
            var rest = part.getInitialPose();
            pose.translate(-rest.x() / 16f, (6 - rest.y()) / 16f, -rest.z() / 16f);
        }
        pose.rotateDegrees(Axis.XP, 180);
        pose.translate(-.5f, -.5f, -.5f);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
    }

    private static void submit(Part part, double time, Vector3f up, PoseStack pose, SubmitNodeCollector nodes) {
        var mesh = part.mesh;
        int frame = frame(part, time);
        float u = frame % mesh.cols * mesh.w, v = frame / mesh.cols * mesh.h, w = mesh.w * mesh.cols, h = mesh.h * mesh.rows;
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(mesh.texture), (at, out) -> {
            boolean flat = RenderSystem.getProjectionType() == ProjectionType.ORTHOGRAPHIC;
            for (int i = 0; i < mesh.quads.length; i++) {
                var q = mesh.quads[i];
                float u0 = (u + q[6]) / w, v0 = (v + q[7]) / h, u1 = (u + q[8]) / w, v1 = (v + q[9]) / h;
                // The second corner goes along x, or along z for planes square to x; the third adds y, or z for lying planes.
                boolean side = mesh.axes[i] == 0, lying = mesh.axes[i] == 1;
                float x1 = side ? q[0] : q[3], z1 = side ? q[5] : q[2], y3 = lying ? q[1] : q[4], z3 = lying ? q[5] : q[2];
                // The game lights the back of a plane as if it looked the other way, so the corners go round towards the viewer.
                boolean seen = seen(at.pose(), flat, q, x1, z1, y3, z3);
                corner(out, at, up, q[0], q[1], q[2], u0, v0);
                if (seen) corner(out, at, up, x1, q[1], z1, u1, v0); else corner(out, at, up, q[0], y3, z3, u0, v1);
                corner(out, at, up, q[3], q[4], q[5], u1, v1);
                if (seen) corner(out, at, up, q[0], y3, z3, u0, v1); else corner(out, at, up, x1, q[1], z1, u1, v0);
            }
        });
    }

    /** Whether the corners of a plane go round to the left for the viewer, who is at 0 0 0, or in the inventory far away along z, where the picture is upside down. */
    public static boolean seen(Matrix4f at, boolean flat, float[] q, float x1, float z1, float y3, float z3) {
        var a = at.transformPosition(q[0], q[1], q[2], new Vector3f());
        var b = at.transformPosition(x1, q[1], z1, new Vector3f()).sub(a);
        var c = at.transformPosition(q[0], y3, z3, new Vector3f()).sub(a);
        var out = b.cross(c);
        return flat ? out.z <= 0 : out.dot(a) <= 0;
    }

    private static void corner(VertexConsumer out, PoseStack.Pose at, Vector3f up, float x, float y, float z, float u, float v) {
        out.addVertex(at, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(BRIGHT).setNormal(up.x, up.y, up.z);
    }

    public static int frame(Part part, double time) { return (int) ((time / 1.6 + part.at) % 1 * part.mesh.frames); }

    /** Where a part is; null while it has not begun to grow. Same as motion.cjs, which draws the previews. */
    public static Matrix4f matrix(Part part, float progress, double time, float walk) {
        float x = Math.clamp((progress - part.from) / (part.to - part.from), 0f, 1f);
        if (x <= 0) return null;
        float back = x - 1, unfolded = 1 + 2.2f * back * back * back + 1.2f * back * back, s = Math.min(1, x * 1.35f), size = s * s * (3 - 2 * s);
        var m = new Matrix4f();
        for (int i = 0; i < part.kinds.length; i++) {
            var o = part.moves[i];
            switch (part.kinds[i]) {
                case 't' -> m.translate(o[0], o[1], o[2]);
                case 'b' -> { float d = o[1] * wave(o[2] * time + o[3]); m.translate(o[0] == 0 ? d : 0, o[0] == 1 ? d : 0, o[0] == 2 ? d : 0); }
                case 'r' -> {
                    float a = (float) Math.toRadians(o[1] + o[2] * (1 + o[7] * walk) * wave(o[3] * time + o[4]) + 360 * (o[5] * time % 1) + o[6] * (1 - unfolded));
                    if (o[0] == 0) m.rotateX(a); else if (o[0] == 1) m.rotateY(a); else m.rotateZ(a);
                }
                case 's' -> m.scale(o[0] + (1 - o[0]) * size);
                case 'z' -> m.scale(o[0]);
                case 'm' -> m.scale(-1, 1, 1);
                default -> throw new IllegalStateException("move " + part.kinds[i]);
            }
        }
        return m;
    }

    private static float wave(double turns) { return (float) Math.sin(2 * Math.PI * (turns % 1)); }

    private static List<Part> effect(String name) {
        return EFFECTS.computeIfAbsent(name, n -> {
            try { return load(n); }
            catch (IOException | RuntimeException e) { System.err.println("Relics of Ermor: the armour effect " + n + " cannot be read: " + e); return List.of(); }
        });
    }

    /** Reads an effect out of this mod. */
    public static List<Part> load(String name) throws IOException {
        JsonObject root;
        try (var in = ArmorFx.class.getResourceAsStream("/assets/armorfx/effects/" + name + ".json")) {
            if (in == null) throw new IOException("missing");
            root = JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var meshes = new HashMap<String, Mesh>();
        for (var e : root.getAsJsonObject("meshes").entrySet()) {
            var m = e.getValue().getAsJsonObject();
            var list = m.getAsJsonArray("quads");
            var quads = new float[list.size()][];
            var axes = new int[quads.length];
            for (int i = 0; i < quads.length; i++) { var q = numbers(list.get(i).getAsJsonArray(), 0); axes[i] = (int) q[0]; quads[i] = Arrays.copyOfRange(q, 1, 11); }
            meshes.put(e.getKey(), new Mesh(Identifier.fromNamespaceAndPath("armorfx", "textures/" + name + "/" + e.getKey() + ".png"),
                m.get("w").getAsInt(), m.get("h").getAsInt(), m.get("cols").getAsInt(), m.get("rows").getAsInt(), m.get("frames").getAsInt(), quads, axes));
        }
        var parts = new java.util.ArrayList<Part>();
        for (var e : root.getAsJsonArray("parts")) {
            var p = e.getAsJsonObject();
            var ops = p.getAsJsonArray("ops");
            var kinds = new char[ops.size()];
            var moves = new float[kinds.length][];
            for (int i = 0; i < kinds.length; i++) { var o = ops.get(i).getAsJsonArray(); kinds[i] = o.get(0).getAsString().charAt(0); moves[i] = numbers(o, 1); }
            parts.add(new Part(meshes.get(p.get("mesh").getAsString()), List.of("head", "chest", "legs", "feet").indexOf(p.get("slot").getAsString()), p.get("bone").getAsString(),
                p.get("from").getAsFloat(), p.get("to").getAsFloat(), p.get("at").getAsFloat(), kinds, moves));
        }
        return List.copyOf(parts);
    }

    private static float[] numbers(JsonArray list, int first) {
        var out = new float[list.size() - first];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i + first).getAsFloat();
        return out;
    }
}
