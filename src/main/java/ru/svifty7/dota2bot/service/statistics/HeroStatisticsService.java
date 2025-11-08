package ru.svifty7.dota2bot.service.statistics;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.svifty7.dota2bot.dto.statistics.HeroStatistics;
import ru.svifty7.dota2bot.dto.statistics.HeroesStatistics;
import ru.svifty7.dota2bot.entity.Player;
import ru.svifty7.dota2bot.entity.PlayerMatch;
import ru.svifty7.dota2bot.enums.Award;
import ru.svifty7.dota2bot.enums.Hero;
import ru.svifty7.dota2bot.enums.LaneOutcome;
import ru.svifty7.dota2bot.repository.PlayerMatchRepository;
import ru.svifty7.dota2bot.repository.PlayerRepository;
import ru.svifty7.dota2bot.service.TelegramBotService;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class HeroStatisticsService {

    private final PlayerRepository playerRepository;
    private final PlayerMatchRepository playerMatchRepository;
    private final TelegramBotService telegramBotService;

    private static final int TOP_HEROES_COUNT = 5;

    private static final String HEADER_TEMPLATE = """
        🎮 *СТАТИСТИКА ПО ГЕРОЯМ*
        """;

    private static final String PLAYER_TEMPLATE = "\n👤 *%s*\nТоп: %s\n";

    private static final String HERO_TEMPLATE = """
         %d. *%s* — Score: *%.1f%%*
            Игр: %d | WR: %.1f%% | Побед: %d | Поражений: %d
            └ Мастерство: %.1f%% | Уверенность: %.1f%% | Стабильность: %.1f%%
        """;


    /**
     * Отправляет статистику по героям всех игроков в Telegram
     */
    public void sendHeroStatistics() {
        Set<HeroesStatistics> playerStats = getHeroStatisticsForAllPlayers();
        StringBuilder message = new StringBuilder(HEADER_TEMPLATE);

        for (HeroesStatistics playerStat : playerStats) {
            message.append(getPlayerStatsInString(playerStat));
        }

        telegramBotService.sendMessageToGroup(message.toString());
    }

    /**
     * Получает статистику героев для всех игроков
     */
    public Set<HeroesStatistics> getHeroStatisticsForAllPlayers() {
        List<Player> players = playerRepository.findAll();
        Set<HeroesStatistics> playerStats = new HashSet<>();

        for (Player player : players) {
            playerStats.add(getHeroStatisticsForPlayer(player));
        }

        return playerStats;
    }

    /**
     * Получает статистику героев для конкретного игрока
     */
    public HeroesStatistics getHeroStatisticsForPlayer(Player player) {
        return getTimedHeroStatisticsForPlayer(player, null, null);
    }

    /**
     * Получает статистику героев для конкретного игрока за период
     */
    public HeroesStatistics getTimedHeroStatisticsForPlayer(Player player, Instant from, Instant to) {
        Collection<PlayerMatch> matches = playerMatchRepository.findAnalysingMatches(player.getAccountId(), from, to);

        Map<Hero, List<PlayerMatch>> matchesByHero = matches.stream()
                .filter(pm -> !pm.getHero().isUnknown())
                .collect(Collectors.groupingBy(PlayerMatch::getHero));

        List<HeroStatistics> heroStats = matchesByHero.entrySet().stream()
                .map(entry -> getHeroStatistics(entry.getValue(), entry.getKey(), matches.size()))
                .sorted(Comparator.comparingDouble(HeroStatistics::getScore).reversed())
                .limit(TOP_HEROES_COUNT)
                .toList();

        HeroesStatistics heroesStatistics = new HeroesStatistics();
        heroesStatistics.setPlayer(player);
        heroesStatistics.setHeroes(heroStats);

        return heroesStatistics;
    }

    /**
     * Рассчитывает статистику для конкретного героя
     */
    private HeroStatistics getHeroStatistics(List<PlayerMatch> heroMatches, Hero hero, int totalMatches) {
        int matchesCount = heroMatches.size();

        if (matchesCount == 0) {
            HeroStatistics emptyStats = new HeroStatistics();
            emptyStats.setHero(hero);
            return emptyStats;
        }

        int wins = (int) heroMatches.stream()
                .filter(PlayerMatch::getIsVictory)
                .count();

        double winrate = (double) wins / (double) matchesCount * 100.0;

        // Performance (среднее значение)
        double performance = heroMatches.stream()
                .mapToInt(PlayerMatch::getPerformance)
                .average()
                .orElse(0.0);

        // Outcome (результаты на линии)
        double outcome = heroMatches.stream()
                .map(this::getLaneOutcome)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        // Awards (процент получения наград)
        double awards = heroMatches.stream()
                .map(pm -> switch (pm.getRole()) {
                    case CORE -> pm.getAward().equals(Award.TOP_CORE) ? 1.0 : 0.0;
                    case HARD_SUPPORT, LIGHT_SUPPORT -> pm.getAward().equals(Award.TOP_SUPPORT) ? 1.0 : 0.0;
                    default -> null;
                })
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        // KDA (среднее значение)
        double kda = heroMatches.stream()
                .mapToDouble(PlayerMatch::getKda)
                .average()
                .orElse(0.0);

        // ============ РАСЧЁТ КОМПОНЕНТОВ SCORE ============

        // 1. Коэффициент уверенности (Confidence Factor)
        double confidenceFactor = Math.log(matchesCount + 1) / Math.log(101);
        confidenceFactor = Math.pow(confidenceFactor, 0.7);

        // 2. Мастерство (Mastery Score)
        double experienceScore = Math.min(matchesCount / 50.0, 1.0);
        double performanceNorm = (performance + 100.0) / 200.0;
        double mastery = (experienceScore * 0.4 + performanceNorm * 0.6);
        double synergyBonus = Math.pow(experienceScore * performanceNorm, 1.5);
        mastery = mastery * 0.7 + synergyBonus * 0.3;

        // 3. Стабильность (Consistency)
        double performanceVariance = heroMatches.stream()
                .mapToDouble(pm -> {
                    double diff = pm.getPerformance() - performance;
                    return diff * diff;
                })
                .average()
                .orElse(0.0);
        double performanceStdDev = Math.sqrt(performanceVariance);
        double consistency = Math.max(0.0, 1.0 - (performanceStdDev / 100.0));

        // 4. Винрейт с Wilson Score
        double winrateFactor = calculateWilsonScore(wins, matchesCount);

        // 5. Частота выбора героя
        double heroPercentage = (double) matchesCount / Math.max(1, totalMatches);
        double heroFrequency = Math.sqrt(heroPercentage);

        // ============ ИТОГОВЫЙ SCORE ============
        double score = (mastery * 0.45)
                + (confidenceFactor * 0.20)
                + (consistency * 0.20)
                + (winrateFactor * 0.10)
                + (heroFrequency * 0.05);

        return HeroStatistics.builder()
                .hero(hero)
                .gamesCount(matchesCount)
                .wins(wins)
                .winrate(winrate)
                .performance(performance)
                .outcome(outcome)
                .awards(awards)
                .kda(kda)
                .score(score * 100.0)
                // Сохраняем компоненты для отображения
                .mastery(mastery)
                .confidence(confidenceFactor)
                .consistency(consistency)
                .winrateFactor(winrateFactor)
                .frequency(heroFrequency)
                .build();
    }

    /**
     * Рассчитывает Lower Bound Wilson Score для консервативной оценки винрейта
     */
    private double calculateWilsonScore(int wins, int total) {
        if (total == 0) return 0.0;

        double p = (double) wins / total;
        double n = total;
        double z = 1.96; // 95% доверительный интервал

        double numerator = p + (z * z) / (2 * n) - z * Math.sqrt((p * (1 - p) + (z * z) / (4 * n)) / n);
        double denominator = 1 + (z * z) / n;

        return Math.max(0.0, Math.min(1.0, numerator / denominator));
    }

    /**
     * Определяет результат на линии
     */
    private Double getLaneOutcome(PlayerMatch pm) {
        LaneOutcome laneOutcome;

        if (pm.getIsRadiant()) {
            laneOutcome = switch (pm.getLane()) {
                case SAFE_LANE -> pm.getMatch().getBottomLaneOutcome();
                case OFF_LANE -> pm.getMatch().getTopLaneOutcome();
                case MID_LANE -> pm.getMatch().getMidLaneOutcome();
                default -> null;
            };
        } else {
            laneOutcome = switch (pm.getLane()) {
                case SAFE_LANE -> pm.getMatch().getTopLaneOutcome();
                case OFF_LANE -> pm.getMatch().getBottomLaneOutcome();
                case MID_LANE -> pm.getMatch().getMidLaneOutcome();
                default -> null;
            };
        }

        if (laneOutcome == null) {
            return null;
        }

        return switch (laneOutcome) {
            case RADIANT_VICTORY -> pm.getIsRadiant() ? 0.5 : -0.5;
            case DIRE_VICTORY -> pm.getIsRadiant() ? -0.5 : 0.5;
            case RADIANT_STOMP -> pm.getIsRadiant() ? 1.0 : -1.0;
            case DIRE_STOMP -> pm.getIsRadiant() ? -1.0 : 1.0;
            case TIE -> 0.0;
        };
    }

    /**
     * Форматирует статистику игрока в строку для Telegram
     */
    private String getPlayerStatsInString(HeroesStatistics statistics) {
        List<HeroStatistics> heroStats = statistics.getHeroes();

        if (heroStats.isEmpty()) {
            return "\n👤 *%s*\n   ⚠️ Недостаточно игр для статистики\n"
                    .formatted(statistics.getPlayer().getUsername());
        }

        String topHeroes = getTopHeroesString(heroStats);

        StringBuilder stats = new StringBuilder(PLAYER_TEMPLATE.formatted(
                statistics.getPlayer().getUsername(),
                topHeroes
        ));

        for (int i = 0; i < heroStats.size(); i++) {
            HeroStatistics heroStat = heroStats.get(i);
            int losses = heroStat.getGamesCount() - heroStat.getWins();

            // Извлекаем компоненты score и конвертируем в проценты
            double masteryPercent = heroStat.getMastery() * 0.45 * 100;
            double confidencePercent = heroStat.getConfidence() * 0.20 * 100;
            double consistencyPercent = heroStat.getConsistency() * 0.20 * 100;

            stats.append(String.format(HERO_TEMPLATE,
                    i + 1,
                    heroStat.getHero().getName(),
                    heroStat.getScore(),
                    heroStat.getGamesCount(),
                    heroStat.getWinrate(),
                    heroStat.getWins(),
                    losses,
                    masteryPercent,
                    confidencePercent,
                    consistencyPercent
            ));
        }

        return stats.toString();
    }

    /**
     * Формирует строку с топ-2 героями
     */
    private String getTopHeroesString(List<HeroStatistics> heroStats) {
        if (heroStats.isEmpty()) {
            return "нет данных";
        }

        if (heroStats.size() == 1) {
            HeroStatistics best = heroStats.get(0);
            return "*%s* (%.1f%%)".formatted(best.getHero().getName(), best.getScore());
        }

        HeroStatistics best = heroStats.get(0);
        HeroStatistics second = heroStats.get(1);

        return "*%s* (%.1f%%) • %s (%.1f%%)".formatted(
                best.getHero().getName(),
                best.getScore(),
                second.getHero().getName(),
                second.getScore()
        );
    }
}
