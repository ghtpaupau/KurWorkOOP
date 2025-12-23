package com.kursovaya;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import java.io.InputStream;
import java.util.Properties;


public class Main {
    public static void main(String[] args) {

        Properties properties = new Properties();
        try (InputStream inputStream = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (inputStream == null) {
                System.out.println("Не удалось найти config.properties в resources");
                return;
            }
            properties.load(inputStream);
        } catch (Exception e) {
            System.out.println("Не удалось загрузить config.properties");
            return;
        }

        String botToken = properties.getProperty("TELEGRAM_BOT_TOKEN");
        String botName = properties.getProperty("TELEGRAM_BOT_NAME");

        if (botToken == null || botName == null) {
            System.out.println("TELEGRAM_BOT_TOKEN или TELEGRAM_BOT_NAME не заданы");
            return;
        }

        try {
            TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
            StudentTimetableBot bot = new StudentTimetableBot(botToken, botName);
            telegramBotsApi.registerBot(bot);
            bot.setCommands();
        } catch (TelegramApiException e) {
            System.out.println("Ошибка telegram: " + e);;
        }



    }
}

