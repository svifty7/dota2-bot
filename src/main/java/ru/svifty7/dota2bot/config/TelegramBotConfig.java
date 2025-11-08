package ru.svifty7.dota2bot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "telegram")
public class TelegramBotConfig {

    private Bot bot;
    private Group group;

    @Data
    public static class Bot {
        private String name;
        private String token;
    }

    @Data
    public static class Group {
        private String chatId;
    }
}
