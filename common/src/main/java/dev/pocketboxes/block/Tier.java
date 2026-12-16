package dev.pocketboxes.block;

import java.util.Locale;

public enum Tier {
    IRON(3), GOLD(6), DIAMOND(12), NETHERITE(24);

    public final int size;

    Tier(int size) {
        this.size = size;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
