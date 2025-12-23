package com.kursovaya;

import com.google.gson.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

public class TimetableParser {
    private static final String[] days = {
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"
    };

    private JsonObject parseJson(String json, String groupNumber) throws Exception {
        JsonObject jsonObject = JsonParser.parseString(json).getAsJsonObject();
        JsonObject groupData = jsonObject.getAsJsonObject(groupNumber);

        if (groupData == null) {
            throw new Exception("Группа " + groupNumber + " не найдена");
        }
        return groupData;
    }

    public String parseNearLesson(String json, String groupNumber) {
        try {
            JsonObject groupData = parseJson(json, groupNumber);
            JsonObject days = groupData.getAsJsonObject("days");

            LocalDate today = LocalDate.now();
            int currentDay = today.getDayOfWeek().getValue() - 1;
            LocalTime currentTime = LocalTime.now();

            for (int offset = 0; offset < 7; offset++) {
                int dayIndex = (currentDay + offset) % 7;
                String dayKey = String.valueOf(dayIndex);

                if (!days.has(dayKey)) continue;

                JsonObject day = days.getAsJsonObject(dayKey);
                JsonArray lessons = day.getAsJsonArray("lessons");
                if (lessons == null) continue;

                for (JsonElement lessonEl : lessons) {
                    JsonObject lesson = lessonEl.getAsJsonObject();

                    if (offset == 0) {
                        LocalTime startTime = LocalTime.parse(lesson.get("start_time").getAsString());
                        if (startTime.isBefore(currentTime)) continue;
                    }

                    return formatLesson(lesson, day.get("name").getAsString(), groupNumber);
                }
            }

            return "Занятий в ближайшее время не нашлось";

        } catch (Exception e) {
            return "Произошла ошибка во время парсинга: " + e.getMessage();
        }
    }

    // (/day...)
    public String parseDayTimetable(String json, String groupNumber, String dayName, String weekType) {
        try {
            int dayIndex = getDayIndex(dayName);
            int weekNumber = getWeekNumber(weekType);

            if (dayIndex == -1) {
                return "Неверный день недели";
            }
            if (weekNumber == 0) {
                return "Неверный тип недели (even/odd)";
            }

            JsonObject groupData = parseJson(json, groupNumber);
            JsonObject days = groupData.getAsJsonObject("days");
            String dayKey = String.valueOf(dayIndex);

            if (!days.has(dayKey)) {
                return "В " + dayName + " занятий нет";
            }

            JsonObject day = days.getAsJsonObject(dayKey);
            JsonArray lessons = day.getAsJsonArray("lessons");

            if (lessons == null || lessons.size() == 0) {
                return "В " + dayName + " занятий нет";
            }

            List<JsonObject> filteredLessons = filterAndSortLessons(lessons, weekNumber);

            if (filteredLessons.isEmpty()) {
                return "В " + dayName + " (" + getWeekType(weekNumber) + " неделя) занятий нет";
            }

            return formatDayTimetable(filteredLessons, day.get("name").getAsString(),
                    groupNumber, getWeekType(weekNumber));

        } catch (Exception e) {
            return "Произошла ошибка во время парсинга: " + e.getMessage();
        }
    }

    public String parseTomorrowTimetable(String json, String groupNumber) {
        try {
            LocalDate tomorrow = LocalDate.now().plusDays(1);
            int dayIndex = tomorrow.getDayOfWeek().getValue() - 1;
            //if (dayIndex == 6) dayIndex = 0;
            if (dayIndex == 6) {
                return "Завтра воскресенье, занятий нет, можно и отдохнуть немного)";
            }

            String dayName = days[dayIndex];
            String weekType = getCurrentWeekType();

            return parseDayTimetable(json, groupNumber, dayName, weekType);

        } catch (Exception e) {
            return "Произошла ошибка во время парсинга: " + e.getMessage();
        }
    }


    //парсер на неделю (/all...)
    public String parseWeekTimetable(String json, String groupNumber, String weekType) {
        try {
            int weekNumber = getWeekNumber(weekType);
            if (weekNumber == 0) {
                return "Неверный тип недели";
            }

            JsonObject groupData = parseJson(json, groupNumber);
            JsonObject days = groupData.getAsJsonObject("days");

            StringBuilder result = new StringBuilder();
            result.append("Расписание на ").append((weekType.equals("even") ? "четную" : "нечетную")).append(" неделю для группы ")
                    .append(groupNumber).append("\n\n");

            boolean hasLessons = false;

            for (int i = 0; i < 7; i++) {
                String dayKey = String.valueOf(i);
                if (!days.has(dayKey)) continue;

                JsonObject day = days.getAsJsonObject(dayKey);
                JsonArray lessons = day.getAsJsonArray("lessons");
                if (lessons == null) continue;

                List<JsonObject> dayLessons = filterAndSortLessons(lessons, weekNumber);
                if (dayLessons.isEmpty()) continue;

                hasLessons = true;
                result.append(formatDayForWeek(day.get("name").getAsString(), dayLessons));
            }

            if (!hasLessons) {
                return "На " + weekType + " неделю занятий нет";
            }

            return result.toString();

        } catch (Exception e) {
            return "Произошла ошибка во время парсинга: " + e.getMessage();
        }
    }


    //фильтрует занятия по типу недели (odd/even) и по времени старта занятий
    private List<JsonObject> filterAndSortLessons(JsonArray lessons, int targetWeek) {
        List<JsonObject> result = new ArrayList<>();

        for (JsonElement lessonEl : lessons) {
            JsonObject lesson = lessonEl.getAsJsonObject();
            int lessonWeek = lesson.get("week").getAsInt();

            if (targetWeek == 0 || lessonWeek == targetWeek) {
                result.add(lesson);
            }
        }

        result.sort((a, b) -> {
            String timeA = a.get("start_time").getAsString();
            String timeB = b.get("start_time").getAsString();
            return timeA.compareTo(timeB);
        });

        return result;
    }

    //для ближайшего занятия (/near...)
    private String formatLesson(JsonObject lesson, String dayName, String groupNumber) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ближайшее занятие для группы ").append(groupNumber).append("\n\n");
        sb.append("День: ").append(dayName).append("\n");
        sb.append("Время: ").append(lesson.get("start_time").getAsString())
                .append(" - ").append(lesson.get("end_time").getAsString()).append("\n");
        sb.append("Предмет: ").append(lesson.get("name").getAsString()).append("\n");
        sb.append("Тип: ").append(lesson.get("subjectType").getAsString()).append("\n");

        String teacher = lesson.get("teacher").getAsString();
        if (!teacher.isEmpty()) sb.append("Преподаватель: ").append(teacher).append("\n");

        String room = lesson.get("room").getAsString();
        if (!room.isEmpty()) sb.append("Аудитория: ").append(room).append("\n");

        if (lesson.get("form").getAsString().equals("online")) {
            sb.append("Формат: Онлайн\n");
        }

        return sb.toString();
    }


    //это для одного определенного дня (/day...)
    private String formatDayTimetable(List<JsonObject> lessons, String dayName,
                                      String groupNumber, String weekType) {
        StringBuilder sb = new StringBuilder();
        sb.append(dayName).append(" (").append(weekType)
                .append(" неделя) для группы ").append(groupNumber).append("\n\n");

        for (JsonObject lesson : lessons) {
            sb.append("Время: ").append(lesson.get("start_time").getAsString())
                    .append(" - ").append(lesson.get("end_time").getAsString()).append("\n");
            sb.append("Предмет: ").append(lesson.get("name").getAsString()).append("\n");
            sb.append("Тип: ").append(lesson.get("subjectType").getAsString()).append("\n");

            String teacher = lesson.get("teacher").getAsString();
            if (!teacher.isEmpty()) sb.append("Преподаватель: ").append(teacher).append("\n");

            String room = lesson.get("room").getAsString();
            if (!room.isEmpty()) sb.append("Аудитория: ").append(room).append("\n");

            if (lesson.get("form").getAsString().equals("online")) {
                sb.append("Формат: Онлайн\n");
            }

            String comment = lesson.get("comment").getAsString();
            if (!comment.isEmpty()) sb.append("Примечание: ").append(comment).append("\n");

            sb.append("---\n");
        }

        return sb.toString();
    }

    //это для all week (/all....)
    private String formatDayForWeek(String dayName, List<JsonObject> lessons) {
        StringBuilder sb = new StringBuilder();
        sb.append(dayName).append(":\n");

        for (JsonObject lesson : lessons) {
            sb.append(lesson.get("start_time").getAsString())
                    .append("-").append(lesson.get("end_time").getAsString()).append("\n");
            sb.append(lesson.get("name").getAsString())
                    .append(" (").append(lesson.get("subjectType").getAsString()).append(")");

            String room = lesson.get("room").getAsString();
            if (!room.isEmpty()) sb.append(" - ауд. ").append(room);

            sb.append("\n");
        }
        sb.append("\n");

        return sb.toString();
    }

    private int getDayIndex(String dayName) {
        dayName = dayName.toLowerCase();
        for (int i = 0; i < days.length; i++) {
            if (days[i].equals(dayName)) return i;
        }
        return -1;
    }

    private int getWeekNumber(String weekType) {
        weekType = weekType.toLowerCase();
        if (weekType.equals("odd") || weekType.equals("нечетная")) {
            return 1;
        }
        if (weekType.equals("even") || weekType.equals("четная")) {
            return 2;
        }
        return 0;
    }

    private String getWeekType(int weekNumber) {
        return (weekNumber == 1) ? "нечетная" : "четная";
    }

    /*
    private String getCurrentWeekType() {
        LocalDate now = LocalDate.now();
        int weekOfYear = now.getDayOfYear() / 7;
        return (weekOfYear % 2 == 0) ? "even" : "odd";
    }

     */

    private String getCurrentWeekType() {
        LocalDate startOfStudyYear = LocalDate.of(2025, 9, 1);
        LocalDate now = LocalDate.now();
        long weeksBetween = java.time.temporal.ChronoUnit.WEEKS.between(startOfStudyYear, now);
        return (weeksBetween % 2 == 0) ? "odd" : "even";
    }

}