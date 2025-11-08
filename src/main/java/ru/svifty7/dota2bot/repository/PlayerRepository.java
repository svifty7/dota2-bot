package ru.svifty7.dota2bot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.svifty7.dota2bot.entity.Player;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {
}
