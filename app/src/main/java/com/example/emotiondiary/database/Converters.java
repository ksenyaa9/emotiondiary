package com.example.emotiondiary.database;

import androidx.room.TypeConverter;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Converters {

    @TypeConverter
    public static Date fromTimestamp(Long value) {
        return value == null ? null : new Date(value);
    }

    @TypeConverter
    public static Long dateToTimestamp(Date date) {
        return date == null ? null : date.getTime();
    }

    // Преобразование List<String> ↔ String (JSON)
    public static String listToString(List<String> list) {
        if (list == null) return null;
        JSONArray jsonArray = new JSONArray();
        for (String item : list) {
            jsonArray.put(item);
        }
        return jsonArray.toString();
    }

    public static List<String> stringToList(String json) {
        if (json == null) return null;
        List<String> list = new ArrayList<>();
        try {
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                list.add(jsonArray.getString(i));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return list;
    }

    // Типовые конвертеры для Room
    @TypeConverter
    public static String fromStringList(List<String> list) {
        return listToString(list);
    }

    @TypeConverter
    public static List<String> toStringList(String json) {
        return stringToList(json);
    }
}