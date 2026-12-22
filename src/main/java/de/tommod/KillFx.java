package de.tommod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Effekte, wenn jemand stirbt. */
public final class KillFx {
    enum Kind {
        RINGS("Ringe", 30), ANGEL("Engel", 70), BEAM("Lichtsäule", 35), SOULS("Seelen", 50),
        SPIRAL("Spirale", 40), FIREWORK("Feuerwerk", 4), SHATTER("Zerfall", 40);

        final String label;
        final int ticks;

        Kind(String label, int ticks) {
            this.label = label;
            this.ticks = ticks;
        }
    }

    static final String[] COLOR_NAMES = {"Weiß", "Blau", "Lila", "Rot", "Gold", "Cyan"};
    static final int[][] COLORS = {{255, 255, 255}, {60, 140, 255}, {160, 60, 255}, {255, 60, 70},
            {255, 200, 60}, {80, 220, 255}};

    static boolean enabled = true;
    static boolean playersOnly = true;
    static int color = 0;
    static final boolean[] on = {true, true, false, false, false, false, false};

    private record Fx(Kind kind, long start, Object level, double x, double y, double z, double height,
                      TotemPop.Ghost ghost) {
    }

    private static final List<Fx> running = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private KillFx() {
    }

    public static void onDeath(LivingEntity victim) {
        if (!enabled || (playersOnly && !(victim instanceof Player))) {
            return;
        }
        TotemPop.Ghost ghost = victim instanceof AbstractClientPlayer player
                ? TotemPop.snap(player, victim.getX(), victim.getY(), victim.getZ(), player.yBodyRot) : null;
        spawn(victim.level(), victim.getX(), victim.getY(), victim.getZ(), victim.getBbHeight(), ghost);
    }

    static void test(Minecraft client) {
        double yaw = Math.toRadians(client.player.getYRot());
        TotemPop.Ghost ghost = TotemPop.snap(client.player, client.player.getX() - Math.sin(yaw) * 4,
                client.player.getY(), client.player.getZ() + Math.cos(yaw) * 4, client.player.getYRot() + 180);
        spawn(client.level, ghost.x(), ghost.y(), ghost.z(), 1.8, ghost);
    }

    private static void spawn(Object level, double x, double y, double z, double height, TotemPop.Ghost ghost) {
        long now = System.currentTimeMillis();
        for (Kind kind : Kind.values()) {
            // Engel und Zerfall brauchen eine Spielerfigur
            boolean needsGhost = kind == Kind.ANGEL || kind == Kind.SHATTER;
            if (on[kind.ordinal()] && (!needsGhost || ghost != null)) {
                running.add(new Fx(kind, now, level, x, y, z, height, ghost));
            }
        }
        while (running.size() > 40) {
            running.remove(0);
        }
    }

    private static double age(Fx fx, long now) {
        return (now - fx.start()) / 50.0;
    }

    /** Partikel-Effekte, einmal pro Tick. */
    static void tick(Minecraft client) {
        if (running.isEmpty() || client.level == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Fx fx : running) {
            double age = age(fx, now);
            if (fx.level() != client.level || age >= fx.kind().ticks) {
                continue;
            }
            switch (fx.kind()) {
                case SOULS -> {
                    for (int i = 0; i < 2; i++) {
                        client.level.addParticle(ParticleTypes.SOUL,
                                fx.x() + (RANDOM.nextDouble() - 0.5) * 0.8, fx.y() + RANDOM.nextDouble() * fx.height(),
                                fx.z() + (RANDOM.nextDouble() - 0.5) * 0.8, 0, 0.06, 0);
                    }
                }
                case SPIRAL -> {
                    for (int strand = 0; strand < 2; strand++) {
                        double angle = age * 0.55 + strand * Math.PI;
                        client.level.addParticle(ParticleTypes.END_ROD, fx.x() + Math.cos(angle) * 0.7,
                                fx.y() + age * 0.09, fx.z() + Math.sin(angle) * 0.7, 0, 0.02, 0);
                    }
                }
                case FIREWORK -> {
                    if (age < 1.5 && !burst(fx)) {
                        for (int i = 0; i < 70; i++) {
                            double a = RANDOM.nextDouble() * Math.PI * 2;
                            double b = Math.acos(2 * RANDOM.nextDouble() - 1);
                            double speed = 0.15 + RANDOM.nextDouble() * 0.25;
                            client.level.addParticle(ParticleTypes.FIREWORK, fx.x(), fx.y() + fx.height() / 2, fx.z(),
                                    Math.sin(b) * Math.cos(a) * speed, Math.cos(b) * speed, Math.sin(b) * Math.sin(a) * speed);
                        }
                        bursted.add(fx);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static final List<Fx> bursted = new ArrayList<>();

    private static boolean burst(Fx fx) {
        return bursted.contains(fx);
    }

    static void render(WorldRenderContext context) {
        if (running.isEmpty()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        running.removeIf(fx -> fx.level() != client.level || age(fx, now) >= fx.kind().ticks);
        bursted.removeIf(fx -> !running.contains(fx));
        if (!enabled) {
            return;
        }
        int[] rgb = COLORS[color];
        for (Fx fx : running) {
            double age = age(fx, now);
            float fade = (float) Math.max(0, 1 - age / fx.kind().ticks);
            switch (fx.kind()) {
                case RINGS -> {
                    for (int ring = 0; ring < 2; ring++) {
                        double local = age - ring * 7;
                        if (local < 0 || local > 24) {
                            continue;
                        }
                        double radius = 0.3 + local * 0.24;
                        float a = (float) (1 - local / 24);
                        annulus(context, fx, fx.y() + 0.06, radius, 0.22, rgb, a * 0.9f);
                        annulus(context, fx, fx.y() + 0.05, radius - 0.2, 0.62, rgb, a * 0.3f);
                    }
                }
                case ANGEL -> {
                    double rise = age * 0.05 + age * age * 0.0012;
                    float a = (float) Math.min(0.75, fade * 1.2);
                    TotemPop.drawSolid(context, fx.ghost(), new int[] {255, 255, 255, 255}, a, 0, rise);
                    // Heiligenschein
                    annulus(context, fx, fx.y() + rise + 2.15, 0.28, 0.07, new int[] {255, 225, 120}, a);
                }
                case BEAM -> {
                    double grow = Math.min(1, age / 3);
                    float width = (float) ((1 - age / fx.kind().ticks) * 0.45 * grow + 0.03);
                    column(context, fx, width, rgb, fade * 0.35f);
                    column(context, fx, width * 0.4f, new int[] {255, 255, 255}, fade * 0.8f);
                }
                case SHATTER -> {
                    float spread = (float) Math.min(2.8, age * 0.12);
                    TotemPop.drawSolid(context, fx.ghost(), new int[] {rgb[0], rgb[1], rgb[2], 255}, fade * 0.8f,
                            spread, 0);
                }
                default -> {
                }
            }
        }
    }

    private static int argb(int[] rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        return a << 24 | rgb[0] << 16 | rgb[1] << 8 | rgb[2];
    }

    /** Flacher Ring auf Höhe y, aus vielen kleinen Vierecken. */
    private static void annulus(WorldRenderContext context, Fx fx, double y, double radius, double width,
                                int[] rgb, float alpha) {
        if (alpha <= 0.01f || radius <= 0) {
            return;
        }
        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack pose = context.matrices();
        pose.pushPose();
        pose.translate(fx.x() - camera.x, y - camera.y, fx.z() - camera.z);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.debugFilledBox());
        int color = argb(rgb, alpha);
        double inner = Math.max(0, radius - width / 2);
        double outer = radius + width / 2;
        int steps = 48;
        for (int i = 0; i < steps; i++) {
            double a0 = i * Math.PI * 2 / steps;
            double a1 = (i + 1) * Math.PI * 2 / steps;
            buffer.addVertex(matrix, (float) (Math.cos(a0) * inner), 0, (float) (Math.sin(a0) * inner)).setColor(color);
            buffer.addVertex(matrix, (float) (Math.cos(a0) * outer), 0, (float) (Math.sin(a0) * outer)).setColor(color);
            buffer.addVertex(matrix, (float) (Math.cos(a1) * outer), 0, (float) (Math.sin(a1) * outer)).setColor(color);
            buffer.addVertex(matrix, (float) (Math.cos(a1) * inner), 0, (float) (Math.sin(a1) * inner)).setColor(color);
        }
        pose.popPose();
    }

    /** Senkrechte Säule nach oben. */
    private static void column(WorldRenderContext context, Fx fx, float half, int[] rgb, float alpha) {
        if (alpha <= 0.01f) {
            return;
        }
        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack pose = context.matrices();
        pose.pushPose();
        pose.translate(fx.x() - camera.x, fx.y() - camera.y, fx.z() - camera.z);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.debugFilledBox());
        int color = argb(rgb, alpha);
        float top = 40;
        float[][] corners = {{-half, -half}, {half, -half}, {half, half}, {-half, half}};
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i];
            float[] b = corners[(i + 1) % 4];
            buffer.addVertex(matrix, a[0], 0, a[1]).setColor(color);
            buffer.addVertex(matrix, b[0], 0, b[1]).setColor(color);
            buffer.addVertex(matrix, b[0], top, b[1]).setColor(color);
            buffer.addVertex(matrix, a[0], top, a[1]).setColor(color);
        }
        pose.popPose();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-killfx.properties");
    }

    static void load() {
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            p.load(reader);
        } catch (IOException ignored) {
            return; // noch nichts gespeichert
        }
        enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
        playersOnly = Boolean.parseBoolean(p.getProperty("playersOnly", "true"));
        try {
            color = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), COLORS.length);
        } catch (NumberFormatException ignored) {
            color = 0;
        }
        for (Kind kind : Kind.values()) {
            on[kind.ordinal()] = Boolean.parseBoolean(p.getProperty(kind.name(), "" + on[kind.ordinal()]));
        }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", "" + enabled);
        p.setProperty("playersOnly", "" + playersOnly);
        p.setProperty("color", "" + color);
        for (Kind kind : Kind.values()) {
            p.setProperty(kind.name(), "" + on[kind.ordinal()]);
        }
        try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            p.store(writer, "TomMod Kill Effects");
        } catch (IOException ignored) {
            // gilt dann nur bis zum Neustart
        }
    }
}
