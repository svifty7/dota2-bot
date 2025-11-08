package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum GameMode {
    // Стандартные 5х5
    ALL_PICK("ALL_PICK", "All Pick"),
    CAPTAINS_MODE("CAPTAINS_MODE", "Captain's Mode"),
    RANDOM_DRAFT("RANDOM_DRAFT", "Random Draft"),
    SINGLE_DRAFT("SINGLE_DRAFT", "Single Draft"),
    ALL_RANDOM("ALL_RANDOM", "All Random"),
    CAPTAINS_DRAFT("CAPTAINS_DRAFT", "Captain's Draft"),
    BALANCED_DRAFT("BALANCED_DRAFT", "Balanced Draft"),

    // Ранкированные
    ALL_PICK_RANKED("ALL_PICK_RANKED", "All Pick Ranked"),
    RANKED_ROLES("RANKED_ROLES", "Ranked Roles"),

    // Турбо
    TURBO("TURBO", "Турбо"),

    // Другие
    UNKNOWN("UNKNOWN", "Неизвестно");

    private final String key;
    private final String name;

    public static GameMode fromValue(String value) {
        if (value == null) return UNKNOWN;
        for (GameMode mode : values()) {
            if (mode.key.equals(value)) return mode;
        }
        return UNKNOWN;
    }

    public boolean isRanked() {
        return this == ALL_PICK_RANKED || this == RANKED_ROLES;
    }

    public boolean isTurbo() {
        return this == TURBO;
    }

    public boolean isStandardGame() {
        return this != UNKNOWN && this != TURBO;
    }

    public boolean isUnknown() {
        return this == UNKNOWN;
    }
}
