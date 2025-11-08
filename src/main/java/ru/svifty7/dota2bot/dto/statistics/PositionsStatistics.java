package ru.svifty7.dota2bot.dto.statistics;

import lombok.*;
import ru.svifty7.dota2bot.entity.Player;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PositionsStatistics {

    private Player player;
    private PositionStatistics carry;
    private PositionStatistics mid;
    private PositionStatistics offlane;
    private PositionStatistics roamer;
    private PositionStatistics support;
}
