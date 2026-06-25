package com.romanov.GigaNetBot.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UserStateManager {
    // chatId → текущее состояние
    private final Map<Long, UserState> userStates = new ConcurrentHashMap<>();

    // chatId → временные данные (например, введённое имя)
    private final Map<Long, Map<String, String>> userData = new ConcurrentHashMap<>();

    // ===== Управление состоянием =====
    public void setState(Long chatId, UserState state) {
        userStates.put(chatId, state);
    }

    public UserState getState(Long chatId) {
        return userStates.get(chatId);
    }

    public void clearState(Long chatId) {
        userStates.remove(chatId);
        userData.remove(chatId);
    }



    // ===== Управление данными =====
    public void setData(Long chatId, String key, String value) {
        userData.computeIfAbsent(chatId, k -> new ConcurrentHashMap<>())
                .put(key, value);
    }

    public String getData(Long chatId, String key) {
        Map<String, String> data = userData.get(chatId);
        return data != null ? data.get(key) : null;
    }

    public void clearData(Long chatId) {
        userData.remove(chatId);
    }

}
