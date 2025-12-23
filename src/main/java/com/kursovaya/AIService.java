package com.kursovaya;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.*;

import java.io.InputStream;
import java.util.Properties;

public class AIService {

    private final OkHttpClient client;
    private String apiKey;

    public AIService() {
        this.client = new OkHttpClient();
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
        this.apiKey = properties.getProperty("AI_KEY");
    }



    public String ask (String message) {
        if (this.apiKey == null) {
            System.out.println("AI_KEY не задан");
            return "Не удалось сделать запрос";
        }
        JsonObject object = new JsonObject();
        object.addProperty("model", "gpt-4o-mini");
        JsonArray messages = new JsonArray();
        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");
        userMessage.addProperty("content", message);
        messages.add(userMessage);

        object.add("messages", messages);
        object.addProperty("temperature", 0.8);

        MediaType json = MediaType.get("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(object.toString(), json);

        Request request = new Request.Builder().url("https://api.openai.com/v1/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .post(body).build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                return "Возникла ошибка при запросе к API gpt: " + response.body().string();
            }
            String responseJson = response.body().string();
            JsonObject responseObj = JsonParser.parseString(responseJson).getAsJsonObject();
            JsonArray choices = responseObj.getAsJsonArray("choices");
            JsonObject text = choices.get(0).getAsJsonObject().getAsJsonObject("message");
            return text.get("content").getAsString();
        } catch (java.io.IOException e) {
            return "Возникла ошибка при работа с ИИ: " + e.getMessage();
        }
    }
}
