package ru.svifty7.dota2bot.dto.stratz;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.svifty7.dota2bot.enums.*;
import ru.svifty7.dota2bot.dto.deserializer.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StratzPlayerInMatchDto {
    private Long matchId;

    private Long steamAccountId;

    private Boolean isRadiant;

    private Boolean isVictory;

    @JsonProperty("heroId")
    @JsonDeserialize(using = HeroDeserializer.class)
    private Hero hero;

    private Integer kills;
    private Integer deaths;
    private Integer assists;

    private Integer numLastHits;

    private Integer numDenies;

    private Integer goldPerMinute;

    private Long networth;

    private Integer experiencePerMinute;

    private Integer level;
    private Long gold;

    private Long goldSpent;

    private Long heroDamage;

    private Long towerDamage;

    private Long heroHealing;

    @JsonDeserialize(using = LaneDeserializer.class)
    private Lane lane;

    @JsonDeserialize(using = PositionDeserializer.class)
    private Position position;

    private Boolean intentionalFeeding;

    @JsonDeserialize(using = LaneRoleDeserializer.class)
    private LaneRole role;

    private Integer imp;

    @JsonDeserialize(using = AwardDeserializer.class)
    private Award award;
}
