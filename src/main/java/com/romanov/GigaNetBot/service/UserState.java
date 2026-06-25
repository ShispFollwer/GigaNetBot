package com.romanov.GigaNetBot.service;

public enum UserState {
    // Общие состояния
    START,

    // Состояния для сотрудников
    WAITING_EMPLOYEE_NAME,
    WAITING_REQUEST_EMPLOYEE_SELECT,
    WAITING_REQUEST_DATA,
    WAITING_REQUEST_EDIT_DATA,
    WAITING_TRIP_DATA,
    WAITING_TRIP_PARTICIPANTS,
    WAITING_TRIP_EDIT_DATA;
}
