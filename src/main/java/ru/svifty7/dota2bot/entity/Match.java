package ru.svifty7.dota2bot.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import ru.svifty7.dota2bot.enums.*;
import ru.svifty7.dota2bot.converter.*;
import java.time.Instant;

@Entity
@Getter
@Setter
@Builder
@ToString
@Table(name = "matches")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class Match {

    @Id
    @Column(name = "match_id")
    private Long matchId;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "duration", nullable = false)
    private Integer duration;

    @Column(name = "radiant_win", nullable = false)
    private Boolean radiantWin;

    @Column(name = "game_mode", nullable = false)
    @Convert(converter = GameModeConverter.class)
    private GameMode gameMode;

    @Column(name = "lobby_type", nullable = false)
    @Convert(converter = LobbyTypeConverter.class)
    private LobbyType lobbyType;

    @Column(name = "analysis_outcome")
    @Convert(converter = MatchAnalysisOutcomeConverter.class)
    private MatchAnalysisOutcome analysisOutcome;

    @Column(name = "top_lane_outcome")
    @Convert(converter = LaneOutcomeConverter.class)
    private LaneOutcome topLaneOutcome;

    @Column(name = "mid_lane_outcome")
    @Convert(converter = LaneOutcomeConverter.class)
    private LaneOutcome midLaneOutcome;

    @Column(name = "bottom_lane_outcome")
    @Convert(converter = LaneOutcomeConverter.class)
    private LaneOutcome bottomLaneOutcome;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
