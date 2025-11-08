package ru.svifty7.dota2bot.dto.stratz;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.svifty7.dota2bot.dto.deserializer.UnixTimestampDeserializer;
import ru.svifty7.dota2bot.enums.GameMode;
import ru.svifty7.dota2bot.enums.LaneOutcome;
import ru.svifty7.dota2bot.enums.LobbyType;
import ru.svifty7.dota2bot.enums.MatchAnalysisOutcome;
import ru.svifty7.dota2bot.dto.deserializer.GameModeDeserializer;
import ru.svifty7.dota2bot.dto.deserializer.LaneOutcomeDeserializer;
import ru.svifty7.dota2bot.dto.deserializer.LobbyTypeDeserializer;
import ru.svifty7.dota2bot.dto.deserializer.MatchAnalysisOutcomeDeserializer;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StratzMatchDto {
    private Long id;

    @JsonDeserialize(using = UnixTimestampDeserializer.class)
    private Instant parsedDateTime;
    private Boolean didRadiantWin;

    private Integer durationSeconds;

    @JsonProperty("startDateTime")
    @JsonDeserialize(using = UnixTimestampDeserializer.class)
    private Instant startTime;

    @JsonProperty("endDateTime")
    @JsonDeserialize(using = UnixTimestampDeserializer.class)
    private Instant endTime;

    @JsonDeserialize(using = GameModeDeserializer.class)
    private GameMode gameMode;

    @JsonDeserialize(using = LobbyTypeDeserializer.class)
    private LobbyType lobbyType;

    @JsonDeserialize(using = MatchAnalysisOutcomeDeserializer.class)
    private MatchAnalysisOutcome analysisOutcome;

    @JsonDeserialize(using = LaneOutcomeDeserializer.class)
    private LaneOutcome topLaneOutcome;

    @JsonDeserialize(using = LaneOutcomeDeserializer.class)
    private LaneOutcome midLaneOutcome;

    @JsonDeserialize(using = LaneOutcomeDeserializer.class)
    private LaneOutcome bottomLaneOutcome;

    private List<StratzPlayerInMatchDto> players;
}
