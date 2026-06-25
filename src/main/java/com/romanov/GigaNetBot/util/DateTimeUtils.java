package com.romanov.GigaNetBot.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

public class DateTimeUtils {

    private static final ZoneId MOSCOW_ZONE = ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static String formatMoscow(Instant instant) {
        if (instant == null) return "—";
        return instant.atZone(MOSCOW_ZONE).format(FORMATTER);
    }

    public static String formatDateMoscow(Instant instant) {
        if (instant == null) return "—";
        return instant.atZone(MOSCOW_ZONE).format(DATE_FORMATTER);
    }

    public static String formatWeekRange(Instant start, Instant end) {
        String s = start.atZone(MOSCOW_ZONE).format(DATE_FORMATTER);
        String e = end.atZone(MOSCOW_ZONE).format(DATE_FORMATTER);
        return s + " — " + e;
    }

    // ===== НЕДЕЛИ =====
    public static Instant getCurrentWeekStart() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return monday.atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getCurrentWeekEnd() {
        return getCurrentWeekStart().plus(Duration.ofDays(7));
    }

    public static Instant getLastWeekStart() {
        return getCurrentWeekStart().minus(Duration.ofDays(7));
    }

    public static Instant getLastWeekEnd() {
        return getCurrentWeekStart();
    }

    // ===== МЕСЯЦЫ =====
    public static Instant getCurrentMonthStart() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        LocalDate firstDay = today.withDayOfMonth(1);
        return firstDay.atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getCurrentMonthEnd() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        LocalDate firstDayNextMonth = today.withDayOfMonth(1).plusMonths(1);
        return firstDayNextMonth.atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getLastMonthStart() {
        return getCurrentMonthStart().minus(Duration.ofDays(1))
                .atZone(MOSCOW_ZONE).toLocalDate()
                .withDayOfMonth(1)
                .atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getLastMonthEnd() {
        return getCurrentMonthStart();
    }

    // ===== КВАРТАЛЫ =====
    public static Instant getCurrentQuarterStart() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        int month = today.getMonthValue();
        int quarterStartMonth = ((month - 1) / 3) * 3 + 1;
        LocalDate firstDay = LocalDate.of(today.getYear(), quarterStartMonth, 1);
        return firstDay.atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getCurrentQuarterEnd() {
        return getCurrentQuarterStart().atZone(MOSCOW_ZONE).toLocalDate()
                .plusMonths(3)
                .atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getLastQuarterStart() {
        return getCurrentQuarterStart().atZone(MOSCOW_ZONE).toLocalDate()
                .minusMonths(3)
                .atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getLastQuarterEnd() {
        return getCurrentQuarterStart();
    }

    // ===== ГОД =====
    public static Instant getCurrentYearStart() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        LocalDate jan1 = LocalDate.of(today.getYear(), 1, 1);
        return jan1.atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    public static Instant getCurrentYearEnd() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        LocalDate jan1NextYear = LocalDate.of(today.getYear() + 1, 1, 1);
        return jan1NextYear.atStartOfDay(MOSCOW_ZONE).toInstant();
    }

    // ===== НАЗВАНИЯ ПЕРИОДОВ =====
    public static String getCurrentQuarterName() {
        int month = LocalDate.now(MOSCOW_ZONE).getMonthValue();
        int quarter = (month - 1) / 3 + 1;
        return "Q" + quarter + " " + LocalDate.now(MOSCOW_ZONE).getYear();
    }

    public static String getLastQuarterName() {
        LocalDate today = LocalDate.now(MOSCOW_ZONE);
        int month = today.getMonthValue();
        int currentQuarter = (month - 1) / 3 + 1;
        int lastQuarter = currentQuarter == 1 ? 4 : currentQuarter - 1;
        int year = currentQuarter == 1 ? today.getYear() - 1 : today.getYear();
        return "Q" + lastQuarter + " " + year;
    }

    public static String getCurrentMonthName() {
        return LocalDate.now(MOSCOW_ZONE)
                .format(DateTimeFormatter.ofPattern("LLLL yyyy"))
                .substring(0, 1).toUpperCase()
                + LocalDate.now(MOSCOW_ZONE)
                .format(DateTimeFormatter.ofPattern("LLLL yyyy")).substring(1);
    }

    public static String getLastMonthName() {
        return LocalDate.now(MOSCOW_ZONE).minusMonths(1)
                .format(DateTimeFormatter.ofPattern("LLLL yyyy"))
                .substring(0, 1).toUpperCase()
                + LocalDate.now(MOSCOW_ZONE).minusMonths(1)
                .format(DateTimeFormatter.ofPattern("LLLL yyyy")).substring(1);
    }
}