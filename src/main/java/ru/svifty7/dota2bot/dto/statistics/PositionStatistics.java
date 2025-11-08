package ru.svifty7.dota2bot.dto.statistics;

import lombok.*;
import ru.svifty7.dota2bot.enums.Position;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class PositionStatistics {

    private Position position = Position.UNKNOWN;
    private Integer gamesCount = 0;
    private Integer wins = 0;
    private Double winrate = 0.0;
    private Double performance = 0.0;
    private Double outcome = 0.0;
    private Double awards = 0.0;
    private Double score = 0.0;

    // Компоненты score для отображения (в диапазоне [0, 1])
    private Double mastery = 0.0;
    private Double confidence = 0.0;
    private Double consistency = 0.0;
    private Double winrateFactor = 0.0;
    private Double frequency = 0.0;
}
