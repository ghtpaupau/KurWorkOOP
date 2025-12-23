package com.kursovaya;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.commands.SetMyCommands;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.commands.BotCommand;
import org.telegram.telegrambots.meta.api.objects.commands.scope.BotCommandScopeDefault;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import java.util.ArrayList;
import java.util.List;


public class StudentTimetableBot extends TelegramLongPollingBot {

    private final String botToken;
    private final String botName;
    private final LetiApiClient letiApiClient;
    private final AIService aiService;

    public StudentTimetableBot(String token, String botName) {
        this.botToken = token;
        this.botName = botName;
        this.letiApiClient = new LetiApiClient();
        this.aiService = new AIService();

    }

    @Override
    public String getBotToken() {
        return this.botToken;
    }

    @Override
    public String getBotUsername() {
        return this.botName;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        String message = update.getMessage().getText();
        String userName = update.getMessage().getFrom().getUserName();
        long chatId = update.getMessage().getChatId();

        System.out.println("Сообщение: \"" + message + "\" " + "от пользователя "
                + userName + ", chatId (" + chatId + ")");


        try {
            String response = userCommand(message, chatId);
            sendMessage(response, chatId);
        } catch (Exception e) {
            sendMessage("Возникла ошибка при обработки команды", chatId);
            System.out.println("Ошибка обработки команды: " + e);
        }

    }

    private String userCommand(String message, long chatId) {
        //massage = massage.toLowerCase().trim();
        message = message.trim();

        if (message.equals("/start")) {
            start(chatId);
            return help();
        }

        if (message.equals("/help")) {
            return help();
        }

        if (message.startsWith("/near")) {
            String[] info = message.split(" ");
            if (info.length != 2) {
                return "Неверный формат ввода!\n" +
                        "Попробуй так: /near 1234";
            }
            else {
                return letiApiClient.getNearLesson(info[1].trim());
            }
        }

        if (message.startsWith("/day")) {
            String[] info = message.split(" ");
            if (info.length != 4) {
                return "Неверный формат ввода!\n" +
                        "Попробуй так: /day friday odd 1234";
            } else {
                return letiApiClient.getDayTable(info[1].trim(), info[2].trim(), info[3].trim());
            }
        }

        if (message.startsWith("/tomorrow")) {
            String[] info = message.split(" ");
            if (info.length != 2) {
                return "Неверный формат ввода!\n" +
                        "Попробуй так: /tomorrow 1234";
            } else {
                return letiApiClient.getTomorrowTimetable(info[1].trim());
            }
        }

        if (message.startsWith("/all")) {
            String[] info = message.split(" ");
            if (info.length != 3) {
                return "Неверный формат ввода!\n" +
                        "Попробуй так: /all odd 1234";
            } else {
                return letiApiClient.getAllTimetable(info[1].trim(), info[2].trim());
            }
        }

        if (message.startsWith("/ask")) {
            String[] info = message.split(" ");
            StringBuilder stringBuilder = new StringBuilder();
            for (int i = 1; i < info.length; ++i) {
                stringBuilder.append(info[i]).append(" ");
            }
            if (stringBuilder.isEmpty()) {
                return "Отсутствует запрос для чата gpt, попробуй снова";
            }
            return aiService.ask(message);
            //return stringBuilder.toString();
        }

        return "Введена неизвестная команда, попробуй снова!";
    }

    //Потом мб красивее переписать
    private void start(long chatId) {
        String message = "Добро пожаловать!\n\n"
                + "Этот бот поможет тебе следить за расписанием своих занятий, с ним ты точно не пропустишь пары 😇\n"
                + "Если ты вдруг забыл, как пользоваться командами, просто напиши сюда /help 📚\n\n";

        sendHelpBotton(message, chatId);
    }

    //Это тоже мб красивее переписать
    private String help() {
        return "==================\n" +
                "Вот список команд для пользования ботом:\n" +
                "/start: запускает бота\n" +
                "/help: получить основную информацию\n" +
                "/near (группа): узнать ближайшее занятие\n" +
                "/day (день: monday...) (неделя odd/even) (группа): расписание на день\n" +
                "/tomorrow (группа): расписание на завтра\n" +
                "/all (неделя odd/even) (группа): расписание на всю неделю\n" +
                "/ask ... :команда для запроса чату gpt\n" +
                "==================\n";

    }

    public void setCommands() {
        try {
        List<BotCommand> botCommands = new ArrayList<>();
        botCommands.add(new BotCommand("/start","Запустить бота"));
        botCommands.add(new BotCommand("/help","Основная информация"));
        botCommands.add(new BotCommand("/near","Ближайшее занятие"));
        botCommands.add(new BotCommand("/day","Расписание на день для определенной группы"));
        botCommands.add(new BotCommand("/tomorrow","Расписание на завтра"));
        botCommands.add(new BotCommand("/all","Расписание на всю неделю"));
        botCommands.add(new BotCommand("/ask","Вопрос для gpt"));

        SetMyCommands myCommands = new SetMyCommands();
        myCommands.setCommands(botCommands);
        myCommands.setScope(new BotCommandScopeDefault());
        myCommands.setLanguageCode("ru");

        execute(myCommands);
        } catch (TelegramApiException e) {
            System.out.println("Ошибка установки команд: " + e.getMessage());
        }
    }

    private void sendMessage(String message, long chatId) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        sendMessage.disableWebPagePreview();
        sendMessage.enableMarkdown(true);
        sendMessage.setText(message);

        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            sendMessage.setText("Не удалось отправить сообщение: " + e.getMessage());
        }

    }

    private void sendHelpBotton(String message, long chatId) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        sendMessage.setText(message);

        ReplyKeyboardMarkup keyboardMarkup = new ReplyKeyboardMarkup();
        keyboardMarkup.setResizeKeyboard(true);
        keyboardMarkup.setOneTimeKeyboard(false);

        List<KeyboardRow> keyboard = new ArrayList<>();
        KeyboardRow row = new KeyboardRow();
        row.add(new KeyboardButton("/help"));
        keyboard.add(row);
        keyboardMarkup.setKeyboard(keyboard);
        sendMessage.setReplyMarkup(keyboardMarkup);
        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            System.out.println("Ошибка отправки сообщения с кнопкой: " + e.getMessage());
        }
    }
}
