package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.config.BotConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.commands.DeleteMyCommands;
import org.telegram.telegrambots.meta.api.methods.commands.SetMyCommands;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.commands.BotCommand;
import org.telegram.telegrambots.meta.api.objects.commands.scope.BotCommandScopeDefault;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;

@Component
public class TelegramBot extends TelegramLongPollingBot {

    private static final Logger logger = LoggerFactory.getLogger(TelegramBot.class);

    private final BotConfig config;
    private final MessageHandler messageHandler;
    private final CallbackHandler callbackHandler;

    static final String HELP_TEXT =
            "Этот бот предназначен для учета заявок промоутеров\n\n" +
                    "и расчета заработной платы за указанный период\n\n" +
                    "команды:\n\n" +
                    "/start - запуск бота\n" +
                    "/help - помощь в использовании бота";

    public TelegramBot(BotConfig config,
                       MessageHandler messageHandler,
                       CallbackHandler callbackHandler) {
        super(config.getBotToken());
        this.config = config;
        this.messageHandler = messageHandler;
        this.callbackHandler = callbackHandler;

        logger.info("🤖 TelegramBot создан");
    }

    public void setBotCommands() {
        List<BotCommand> commands = new ArrayList<>();
        commands.add(new BotCommand("start", "Запуск бота"));
        commands.add(new BotCommand("help", "Помощь в использовании"));

        try {
            // Сначала удаляем старые команды (очистка кэша)
            execute(new DeleteMyCommands(new BotCommandScopeDefault(), null));
            logger.info("🗑️ Старые команды удалены");

            // Устанавливаем новые команды
            execute(new SetMyCommands(commands, new BotCommandScopeDefault(), null));
            logger.info("✅ Команды бота установлены");
        } catch (TelegramApiException e) {
            logger.error("❌ Ошибка установки команд: " + e.getMessage());
        }
    }

    @Override
    public String getBotUsername() {
        return config.getBotName();
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            messageHandler.handle(update.getMessage(), this);
        } else if (update.hasCallbackQuery()) {
            callbackHandler.handle(update.getCallbackQuery(), this);
        }
    }

    public void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            logger.error("Ошибка отправки сообщения: " + e.getMessage());
        }
    }


    public void sendMessage(Long chatId, String text, String parseMode) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        if (parseMode != null) {
            message.setParseMode(parseMode);
        }

        try {
            execute(message);
        } catch (TelegramApiException e) {
            logger.error("Ошибка отправки сообщения: " + e.getMessage());
        }
    }

    public void sendMessage(Long chatId, String text, InlineKeyboardMarkup keyboard) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        message.setReplyMarkup(keyboard);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            logger.error("Ошибка отправки сообщения: " + e.getMessage());
        }
    }
}