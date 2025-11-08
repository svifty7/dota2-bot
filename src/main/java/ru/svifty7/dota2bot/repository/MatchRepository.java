package ru.svifty7.dota2bot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.svifty7.dota2bot.entity.Match;

import java.util.Collection;
import java.util.Set;

@Repository
public interface MatchRepository extends JpaRepository<Match, Long> {

    @Query("""
            select m.matchId
            from Match m 
            where m.matchId in :matchIds
    """)
    Set<Long> findAllIdsByMatchIdIn(Collection<Long> matchIds);

}
