package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LaneOutcome {
    TIE("TIE", "Ничья"),
    RADIANT_VICTORY("RADIANT_VICTORY", "Победа сил Света"),
    RADIANT_STOMP("RADIANT_STOMP", "Разгром сил Света"),
    DIRE_VICTORY("DIRE_VICTORY", "Победа сил Тьмы"),
    DIRE_STOMP("DIRE_STOMP", "Разгром сил Тьмы");

    private final String key;
    private final String name;

    public static LaneOutcome fromValue(String value) {
        if (value == null) return TIE;
        for (LaneOutcome outcome : values()) {
            if (outcome.key.equals(value)) return outcome;
        }
        return TIE;
    }
}
