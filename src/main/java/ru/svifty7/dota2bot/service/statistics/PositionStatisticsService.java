package ru.svifty7.dota2bot.service.statistics;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.svifty7.dota2bot.dto.statistics.PositionStatistics;
import ru.svifty7.dota2bot.dto.statistics.PositionsStatistics;
import ru.svifty7.dota2bot.entity.Player;
import ru.svifty7.dota2bot.entity.PlayerMatch;
import ru.svifty7.dota2bot.enums.Award;
import ru.svifty7.dota2bot.enums.LaneOutcome;
import ru.svifty7.dota2bot.enums.Position;
import ru.svifty7.dota2bot.repository.PlayerMatchRepository;
import ru.svifty7.dota2bot.repository.PlayerRepository;
import ru.svifty7.dota2bot.service.TelegramBotService;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class PositionStatisticsService {

    private final PlayerRepository playerRepository;
    private final PlayerMatchRepository playerMatchRepository;
    private final TelegramBotService telegramBotService;

    private static final String HEADER_TEMPLATE = """
        📊 *СТАТИСТИКА ПО ПОЗИЦИЯМ*
        """;

    private static final String PLAYER_TEMPLATE = "\n👤 *%s*\nРекомендуемые: %s\n";

    private static final String POSITION_TEMPLATE = """
         %d. *%s* — Score: *%.1f%%*
            Игр: %d | WR: %.1f%% | Побед: %d | Поражений: %d
            └ Мастерство: %.1f%% | Уверенность: %.1f%% | Стабильность: %.1f%%
        """;

    /**
     * Отправляет статистику по позициям всех игроков в Telegram
     */
    public void sendPositionStatistics() {
        Set<PositionsStatistics> playerStats = getPositionStatisticsForAllPlayers();
        StringBuilder message = new StringBuilder(HEADER_TEMPLATE);

        for (PositionsStatistics playerStat : playerStats) {
            message.append(getPlayerStatsInString(playerStat));
        }

        telegramBotService.sendMessageToGroup(message.toString());
    }

    /**
     * Получает статистику позиций для всех игроков
     */
    public Set<PositionsStatistics> getPositionStatisticsForAllPlayers() {
        List<Player> players = playerRepository.findAll();
        Set<PositionsStatistics> playerStats = new HashSet<>();

        for (Player player : players) {
            playerStats.add(getPositionStatisticsForPlayer(player));
        }

        return playerStats;
    }

    /**
     * Получает статистику позиций для конкретного игрока
     */
    public PositionsStatistics getPositionStatisticsForPlayer(Player player) {
        return getTimedPositionStatisticsForPlayer(player, null, null);
    }

    /**
     * Получает статистику позиций для конкретного игрока за период
     */
    public PositionsStatistics getTimedPositionStatisticsForPlayer(Player player, Instant from, Instant to) {
        Collection<PlayerMatch> matches = playerMatchRepository.findAnalysingMatches(player.getAccountId(), from, to);

        PositionsStatistics positionsStatistics = new PositionsStatistics();
        positionsStatistics.setPlayer(player);
        positionsStatistics.setCarry(getPositionStatistics(matches, Position.CARRY));
        positionsStatistics.setMid(getPositionStatistics(matches, Position.MIDER));
        positionsStatistics.setOfflane(getPositionStatistics(matches, Position.OFFLANER));
        positionsStatistics.setRoamer(getPositionStatistics(matches, Position.ROAMER));
        positionsStatistics.setSupport(getPositionStatistics(matches, Position.SUPPORT));

        return positionsStatistics;
    }

    /**
     * Рассчитывает статистику для конкретной позиции
     */
    private PositionStatistics getPositionStatistics(Collection<PlayerMatch> matches, Position position) {
        Set<PlayerMatch> positionMatches = matches.stream()
                .filter(pm -> pm.getPosition() == position)
                .collect(Collectors.toSet());

        int matchesCount = positionMatches.size();

        if (matchesCount == 0) {
            PositionStatistics emptyStats = new PositionStatistics();
            emptyStats.setPosition(position);
            return emptyStats;
        }

        int wins = (int) positionMatches.stream()
                .filter(PlayerMatch::getIsVictory)
                .count();

        double winrate = (double) wins / (double) matchesCount * 100.0;

        // Outcome (результаты на линии)
        double outcome = positionMatches.stream()
                .map(this::getLaneOutcome)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        // Awards (процент получения наград)
        double awards = positionMatches.stream()
                .map(pm -> switch (pm.getRole()) {
                    case CORE -> pm.getAward().equals(Award.TOP_CORE) ? 1.0 : 0.0;
                    case HARD_SUPPORT, LIGHT_SUPPORT -> pm.getAward().equals(Award.TOP_SUPPORT) ? 1.0 : 0.0;
                    default -> null;
                })
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        // Performance (среднее значение)
        double performance = positionMatches.stream()
                .mapToInt(PlayerMatch::getPerformance)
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
        double performanceVariance = positionMatches.stream()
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

        // 5. Процент игр на позиции
        double positionPercentage = (double) matchesCount / Math.max(1, matches.size());
        double positionFrequency = Math.sqrt(positionPercentage);

        // ============ ИТОГОВЫЙ SCORE ============
        double score = (mastery * 0.45)
                + (confidenceFactor * 0.20)
                + (consistency * 0.20)
                + (winrateFactor * 0.10)
                + (positionFrequency * 0.05);

        return PositionStatistics.builder()
                .position(position)
                .gamesCount(matchesCount)
                .wins(wins)
                .winrate(winrate)
                .performance(performance)
                .outcome(outcome)
                .awards(awards)
                .score(score * 100.0)
                // Сохраняем компоненты для отображения
                .mastery(mastery)
                .confidence(confidenceFactor)
                .consistency(consistency)
                .winrateFactor(winrateFactor)
                .frequency(positionFrequency)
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
    private String getPlayerStatsInString(PositionsStatistics statistics) {
        List<PositionStatistics> sortedStatistics = Stream.of(
                        statistics.getCarry(),
                        statistics.getMid(),
                        statistics.getOfflane(),
                        statistics.getRoamer(),
                        statistics.getSupport()
                )
                .sorted(Comparator.comparingDouble(PositionStatistics::getScore).reversed())
                .toList();

        String recommendedPositions = getRecommendedPositions(sortedStatistics.get(0), sortedStatistics.get(1));

        StringBuilder stats = new StringBuilder(PLAYER_TEMPLATE.formatted(
                statistics.getPlayer().getUsername(),
                recommendedPositions
        ));

        for (int i = 0; i < sortedStatistics.size(); i++) {
            PositionStatistics positionStats = sortedStatistics.get(i);
            int losses = positionStats.getGamesCount() - positionStats.getWins();

            // Извлекаем компоненты score и конвертируем в проценты
            double masteryPercent = positionStats.getMastery() * 0.45 * 100;
            double confidencePercent = positionStats.getConfidence() * 0.20 * 100;
            double consistencyPercent = positionStats.getConsistency() * 0.20 * 100;

            stats.append(String.format(POSITION_TEMPLATE,
                    i + 1,
                    positionStats.getPosition().getName(),
                    positionStats.getScore(),
                    positionStats.getGamesCount(),
                    positionStats.getWinrate(),
                    positionStats.getWins(),
                    losses,
                    masteryPercent,
                    confidencePercent,
                    consistencyPercent
            ));
        }

        return stats.toString();
    }

    /**
     * Формирует строку с рекомендуемыми позициями
     */
    private String getRecommendedPositions(PositionStatistics bestPositionStats, PositionStatistics alternativePositionStats) {
        return "*%s* (%.1f%%) • %s (%.1f%%)".formatted(
                bestPositionStats.getPosition().getName(),
                bestPositionStats.getScore(),
                alternativePositionStats.getPosition().getName(),
                alternativePositionStats.getScore()
        );
    }
}
