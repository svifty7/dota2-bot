package ru.svifty7.dota2bot.controller;

import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.svifty7.dota2bot.service.StratzService;
import ru.svifty7.dota2bot.service.statistics.HeroStatisticsService;
import ru.svifty7.dota2bot.service.statistics.PositionStatisticsService;

@RestController
@AllArgsConstructor
@RequestMapping("/test")
public class TestController {

    private final PositionStatisticsService positionStatisticsService;
    private final StratzService stratzService;
    private final HeroStatisticsService heroStatisticsService;

    @GetMapping("/recent")
    public void updateRecentMatches() {
        stratzService.fetchAndSaveMatches();
    }

    @GetMapping("/month")
    public void updateLastMonthMatches() {
        stratzService.fetchAndSaveMatches(350);
    }

    @GetMapping("/role-stats")
    public void sendPlayerRoleStats() {
        positionStatisticsService.sendPositionStatistics();
    }

    @GetMapping("/hero-stats")
    public void sendPlayerHeroStats() {
        heroStatisticsService.sendHeroStatistics();
    }
}
