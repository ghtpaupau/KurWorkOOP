package com.kursovaya;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;

public class LetiApiClient {
    private static final String standardUrl = "https://digital.etu.ru/api/mobile";
    private final OkHttpClient client;
    private final TimetableParser parser;

    public LetiApiClient() {
        this.client = new OkHttpClient();
        this.parser = new TimetableParser();
    }

    private String fetchTimetableJson(String groupNumber) throws IOException {
        String url = standardUrl + "/schedule?groupNumber=" + groupNumber;

        Request request = new Request.Builder().url(url).get().addHeader("Accept", "application/json")
                .addHeader("User-Agent", "Mozilla/5.0").build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP ошибка: " + response.code());
            }
            return response.body().string();
        }
    }

    public String getNearLesson(String groupNumber) {
        try {
            String json = fetchTimetableJson(groupNumber);
            return this.parser.parseNearLesson(json, groupNumber);
        } catch (IOException e) {
            return "Возникла ошибка при получении данных: " + e.getMessage();
        }
    }

    public String getDayTable(String day, String weekType, String groupNumber) {
        try {
            String json = fetchTimetableJson(groupNumber);
            return parser.parseDayTimetable(json, groupNumber, day, weekType);
        } catch (IOException e) {
            return "Возникла ошибка при получении данных: " + e.getMessage();
        }
    }

    public String getTomorrowTimetable(String groupNumber) {
        try {
            String json = fetchTimetableJson(groupNumber);
            return parser.parseTomorrowTimetable(json, groupNumber);
        } catch (IOException e) {
            return "Возникла ошибка при получении данных: " + e.getMessage();
        }
    }

    public String getAllTimetable(String weekType, String groupNumber) {
        try {
            String json = fetchTimetableJson(groupNumber);
            return parser.parseWeekTimetable(json, groupNumber, weekType);
        } catch (IOException e) {
            return "Возникла ошибка при получении данных: " + e.getMessage();
        }
    }
}