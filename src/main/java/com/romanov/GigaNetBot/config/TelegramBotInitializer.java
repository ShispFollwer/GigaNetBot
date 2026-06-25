package com.romanov.GigaNetBot.config;

import com.romanov.GigaNetBot.service.TelegramBot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.updates.DeleteWebhook;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Component
public class TelegramBotInitializer {

    private static final Logger logger = LoggerFactory.getLogger(TelegramBotInitializer.class);

    private final TelegramBot telegramBot;

    public TelegramBotInitializer(TelegramBot telegramBot) {
        this.telegramBot = telegramBot;
    }

    @EventListener({ContextRefreshedEvent.class})
    public void init() {
        try {
            // 1. Создаём API
            TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);

            // 2. Удаляем старый webhook (если был) — отдельно, с обработкой ошибки
            try {
                DeleteWebhook deleteWebhook = new DeleteWebhook();
                telegramBot.execute(deleteWebhook);
                logger.info("🗑️ Старый webhook успешно удалён");
            } catch (TelegramApiException e) {
                // Не критично — webhook мог отсутствовать
                logger.warn("⚠️ Не удалось удалить webhook (не критично): {}", e.getMessage());
            } catch (Exception e) {
                logger.warn("⚠️ Неожиданная ошибка при удалении webhook: {}", e.getMessage());
            }

            // 3. Регистрируем бота
            telegramBotsApi.registerBot(telegramBot);
            logger.info("✅ Бот зарегистрирован в Telegram API");

            // 4. Устанавливаем команды меню
            try {
                telegramBot.setBotCommands();
                logger.info("✅ Команды бота установлены");
            } catch (Exception e) {
                logger.error("❌ Ошибка установки команд: {}", e.getMessage());
            }

        } catch (TelegramApiException e) {
            logger.error("❌ Критическая ошибка регистрации бота: {}", e.getMessage(), e);
        }
    }
}