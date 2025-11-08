package ru.svifty7.dota2bot.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.svifty7.dota2bot.config.StratzClient;
import ru.svifty7.dota2bot.dto.stratz.StratzMatchDto;
import ru.svifty7.dota2bot.dto.stratz.StratzPlayerDto;
import ru.svifty7.dota2bot.dto.stratz.StratzPlayerInMatchDto;
import ru.svifty7.dota2bot.dto.stratz.StratzPlayerMatchesResponse;
import ru.svifty7.dota2bot.entity.Match;
import ru.svifty7.dota2bot.entity.Player;
import ru.svifty7.dota2bot.entity.PlayerMatch;
import ru.svifty7.dota2bot.mapper.StratzMapper;
import ru.svifty7.dota2bot.repository.MatchRepository;
import ru.svifty7.dota2bot.repository.PlayerMatchRepository;
import ru.svifty7.dota2bot.repository.PlayerRepository;
import ru.svifty7.dota2bot.util.TransactionHelper;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StratzService {

    private final StratzClient stratzClient;
    private final StratzMapper stratzMapper;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final PlayerMatchRepository playerMatchRepository;
    private final TransactionHelper transactionHelper;

    private static final int API_LIMIT_PER_REQUEST = 100;
    private static final int DEFAULT_MATCHES_TO_FETCH = 30;
    private static final int PARSE_REQUEST_DELAY_MS = 2000;
    private static final int BATCH_REQUEST_DELAY_MS = 3000;

    private static final String MULTI_PLAYER_MATCHES_QUERY_TEMPLATE = """
        query multiPlayer($steamAccountIds: [Long!]!) {
           players(steamAccountIds: $steamAccountIds) {
             steamAccountId
             matches(request: {startDateTime: 1748736000, take: %d, skip: %d}) {
               id
               parsedDateTime
               didRadiantWin
               durationSeconds
               startDateTime
               endDateTime
               gameMode
               lobbyType
               analysisOutcome
               topLaneOutcome
               midLaneOutcome
               bottomLaneOutcome
               players {
                 matchId
                 steamAccountId
                 isRadiant
                 isVictory
                 heroId
                 kills
                 deaths
                 assists
                 numLastHits
                 numDenies
                 goldPerMinute
                 networth
                 experiencePerMinute
                 level
                 gold
                 goldSpent
                 heroDamage
                 towerDamage
                 heroHealing
                 lane
                 position
                 intentionalFeeding
                 role
                 imp
                 award
               }
             }
           }
         }
        """;

    private static final String REQUEST_PARSE_QUERY_TEMPLATE = """
        mutation requestParse($matchId: Long!) {
          retryMatchDownload(matchId: $matchId)
        }
        """;

    public void fetchAndSaveMatches() {
        fetchAndSaveMatches(DEFAULT_MATCHES_TO_FETCH);
    }

    public void fetchAndSaveMatches(int matchesToFetch) {
        if (matchesToFetch <= 0) {
            log.warn("Invalid matchesToFetch: {}, using default {}", matchesToFetch, DEFAULT_MATCHES_TO_FETCH);
            matchesToFetch = DEFAULT_MATCHES_TO_FETCH;
        }

        Instant startTime = Instant.now();
        log.info("=== STARTING STRATZ SYNC (requesting {} matches) ===", matchesToFetch);

        List<Player> players = playerRepository.findAll();
        if (players.isEmpty()) {
            log.warn("No players found in database, aborting sync");
            return;
        }

        List<Long> steamAccountIds = players.stream()
                .map(Player::getAccountId)
                .toList();

        log.info("Fetching matches for {} tracked players: {}", steamAccountIds.size(), steamAccountIds);

        Set<Long> processedMatchIds = new HashSet<>();
        Map<Long, StratzMatchDto> matchesMap = new HashMap<>();
        Map<Long, Map<Long, StratzPlayerInMatchDto>> playerInMatchMap = new HashMap<>();
        int totalFetched = 0;

        int skip = 0;
        while (totalFetched < matchesToFetch) {
            int take = Math.min(API_LIMIT_PER_REQUEST, matchesToFetch - totalFetched);
            log.info("Fetching batch: take={}, skip={}", take, skip);

            String queryWithParams = String.format(MULTI_PLAYER_MATCHES_QUERY_TEMPLATE, take, skip);

            try {
                StratzPlayerMatchesResponse response = stratzClient.query(
                        queryWithParams,
                        Map.of("steamAccountIds", steamAccountIds),
                        StratzPlayerMatchesResponse.class
                );

                if (response == null || response.getPlayers() == null || response.getPlayers().length == 0) {
                    log.warn("Empty response from Stratz API at skip={}, stopping pagination", skip);
                    break;
                }

                log.info("Received batch with {} player records", response.getPlayers().length);

                Map<Long, Player> playersMap = players.stream()
                        .collect(Collectors.toMap(Player::getAccountId, p -> p));

                int batchMatches = collectMatches(
                        response.getPlayers(),
                        matchesMap,
                        playerInMatchMap,
                        playersMap.keySet(),
                        processedMatchIds
                );

                totalFetched += take;
                skip += take;

                log.info("Batch completed: collected {} new matches in this batch, total fetched: {}",
                        batchMatches, totalFetched);

                if (batchMatches == 0) {
                    log.info("No new matches in this batch, stopping pagination");
                    break;
                }

                if (totalFetched < matchesToFetch) {
                    try {
                        Thread.sleep(BATCH_REQUEST_DELAY_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        log.warn("Sleep interrupted between batches");
                        break;
                    }
                }

            } catch (Exception e) {
                log.error("Error fetching batch at skip={}: {}", skip, e.getMessage());
                if (totalFetched == 0) {
                    log.error("First batch failed, aborting sync");
                    throw e;
                }
                break;
            }
        }

        int totalMatches = matchesMap.size();
        int totalPlayerMatches = playerInMatchMap.values().stream()
                .mapToInt(Map::size)
                .sum();

        if (totalMatches == 0) {
            log.warn("No matches collected after pagination (0 total) - nothing to save");
            return;
        }

        log.info("Pagination completed: collected {} unique matches with {} total player entries",
                totalMatches, totalPlayerMatches);

        Map<Long, Player> playersMap = players.stream()
                .collect(Collectors.toMap(Player::getAccountId, p -> p));

        List<Match> matchesToSave = new ArrayList<>();
        Map<Long, List<PlayerMatch>> playerMatchesByMatch = new HashMap<>();

        int validMatches = prepareAndValidate(
                matchesMap,
                playerInMatchMap,
                playersMap,
                matchesToSave,
                playerMatchesByMatch
        );

        if (validMatches == 0) {
            log.warn("No valid matches after validation (0/{}) - nothing to save", totalMatches);
            return;
        }

        int validPlayerMatches = playerMatchesByMatch.values().stream()
                .mapToInt(List::size)
                .sum();

        log.info("Validation completed: {}/{} matches valid, {} player_match entries ready to save",
                validMatches, totalMatches, validPlayerMatches);

        int successfulMatches = 0;
        int failedMatches = 0;

        for (Match match : matchesToSave) {
            List<PlayerMatch> playerMatches = playerMatchesByMatch.get(match.getMatchId());
            if (playerMatches == null || playerMatches.isEmpty()) {
                log.warn("No player matches found for match {}, skipping", match.getMatchId());
                continue;
            }

            try {
                transactionHelper.runInTransaction(() -> {
                    Match savedMatch = matchRepository.save(match);
                    log.debug("Saved match {} to database", savedMatch.getMatchId());

                    playerMatches.forEach(pm -> pm.setMatch(savedMatch));
                    playerMatchRepository.saveAll(playerMatches);
                    log.debug("Saved {} player_match records for match {}",
                            playerMatches.size(), savedMatch.getMatchId());
                });
                successfulMatches++;

            } catch (Exception e) {
                failedMatches++;
                log.error("Failed to save match {} and its player data: {}",
                        match.getMatchId(), e.getMessage());
            }
        }

        long durationSeconds = (Instant.now().toEpochMilli() - startTime.toEpochMilli()) / 1000;
        log.info("=== STRATZ SYNC COMPLETED ===");
        log.info("Summary: Successfully saved {}/{} matches, {} failed. {} player entries total. Duration: {}s",
                successfulMatches, validMatches, failedMatches, validPlayerMatches, durationSeconds);
    }

    private int collectMatches(
            StratzPlayerDto[] playerDtos,
            Map<Long, StratzMatchDto> matchesMap,
            Map<Long, Map<Long, StratzPlayerInMatchDto>> playerInMatchMap,
            Set<Long> trackedPlayerIds,
            Set<Long> processedMatchIds
    ) {
        AtomicInteger newMatches = new AtomicInteger(0);
        AtomicInteger skippedMatches = new AtomicInteger(0);
        AtomicInteger skippedPlayers = new AtomicInteger(0);
        AtomicInteger requestedParsing = new AtomicInteger(0);
        AtomicInteger duplicateMatches = new AtomicInteger(0);

        for (StratzPlayerDto playerDto : playerDtos) {
            if (playerDto == null || playerDto.getMatches() == null || playerDto.getMatches().isEmpty()) {
                log.trace("Skipped player {} - no matches",
                        playerDto != null ? playerDto.getSteamAccountId() : "null");
                continue;
            }

            for (StratzMatchDto matchDto : playerDto.getMatches()) {
                if (matchDto == null || matchDto.getId() == null) {
                    continue;
                }

                Long matchId = matchDto.getId();

                if (processedMatchIds.contains(matchId)) {
                    duplicateMatches.incrementAndGet();
                    log.trace("Skipped match {} - already processed in this sync", matchId);
                    continue;
                }

                processedMatchIds.add(matchId);

                if (matchDto.getParsedDateTime() == null) {
                    skippedMatches.incrementAndGet();
                    log.debug("Match {} not parsed yet, requesting reparse", matchId);
                    try {
                        stratzClient.query(REQUEST_PARSE_QUERY_TEMPLATE, Map.of("matchId", matchId));
                        requestedParsing.incrementAndGet();
                        log.debug("Successfully requested parse for match {}", matchId);

                        try {
                            Thread.sleep(PARSE_REQUEST_DELAY_MS);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            log.warn("Sleep interrupted between parse requests");
                        }

                    } catch (Exception e) {
                        log.warn("Failed to request parse for match {}: {}", matchId, e.getMessage());
                    }
                    continue;
                }

                if (matchDto.getGameMode() == null || matchDto.getGameMode().isUnknown()
                        || matchDto.getLobbyType() == null || matchDto.getLobbyType().isUnknown()) {
                    skippedMatches.incrementAndGet();
                    log.trace("Skipped match {} - UNKNOWN enum", matchId);
                    continue;
                }

                if (!matchesMap.containsKey(matchId)) {
                    newMatches.incrementAndGet();
                }

                matchesMap.putIfAbsent(matchId, matchDto);

                Map<Long, StratzPlayerInMatchDto> matchPlayers =
                        playerInMatchMap.computeIfAbsent(matchId, k -> new HashMap<>());

                if (matchDto.getPlayers() != null && !matchDto.getPlayers().isEmpty()) {
                    for (StratzPlayerInMatchDto playerInMatch : matchDto.getPlayers()) {
                        if (playerInMatch == null || playerInMatch.getSteamAccountId() == null) {
                            continue;
                        }

                        if (playerInMatch.getLane() == null || playerInMatch.getLane().isUnknown()
                                || playerInMatch.getPosition() == null || playerInMatch.getPosition().isUnknown()
                                || playerInMatch.getRole() == null || playerInMatch.getRole().isUnknown()) {
                            skippedPlayers.incrementAndGet();
                            log.trace("Skipped player {} in match {} - UNKNOWN enum",
                                    playerInMatch.getSteamAccountId(), matchId);
                            continue;
                        }

                        if (!trackedPlayerIds.contains(playerInMatch.getSteamAccountId())) {
                            skippedPlayers.incrementAndGet();
                            log.trace("Skipped player {} - not in tracked list",
                                    playerInMatch.getSteamAccountId());
                            continue;
                        }

                        matchPlayers.putIfAbsent(playerInMatch.getSteamAccountId(), playerInMatch);
                    }
                }
            }
        }

        if (duplicateMatches.get() > 0) {
            log.debug("Filtered out {} duplicate matches (already processed in this sync)", duplicateMatches.get());
        }
        if (skippedMatches.get() > 0) {
            log.debug("Filtered out {} matches with UNKNOWN enum in this batch", skippedMatches.get());
        }
        if (skippedPlayers.get() > 0) {
            log.debug("Filtered out {} player entries (UNKNOWN or not tracked) in this batch", skippedPlayers.get());
        }
        if (requestedParsing.get() > 0) {
            log.info("Requested parsing for {} unparsed matches", requestedParsing.get());
        }

        return newMatches.get();
    }

    private int prepareAndValidate(
            Map<Long, StratzMatchDto> matchesMap,
            Map<Long, Map<Long, StratzPlayerInMatchDto>> playerInMatchMap,
            Map<Long, Player> playersMap,
            List<Match> matchesToSave,
            Map<Long, List<PlayerMatch>> playerMatchesByMatch
    ) {
        Set<Long> existingMatchIds = matchRepository.findAllIdsByMatchIdIn(matchesMap.keySet());
        List<Long> playerAccountIds = new ArrayList<>(playersMap.keySet());
        List<PlayerMatch> existingPlayerMatches = playerMatchRepository
                .findAllByMatchIdsAndAccountIds(matchesMap.keySet(), playerAccountIds);

        Map<Long, Set<Long>> existingPlayerMatchesMap = existingPlayerMatches.stream()
                .collect(Collectors.groupingBy(
                        pm -> pm.getMatch().getMatchId(),
                        Collectors.mapping(pm -> pm.getPlayer().getAccountId(), Collectors.toSet())
                ));

        log.info("Found {} existing matches, {} existing player_match entries in DB",
                existingMatchIds.size(), existingPlayerMatches.size());

        int validMatchCount = 0;
        int rejectedMatches = 0;
        AtomicInteger skippedExisting = new AtomicInteger(0);

        for (Map.Entry<Long, StratzMatchDto> matchEntry : matchesMap.entrySet()) {
            Long matchId = matchEntry.getKey();
            StratzMatchDto matchDto = matchEntry.getValue();
            Map<Long, StratzPlayerInMatchDto> playersInMatch = playerInMatchMap.get(matchId);

            if (playersInMatch == null || playersInMatch.isEmpty()) {
                log.trace("Skipped match {} - no valid players", matchId);
                continue;
            }

            if (existingMatchIds.contains(matchId)) {
                skippedExisting.incrementAndGet();
                log.trace("Skipped match {} - already exists in DB", matchId);
                continue;
            }

            try {
                Match match = stratzMapper.toMatch(matchDto);

                if (!isValidMatch(match)) {
                    rejectedMatches++;
                    log.warn("Rejected match {} - validation failed", matchId);
                    continue;
                }

                List<PlayerMatch> validPlayerMatches = new ArrayList<>();
                Set<Long> existingAccountsInMatch = existingPlayerMatchesMap.getOrDefault(matchId, Set.of());
                boolean matchIsValid = true;

                for (Map.Entry<Long, StratzPlayerInMatchDto> playerEntry : playersInMatch.entrySet()) {
                    Long steamAccountId = playerEntry.getKey();
                    StratzPlayerInMatchDto playerDto = playerEntry.getValue();

                    if (existingAccountsInMatch.contains(steamAccountId)) {
                        log.trace("Skipped player {} in match {} - already exists",
                                steamAccountId, matchId);
                        continue;
                    }

                    Player player = playersMap.get(steamAccountId);
                    if (player == null) {
                        log.warn("Rejected match {} - player {} not found in tracked list",
                                matchId, steamAccountId);
                        matchIsValid = false;
                        break;
                    }

                    try {
                        PlayerMatch playerMatch = stratzMapper.toPlayerMatch(playerDto);

                        if (!isValidPlayerMatch(playerMatch)) {
                            log.warn("Rejected match {} - player {} has invalid data",
                                    matchId, steamAccountId);
                            matchIsValid = false;
                            break;
                        }

                        playerMatch.setPlayer(player);
                        playerMatch.setMatch(match);
                        validPlayerMatches.add(playerMatch);

                    } catch (Exception e) {
                        log.error("Rejected match {} - error mapping player {}: {}",
                                matchId, steamAccountId, e.getMessage());
                        matchIsValid = false;
                        break;
                    }
                }

                if (matchIsValid && !validPlayerMatches.isEmpty()) {
                    matchesToSave.add(match);
                    playerMatchesByMatch.put(matchId, validPlayerMatches);
                    validMatchCount++;
                    log.trace("Prepared match {} with {} players for save",
                            matchId, validPlayerMatches.size());
                }

            } catch (Exception e) {
                rejectedMatches++;
                log.error("Rejected match {} - error mapping: {}", matchId, e.getMessage());
            }
        }

        if (skippedExisting.get() > 0) {
            log.info("Skipped {} matches already in database", skippedExisting.get());
        }
        if (rejectedMatches > 0) {
            log.warn("Rejected {} matches due to validation errors", rejectedMatches);
        }

        return validMatchCount;
    }

    private boolean isValidMatch(Match match) {
        if (match == null || match.getMatchId() == null) {
            return false;
        }

        return match.getGameMode() != null && !match.getGameMode().isUnknown()
                && match.getLobbyType() != null && !match.getLobbyType().isUnknown();
    }

    private boolean isValidPlayerMatch(PlayerMatch playerMatch) {
        if (playerMatch == null) {
            return false;
        }

        return playerMatch.getLane() != null && !playerMatch.getLane().isUnknown()
                && playerMatch.getPosition() != null && !playerMatch.getPosition().isUnknown()
                && playerMatch.getRole() != null && !playerMatch.getRole().isUnknown();
    }
}
