package de.tommod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

/** Wer ein Totem hält, streckt den Arm hoch (nur Anzeige bei dir). */
public final class TotemHold {
    // Zähler für die Diagnose: /tommod totem
    public static final AtomicInteger SEEN = new AtomicInteger();
    public static final AtomicInteger FLAGGED = new AtomicInteger();
    public static final AtomicInteger HELD = new AtomicInteger();
    public static final AtomicInteger SETUP = new AtomicInteger();
    public static final AtomicInteger APPLIED = new AtomicInteger();

    private static boolean enabled = true;

    private TotemHold() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** @return {rechter Arm, linker Arm} */
    public static boolean[] arms(LivingEntity entity) {
        SEEN.incrementAndGet();
        if (!enabled) {
            return new boolean[] {false, false};
        }
        boolean main = entity.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
        boolean off = entity.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
        if (main || off) {
            HELD.incrementAndGet();
        }
        return new boolean[] {rightHanded ? main : off, rightHanded ? off : main};
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-totemhold.txt");
    }

    static void load() {
        try {
            String first = Files.readAllLines(file()).get(0).trim();
            enabled = !first.equals("false");
        } catch (IOException | IndexOutOfBoundsException ignored) {
            // bleibt an
        }
    }

    static void toggle() {
        enabled = !enabled;
        try {
            Files.writeString(file(), Boolean.toString(enabled));
        } catch (IOException ignored) {
            // gilt dann nur bis zum Neustart
        }
    }
}
