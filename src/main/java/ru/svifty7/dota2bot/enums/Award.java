package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Award {
    NONE("NONE", "Нет"),
    MVP("MVP", "MVP"),
    TOP_CORE("TOP_CORE", "Топ керри"),
    TOP_SUPPORT("TOP_SUPPORT", "Топ саппорт");

    private final String key;
    private final String name;

    public static Award fromValue(String value) {
        if (value == null) return NONE;
        for (Award award : values()) {
            if (award.key.equals(value)) return award;
        }
        return NONE;
    }
}
