package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MatchAnalysisOutcome {
    NONE("NONE", "Обычная игра"),
    STOMPED("STOMPED", "Разгром"),
    COMEBACK("COMEBACK", "Камбэк"),
    CLOSE_GAME("CLOSE_GAME", "Напряженная игра");

    private final String key;
    private final String name;

    public static MatchAnalysisOutcome fromValue(String value) {
        if (value == null) return NONE;
        for (MatchAnalysisOutcome outcome : values()) {
            if (outcome.key.equals(value)) return outcome;
        }
        return NONE;
    }
}
