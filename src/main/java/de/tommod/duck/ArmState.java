package de.tommod.duck;

/** Zusatzfelder am Zeichen-Zustand eines Wesens: welche Arme hochgehalten werden. */
public interface ArmState {
    boolean tommod$right();

    boolean tommod$left();

    void tommod$set(boolean right, boolean left);
}
