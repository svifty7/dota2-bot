package ru.svifty7.dota2bot.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import ru.svifty7.dota2bot.config.TelegramBotConfig;

@Slf4j
@Component
public class TelegramBotService extends TelegramLongPollingBot {

    private final TelegramBotConfig telegramBotConfig;
    private final String groupChatId;

    @Autowired
    public TelegramBotService(TelegramBotConfig telegramBotConfig) {
        super(telegramBotConfig.getBot().getToken());
        this.telegramBotConfig = telegramBotConfig;
        this.groupChatId = telegramBotConfig.getGroup().getChatId();
        log.info("TelegramBotService initialized with bot: {}", telegramBotConfig.getBot().getName());
    }

    @Override
    public String getBotUsername() {
        return telegramBotConfig.getBot().getName();
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            log.debug("Received message: {}", update.getMessage().getText());
        }
    }

    public void sendMessageToGroup(String message) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(groupChatId);
        sendMessage.setText(message);
        sendMessage.setParseMode("Markdown");

        try {
            execute(sendMessage);
            log.info("Message sent to group successfully");
        } catch (TelegramApiException e) {
            log.error("Failed to send message to group: {}", e.getMessage(), e);
        }
    }
}
