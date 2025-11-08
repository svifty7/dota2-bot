package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LaneRole {
    CORE("CORE", "Керри"),
    LIGHT_SUPPORT("LIGHT_SUPPORT", "Роумер"),
    HARD_SUPPORT("HARD_SUPPORT", "Саппорт"),
    UNKNOWN("UNKNOWN", "Неизвестно");

    private final String key;
    private final String name;

    public static LaneRole fromValue(String value) {
        if (value == null) return UNKNOWN;
        for (LaneRole role : values()) {
            if (role.key.equals(value)) return role;
        }
        return UNKNOWN;
    }

    public boolean isUnknown() {
        return this == UNKNOWN;
    }
}
