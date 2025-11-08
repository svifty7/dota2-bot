package ru.svifty7.dota2bot.dto.statistics;

import lombok.*;
import ru.svifty7.dota2bot.entity.Player;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HeroesStatistics {

    private Player player;
    private List<HeroStatistics> heroes;
}
