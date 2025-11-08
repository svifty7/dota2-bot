package ru.svifty7.dota2bot.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LobbyType {
    UNRANKED("UNRANKED", "Unranked", false, false, false),
    RANKED("RANKED", "Ranked", true, false, false),
    TOURNAMENT("TOURNAMENT", "Турнир", false, true, false),
    TEAM_MATCH("TEAM_MATCH", "Командный матч", false, false, false),
    SOLO_QUEUE("SOLO_QUEUE", "Соло очередь", false, false, true),
    BATTLE_CUP("BATTLE_CUP", "Battle Cup", false, true, false),
    UNKNOWN("UNKNOWN", "Неизвестно", false, false, false);

    private final String key;
    private final String name;
    private final boolean isRanked;
    private final boolean isTournament;
    private final boolean isSoloQueue;

    public static LobbyType fromValue(String value) {
        if (value == null) return UNKNOWN;
        for (LobbyType type : values()) {
            if (type.key.equals(value)) return type;
        }
        return UNKNOWN;
    }

    public boolean isUnknown() {
        return this == UNKNOWN;
    }
}
