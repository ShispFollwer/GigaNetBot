package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.models.Employee;
import com.romanov.GigaNetBot.models.Request;
import com.romanov.GigaNetBot.models.Trip;
import com.romanov.GigaNetBot.util.DateTimeUtils;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.ArrayList;
import java.util.List;

@Component
public class MenuBuilder {

    //ГЛАВНОЕ МЕНЮ
    public InlineKeyboardMarkup mainMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // 1 ряд: Сотрудники | Заявки
        rows.add(row(
                button("👥 Сотрудники", "EMPLOYEES"),
                button("📝 Заявки", "REQUESTS")
        ));

        // 2 ряд: Выезды | Отчёты
        rows.add(row(
                button("🚗 Выезды", "TRIPS"),
                button("📊 Отчёты", "REPORTS")
        ));

        return new InlineKeyboardMarkup(rows);
    }


    //ПОДМЕНЮ СОТРУДНИКИ
    public InlineKeyboardMarkup employeesMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        //1 ряд: добавить сотрудника | список всех сотрудников
        rows.add(
                row(
                button("➕ Добавить сотрудника", "EMP_ADD"),
                button("📋 Список сотрудников", "EMP_LIST")
                ));
        // 2 удалить сотрудника
        rows.add(row(button("🗑️ Удалить сотрудника", "EMP_DELETE")));

        //3 ряд: назад - в главное меню
        rows.add(row(button("◀️ Назад в главное меню", "BACK_TO_MAIN")));

        return new InlineKeyboardMarkup(rows);
    }

    // Меню при вводе имени сотрудника
    public InlineKeyboardMarkup addEmployeeMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // 1 ряд: Назад в меню сотрудников
        rows.add(row(button("◀️ Назад в меню сотрудников", "BACK_TO_EMPLOYEES")));

        return new InlineKeyboardMarkup(rows);
    }

    // меню список всех сотрудников
    public InlineKeyboardMarkup employeesListMenu(List<Employee> employees) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if(employees == null  || employees.isEmpty()) {
            //если список пуст показываем только кнопку назад
            rows.add(row(button("◀️ Назад в меню сотрудников", "BACK_TO_EMPLOYEES")));
        }

        // создаем кнопку для каждого сотрудника
        for (Employee emp : employees) {
            String buttonText = "👤 " + emp.getName() + " (id:" + emp.getId() + ")";
            String callBeckData = "EMP_SELECT_" + emp.getId();
            rows.add(row(button(buttonText, callBeckData)));
        }
        // кнопка назад в меню сотрудников
        rows.add(row(button("◀️ Назад в меню сотрудников", "BACK_TO_EMPLOYEES")));

        return new InlineKeyboardMarkup(rows);
    }

    // меню подтверждения удаления сотрудника
    public InlineKeyboardMarkup confirmDeleteMenu(Long employeeId) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // 1 ряд да удалить | отмена
        rows.add(row(button("❌ Да, удалить", "EMP_DELETE_CONFIRM_" + employeeId),
                button("✅ Отмена", "EMP_DELETE_CANCEL_" + employeeId)
        ));

        return  new InlineKeyboardMarkup(rows);
    }

    //  список сотрудников для удаления
    public InlineKeyboardMarkup employeesListMenuForDelete(List<Employee> employees) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (employees == null || employees.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню сотрудников", "BACK_TO_EMPLOYEES")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Employee emp : employees) {
            String buttonText = "🗑️ " + emp.getName();
            String callbackData = "EMP_DELETE_" + emp.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню сотрудников", "BACK_TO_EMPLOYEES")));
        return new InlineKeyboardMarkup(rows);
    }





    //ПОДМЕНЮ ЗАЯВКИ
    public InlineKeyboardMarkup requestsMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // 1 ряд: Добавить заявку | Редактировать заявку
        rows.add(row(
                button("➕ Добавить заявку", "REQ_ADD"),
                button("✏️ Редактировать заявку", "REQ_EDIT")
        ));

        // 2 ряд: Подключить заявку | Закрыть заявку
        rows.add(row(
                button("✅ Подключить заявку", "REQ_CONNECT"),
                button("❌ Закрыть заявку", "REQ_CLOSE")
        ));

        // 3 ряд: Удалить заявку
        rows.add(row(button("🗑️ Удалить заявку", "REQ_DELETE")
        ));

        // 4 ряд: Назад в главное меню
        rows.add(row(button("◀️ Назад в главное меню", "BACK_TO_MAIN")));

        return new InlineKeyboardMarkup(rows);
    }

    // список сотрудников для выбора при создании заявки
    public InlineKeyboardMarkup employeesListForRequest(List<Employee> employees) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (employees == null || employees.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Employee emp : employees) {
            String buttonText = "👤 " + emp.getName();
            String callbackData = "REQ_EMP_SELECT_" + emp.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
        return new InlineKeyboardMarkup(rows);
    }

    // список открытых заявок для подключения
    public InlineKeyboardMarkup openRequestsListMenu(List<Request> requests) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (requests == null || requests.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
            return new InlineKeyboardMarkup(rows);
        }

        // Простые кнопки для выбора
        for (Request req : requests) {
            String buttonText = "Выбрать заявку #" + req.getId();
            String callbackData = "REQ_CONNECT_" + req.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
        return new InlineKeyboardMarkup(rows);
    }

    // список открытых заявок для редактирования
    public InlineKeyboardMarkup openRequestsForEditMenu(List<Request> requests) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (requests == null || requests.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Request req : requests) {
            String buttonText = "✏️ Заявка #" + req.getId();
            String callbackData = "REQ_EDIT_" + req.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
        return new InlineKeyboardMarkup(rows);
    }

    // список открытых заявок для закрытия
    public InlineKeyboardMarkup openRequestsForCloseMenu(List<Request> requests) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (requests == null || requests.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Request req : requests) {
            String buttonText = "❌ Заявка #" + req.getId();
            String callbackData = "REQ_CLOSE_" + req.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
        return new InlineKeyboardMarkup(rows);
    }

    // меню подтверждения закрытия заявки
    public InlineKeyboardMarkup confirmCloseRequestMenu(Long requestId) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(row(
                button("❌ Да, закрыть", "REQ_CLOSE_CONFIRM_" + requestId),
                button("✅ Отмена", "REQ_CLOSE_CANCEL_" + requestId)
        ));

        return new InlineKeyboardMarkup(rows);
    }

    // список открытых заявок для удаления
    public InlineKeyboardMarkup openRequestsForDeleteMenu(List<Request> requests) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (requests == null || requests.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Request req : requests) {
            String buttonText = "🗑️ Заявка #" + req.getId();
            String callbackData = "REQ_DELETE_" + req.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню заявок", "BACK_TO_REQUESTS")));
        return new InlineKeyboardMarkup(rows);
    }

    // меню подтверждения удаления заявки
    public InlineKeyboardMarkup confirmDeleteRequestMenu(Long requestId) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(row(
                button("❌ Да, удалить", "REQ_DELETE_CONFIRM_" + requestId),
                button("✅ Отмена", "REQ_DELETE_CANCEL_" + requestId)
        ));

        return new InlineKeyboardMarkup(rows);
    }



    //ПОДМЕНЮ ВЫЕЗДЫ

    public  InlineKeyboardMarkup tripsMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // 1 ряд добавить выезд | изменить выезд
        rows.add(row(
                button("➕ Добавить выезд", "TRIP_ADD"),
                button("✏️ Изменить выезд", "TRIP_EDIT")
        ));

        // 2 ряд удалить выезд
        rows.add(row(button("🗑️ Удалить выезд", "TRIP_DELETE")
        ));

        // 3 ряд: Назад в главное меню
        rows.add(row(button("◀️ Назад в главное меню", "BACK_TO_MAIN")));

        return new InlineKeyboardMarkup(rows);
    }

    // меню выбора участников выезда
    public InlineKeyboardMarkup tripParticipantsMenu(List<Employee> employees, List<Long> selectedIds) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (employees == null || employees.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню выездов", "BACK_TO_TRIPS")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Employee emp : employees) {
            boolean isSelected = selectedIds != null && selectedIds.contains(emp.getId());
            String buttonText = (isSelected ? "✅ " : "⬜ ") + emp.getName();
            String callbackData = "TRIP_PARTICIPANT_TOGGLE_" + emp.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        // кнопка завершения создания выезда
        rows.add(row(
                button("✅ Завершить создание", "TRIP_FINISH"),
                button("❌ Отмена", "TRIP_CANCEL")
        ));

        return new InlineKeyboardMarkup(rows);
    }

    // список выездов для редактирования
    public InlineKeyboardMarkup tripsForEditMenu(List<Trip> trips) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (trips == null || trips.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню выездов", "BACK_TO_TRIPS")));
            return new InlineKeyboardMarkup(rows);
        }

        java.time.format.DateTimeFormatter formatter =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (Trip trip : trips) {
            String dateStr = trip.getDate() != null ? trip.getDate().format(formatter) : "—";
            String desc = trip.getDescription() != null && trip.getDescription().length() > 25
                    ? trip.getDescription().substring(0, 25) + "..."
                    : trip.getDescription();
            String buttonText = "✏️ #" + trip.getId() + " " + dateStr + " — " + desc;
            String callbackData = "TRIP_EDIT_" + trip.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню выездов", "BACK_TO_TRIPS")));
        return new InlineKeyboardMarkup(rows);
    }

    // список выездов для удаления
    public InlineKeyboardMarkup tripsForDeleteMenu(List<Trip> trips) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (trips == null || trips.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню выездов", "BACK_TO_TRIPS")));
            return new InlineKeyboardMarkup(rows);
        }

        java.time.format.DateTimeFormatter formatter =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (Trip trip : trips) {
            String dateStr = trip.getDate() != null ? trip.getDate().format(formatter) : "—";
            String desc = trip.getDescription() != null && trip.getDescription().length() > 25
                    ? trip.getDescription().substring(0, 25) + "..."
                    : trip.getDescription();
            String buttonText = "🗑️ #" + trip.getId() + " " + dateStr + " — " + desc;
            String callbackData = "TRIP_DELETE_" + trip.getId();
            rows.add(row(button(buttonText, callbackData)));
        }

        rows.add(row(button("◀️ Назад в меню выездов", "BACK_TO_TRIPS")));
        return new InlineKeyboardMarkup(rows);
    }

    // меню подтверждения удаления выезда
    public InlineKeyboardMarkup confirmDeleteTripMenu(Long tripId) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(row(
                button("❌ Да, удалить", "TRIP_DELETE_CONFIRM_" + tripId),
                button("✅ Отмена", "TRIP_DELETE_CANCEL_" + tripId)
        ));

        return new InlineKeyboardMarkup(rows);
    }




    //ПОДМЕНЮ ОТЧЕТЫ

    public InlineKeyboardMarkup reportsMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // 1 ряд отчет по сотруднику | отчет по заявкам
        rows.add(row(button("👤 Отчет по сотруднику", "REP_EMPLOYEE"),
                button("📝 Отчет по заявкам", "REP_REQUESTS")
        ));

        // 2 ряд назад в главное меню
        rows.add(row(button("◀️ Назад в главное меню", "BACK_TO_MAIN")));

        return new InlineKeyboardMarkup(rows);
    }

    // отчет по заявкам - главное меню
    // ===== ОТЧЁТ ПО ЗАЯВКАМ — ГЛАВНОЕ МЕНЮ ПЕРИОДОВ =====
    public InlineKeyboardMarkup reportRequestsMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // Недели
        rows.add(row(button("📅 Текущая неделя", "REP_REQ_CURRENT_WEEK")));
        rows.add(row(button("📅 Прошлая неделя", "REP_REQ_LAST_WEEK")));

        // Месяцы
        rows.add(row(button("📆 " + DateTimeUtils.getCurrentMonthName(), "REP_REQ_CURRENT_MONTH")));
        rows.add(row(button("📆 " + DateTimeUtils.getLastMonthName(), "REP_REQ_LAST_MONTH")));

        // Кварталы
        rows.add(row(button("📊 " + DateTimeUtils.getCurrentQuarterName(), "REP_REQ_CURRENT_QUARTER")));
        rows.add(row(button("📊 " + DateTimeUtils.getLastQuarterName(), "REP_REQ_LAST_QUARTER")));

        // Год
        int currentYear = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Moscow")).getYear();
        rows.add(row(button("🗓️ " + currentYear + " год", "REP_REQ_CURRENT_YEAR")));
        rows.add(row(button("📋 Все заявки", "REP_REQ_ALL")));

        rows.add(row(button("◀️ Назад в меню отчётов", "BACK_TO_REPORTS")));

        return new InlineKeyboardMarkup(rows);
    }

    // отчет по заявкам - фильтр по статусу
    public InlineKeyboardMarkup reportRequestsStatusFilterMenu(String periodKey) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(row(button("📊 Все статусы", "REP_REQ_STATUS_ALL_" + periodKey)));
        rows.add(row(button("🟢 Только открытые", "REP_REQ_STATUS_OPEN_" + periodKey)));
        rows.add(row(button("✅ Только выполненные", "REP_REQ_STATUS_COMPLETED_" + periodKey)));
        rows.add(row(button("❌ Только отменённые", "REP_REQ_STATUS_CANCELLED_" + periodKey)));
        rows.add(row(button("◀️ Назад к выбору периода", "REP_REQUESTS")));

        return new InlineKeyboardMarkup(rows);
    }

    // отчет по сотруднику - выбор сотрудника
    public InlineKeyboardMarkup reportEmployeeSelectMenu(List<Employee> employees) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (employees == null || employees.isEmpty()) {
            rows.add(row(button("◀️ Назад в меню отчётов", "BACK_TO_REPORTS")));
            return new InlineKeyboardMarkup(rows);
        }

        for (Employee emp : employees) {
            rows.add(row(button("👤 " + emp.getName(), "REP_EMP_SELECT_" + emp.getId())));
        }

        rows.add(row(button("◀️ Назад в меню отчётов", "BACK_TO_REPORTS")));
        return new InlineKeyboardMarkup(rows);
    }

    // отчет по сотруднику - выбор периода
    public InlineKeyboardMarkup reportEmployeePeriodMenu(Long employeeId) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(row(button("📅 Текущая неделя", "REP_EMP_CURRENT_WEEK_" + employeeId)));
        rows.add(row(button("📅 Прошлая неделя", "REP_EMP_LAST_WEEK_" + employeeId)));

        rows.add(row(button("📆 " + DateTimeUtils.getCurrentMonthName(),
                "REP_EMP_CURRENT_MONTH_" + employeeId)));
        rows.add(row(button("📆 " + DateTimeUtils.getLastMonthName(),
                "REP_EMP_LAST_MONTH_" + employeeId)));

        rows.add(row(button("📊 " + DateTimeUtils.getCurrentQuarterName(),
                "REP_EMP_CURRENT_QUARTER_" + employeeId)));
        rows.add(row(button("📊 " + DateTimeUtils.getLastQuarterName(),
                "REP_EMP_LAST_QUARTER_" + employeeId)));

        int currentYear = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Moscow")).getYear();
        rows.add(row(button("🗓️ " + currentYear + " год",
                "REP_EMP_CURRENT_YEAR_" + employeeId)));
        rows.add(row(button("📋 За всё время", "REP_EMP_ALL_" + employeeId)));

        rows.add(row(button("◀️ К выбору сотрудника", "REP_EMPLOYEE")));

        return new InlineKeyboardMarkup(rows);
    }



    // создание кнопки
    private InlineKeyboardButton button(String text, String callbackData) {
        InlineKeyboardButton btn = new InlineKeyboardButton();
        btn.setText(text);
        btn.setCallbackData(callbackData);
        return btn;
    }

    // динамическое создание кнопки
    private List<InlineKeyboardButton> row(InlineKeyboardButton... buttons) {
        List<InlineKeyboardButton> row = new ArrayList<>();
        for (InlineKeyboardButton b : buttons) row.add(b);
        return row;
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() > maxLength ? text.substring(0, maxLength) + "..." : text;
    }

    // форматирование суммы
    private String formatRate(double rate) {
        if (rate == Math.floor(rate)) {
            return String.valueOf((long) rate);  // 1500.0 → "1500"
        }
        return String.valueOf(rate);  // 1500.5 → "1500.5"
    }

}
