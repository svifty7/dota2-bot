package ru.svifty7.dota2bot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.svifty7.dota2bot.entity.PlayerMatch;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface PlayerMatchRepository extends JpaRepository<PlayerMatch, UUID> {

    @Query("""
            select pm from PlayerMatch pm
            where pm.player.accountId = :accountId
            and pm.match.startTime >= :startTime
            order by pm.match.startTime desc
            """)
    List<PlayerMatch> findByAccountIdAndCreatedAtAfter(
            @Param("accountId") Long accountId,
            @Param("startTime") Instant startTime
    );

    @Query("""
            select pm from PlayerMatch pm
            where pm.player.accountId = :accountId and pm.match.startTime >= current_date - 1 month
            """)
    List<PlayerMatch> findByAccountIdFromMontAgo(@Param("accountId") Long accountId);

    @Query("""
            select pm
            from PlayerMatch pm
            where pm.match.matchId in :matchIds and pm.player.accountId in :accountIds
            """)
    List<PlayerMatch> findAllByMatchIdsAndAccountIds(Collection<Long> matchIds, Collection<Long> accountIds);

    @Query(value = """
        select pm.*
        from player_matches pm
        join matches m on pm.match_id = m.match_id
        where pm.account_id = :accountId
            and m.top_lane_outcome is not null
            and m.mid_lane_outcome is not null
            and m.bottom_lane_outcome is not null
            and pm.performance is not null
            and pm.award is not null
            and (cast(:from as timestamp) is null or m.start_time >= :from)
            and (cast(:to as timestamp) is null or m.start_time <= :to)
        """, nativeQuery = true)
    Collection<PlayerMatch> findAnalysingMatches(
            @Param("accountId") Long accountId,
            @Param("from") Instant from,
            @Param("to") Instant to);
}
