package ru.svifty7.dota2bot.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import ru.svifty7.dota2bot.enums.*;
import ru.svifty7.dota2bot.converter.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@Builder
@Table(name = "player_matches")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class PlayerMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "uuid")
    private UUID uuid;

    @JoinColumn(name = "account_id", nullable = false)
    @ManyToOne(targetEntity = Player.class)
    private Player player;

    @JoinColumn(name = "match_id", nullable = false)
    @ManyToOne(targetEntity = Match.class, cascade = CascadeType.PERSIST)
    private Match match;

    @Column(name = "hero_id", nullable = false)
    @Convert(converter = HeroConverter.class)
    private Hero hero;

    @Column(name = "is_radiant", nullable = false)
    private Boolean isRadiant;

    @Column(name = "is_victory")
    private Boolean isVictory;

    @Column(name = "lane")
    @Convert(converter = LaneConverter.class)
    private Lane lane;

    @Column(name = "position")
    @Convert(converter = PositionConverter.class)
    private Position position;

    @Column(name = "lane_role", nullable = false)
    @Convert(converter = LaneRoleConverter.class)
    private LaneRole role;

    @Column(name = "kills", nullable = false)
    private Integer kills;

    @Column(name = "deaths", nullable = false)
    private Integer deaths;

    @Column(name = "assists", nullable = false)
    private Integer assists;

    @Column(name = "last_hits", nullable = false)
    private Integer lastHits;

    @Column(name = "denies", nullable = false)
    private Integer denies;

    @Column(name = "gpm", nullable = false)
    private Integer gpm;

    @Column(name = "networth", nullable = false)
    private Integer networth;

    @Column(name = "xpm", nullable = false)
    private Integer xpm;

    @Column(name = "level", nullable = false)
    private Integer level;

    @Column(name = "gold", nullable = false)
    private Integer gold;

    @Column(name = "gold_spent", nullable = false)
    private Integer goldSpent;

    @Column(name = "hero_damage", nullable = false)
    private Long heroDamage;

    @Column(name = "tower_damage", nullable = false)
    private Long towerDamage;

    @Column(name = "hero_healing", nullable = false)
    private Long heroHealing;

    @Column(name = "feeding")
    private Boolean feeding;

    @Column(name = "performance")
    private Integer performance;

    @Column(name = "award")
    @Convert(converter = AwardConverter.class)
    private Award award;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Double getKda() {
        if (deaths == 0) {
            return (double) (kills + assists);
        }
        return (double) (kills + assists) / deaths;
    }
}
