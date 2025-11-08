package ru.svifty7.dota2bot.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.svifty7.dota2bot.service.StratzService;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduledTasks {

    private final StratzService stratzService;

    @Scheduled(cron = "0 7 */3 * * *")
    public void updateMatches() {
        try {
            stratzService.fetchAndSaveMatches();
        } catch (Exception e) {
            log.error("Error scheduled updating recent matches", e);
        }
    }
}
