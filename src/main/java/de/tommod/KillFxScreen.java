package de.tommod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

class KillFxScreen extends BlueScreen {
    KillFxScreen(Screen parent) {
        super("Kill Effects", parent);
    }

    @Override
    protected int windowHeight() {
        return 236;
    }

    @Override
    protected void init() {
        super.init();
        int left = width / 2 - 108;
        int top = windowTop();
        button(left, top + 28, 216, () -> "Modul: " + (KillFx.enabled ? "§aAN" : "§cAUS"), 0xFF1C3B8A, () -> {
            KillFx.enabled = !KillFx.enabled;
            KillFx.save();
        });
        button(left, top + 52, 106, () -> "Nur Spieler: " + (KillFx.playersOnly ? "§aJa" : "§cNein"), 0xFF1C3B8A, () -> {
            KillFx.playersOnly = !KillFx.playersOnly;
            KillFx.save();
        });
        button(left + 110, top + 52, 106, () -> "Farbe: " + KillFx.COLOR_NAMES[KillFx.color], Draw.CYAN, () -> {
            KillFx.color = (KillFx.color + 1) % KillFx.COLORS.length;
            KillFx.save();
        });
        KillFx.Kind[] kinds = KillFx.Kind.values();
        for (int i = 0; i < kinds.length; i++) {
            KillFx.Kind kind = kinds[i];
            button(left + i % 2 * 110, top + 90 + i / 2 * 24, 106,
                    () -> (KillFx.on[kind.ordinal()] ? "§a■ §r" : "§7□ §r") + kind.label, Draw.BLUE, () -> {
                        KillFx.on[kind.ordinal()] = !KillFx.on[kind.ordinal()];
                        KillFx.save();
                    });
        }
        button(left, top + 186, 106, () -> "Test", Draw.GREEN, () -> {
            if (minecraft.player != null) {
                KillFx.test(minecraft);
                minecraft.setScreen(null);
            }
        });
        button(left + 110, top + 186, 106, () -> "Zurück", 0xFF1C3B8A, this::onClose);
    }

    @Override
    protected void drawContent(GuiGraphics g) {
        g.drawString(font, "Effekte (mehrere gleichzeitig möglich):", width / 2 - 108, windowTop() + 78, Draw.GRAY, true);
    }
}
