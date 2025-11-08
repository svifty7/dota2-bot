package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Position {
    CARRY("POSITION_1", "Керри"),
    MIDER("POSITION_2", "Мидер"),
    OFFLANER("POSITION_3", "Офлейнер"),
    ROAMER("POSITION_4", "Роумер"),
    SUPPORT("POSITION_5", "Саппорт"),
    FILTERED("FILTERED", "Отфильтровано"),
    ALL("ALL", "Все"),
    UNKNOWN("UNKNOWN", "Неизвестно");

    private final String key;
    private final String name;

    public static Position fromValue(String value) {
        if (value == null) return UNKNOWN;
        for (Position pos : values()) {
            if (pos.key.equals(value)) return pos;
        }
        return UNKNOWN;
    }

    public boolean isUnknown() {
        return this == UNKNOWN;
    }
}
