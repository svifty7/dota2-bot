package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Lane {
    SAFE_LANE("SAFE_LANE", "Легкая"),
    MID_LANE("MID_LANE", "Средняя"),
    OFF_LANE("OFF_LANE", "Сложная"),
    ROAMING("ROAMING", "Роуминг"),
    JUNGLE("JUNGLE", "Лес"),
    UNKNOWN("UNKNOWN", "Неизвестно");

    private final String key;
    private final String name;

    public static Lane fromValue(String value) {
        if (value == null) return UNKNOWN;
        for (Lane lane : values()) {
            if (lane.key.equals(value)) return lane;
        }
        return UNKNOWN;
    }

    public boolean isUnknown() {
        return this == UNKNOWN;
    }
}
