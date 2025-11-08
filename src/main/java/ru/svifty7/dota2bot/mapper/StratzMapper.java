package ru.svifty7.dota2bot.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import ru.svifty7.dota2bot.dto.stratz.StratzMatchDto;
import ru.svifty7.dota2bot.dto.stratz.StratzPlayerInMatchDto;
import ru.svifty7.dota2bot.entity.Match;
import ru.svifty7.dota2bot.entity.PlayerMatch;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface StratzMapper {

    @Mapping(source = "id", target = "matchId")
    @Mapping(source = "didRadiantWin", target = "radiantWin")
    @Mapping(source = "durationSeconds", target = "duration")
    Match toMatch(StratzMatchDto dto);

    @Mapping(source = "hero", target = "hero")
    @Mapping(source = "intentionalFeeding", target = "feeding")
    @Mapping(source = "imp", target = "performance")
    @Mapping(source = "numLastHits", target = "lastHits")
    @Mapping(source = "numDenies", target = "denies")
    @Mapping(source = "goldPerMinute", target = "gpm")
    @Mapping(source = "experiencePerMinute", target = "xpm")
    PlayerMatch toPlayerMatch(StratzPlayerInMatchDto dto);
}
