package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.models.Employee;
import com.romanov.GigaNetBot.models.Request;
import com.romanov.GigaNetBot.models.RequestStatus;
import com.romanov.GigaNetBot.models.Trip;
import com.romanov.GigaNetBot.repository.EmployeeRepository;
import com.romanov.GigaNetBot.util.DateTimeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;

import static io.micrometer.common.util.StringUtils.truncate;


@Component
public class CallbackHandler {

    private static final Logger logger = LoggerFactory.getLogger(CallbackHandler.class);

    private final MenuBuilder menuBuilder;
    private final UserStateManager userStateManager;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;
    private final RequestService requestService;
    private  final TripService tripService;

    public CallbackHandler(MenuBuilder menuBuilder, UserStateManager userStateManager, EmployeeRepository employeeRepository, EmployeeService employeeService, RequestService requestService, TripService tripService) {
        this.menuBuilder = menuBuilder;
        this.userStateManager = userStateManager;
        this.employeeRepository = employeeRepository;
        this.employeeService = employeeService;
        this.requestService = requestService;
        this.tripService = tripService;
    }



    public void handle(CallbackQuery callback, TelegramBot bot) {
        String data = callback.getData();
        Long chatId = callback.getMessage().getChatId();
        Integer messageId = callback.getMessage().getMessageId();

        logger.info("Получен callback: {}", data);

        String text = "";
        InlineKeyboardMarkup keyboard = null;



        // динамические кнопки

        if (data.startsWith("REQ_EMP_SELECT_")) {
            handleRequestEmployeeSelect(data, chatId, messageId, bot);
            return;
        }
        if (data.startsWith("EMP_DELETE_CONFIRM_")) {
            handleDeleteConfirm(data, chatId, messageId, bot);
            return;
        }
        if (data.startsWith("EMP_DELETE_CANCEL_")) {
            handleDeleteCancel(data, chatId, messageId, bot);
            return;
        }
        if (data.startsWith("EMP_DELETE_")) {
            handleDeleteRequest(data, chatId, messageId, bot);
            return;
        }
        if (data.startsWith("EMP_SELECT_")) {
            handleEmployeeSelect(data, chatId, messageId, bot);
            return;
        }
        if (data.startsWith("REQ_CONNECT_")) {
            handleRequestConnect(data, chatId, messageId, bot);
            return;
        }
        if (data.startsWith("REQ_EDIT_")) {
            handleRequestEdit(data, chatId, messageId, bot);
            return;
        }

        // удаление заявки — подтверждение
        if (data.startsWith("REQ_DELETE_CONFIRM_")) {
            handleRequestDeleteConfirm(data, chatId, messageId, bot);
            return;
        }
        // удаление заявки — отмена
        if (data.startsWith("REQ_DELETE_CANCEL_")) {
            handleRequestDeleteCancel(data, chatId, messageId, bot);
            return;
        }
        // Удаление заявки — выбор
        if (data.startsWith("REQ_DELETE_")) {
            handleRequestDeleteSelect(data, chatId, messageId, bot);
            return;
        }
        // закрытие заявки — подтверждение
        if (data.startsWith("REQ_CLOSE_CONFIRM_")) {
            handleRequestCloseConfirm(data, chatId, messageId, bot);
            return;
        }
        //  закрытие заявки — отмена
        if (data.startsWith("REQ_CLOSE_CANCEL_")) {
            handleRequestCloseCancel(data, chatId, messageId, bot);
            return;
        }
        //  закрытие заявки — выбор
        if (data.startsWith("REQ_CLOSE_")) {
            handleRequestCloseSelect(data, chatId, messageId, bot);
            return;
        }

        // выезд — переключение участника
        if (data.startsWith("TRIP_PARTICIPANT_TOGGLE_")) {
            handleTripParticipantToggle(data, chatId, messageId, bot);
            return;
        }
        // выезд — завершение
        if (data.equals("TRIP_FINISH")) {
            handleTripFinish(chatId, messageId, bot);
            return;
        }
        // выезд — отмена
        if (data.equals("TRIP_CANCEL")) {
            handleTripCancel(chatId, messageId, bot);
            return;
        }

        // редактирование выезда — выбор
        if (data.startsWith("TRIP_EDIT_")) {
            handleTripEdit(data, chatId, messageId, bot);
            return;
        }

        // удаление выезда — подтверждение (ПЕРЕД общим TRIP_DELETE_)
        if (data.startsWith("TRIP_DELETE_CONFIRM_")) {
            handleTripDeleteConfirm(data, chatId, messageId, bot);
            return;
        }
        // удаление выезда - отмена
        if (data.startsWith("TRIP_DELETE_CANCEL_")) {
            handleTripDeleteCancel(data, chatId, messageId, bot);
            return;
        }
        // удаление выезда — выбор
        if (data.startsWith("TRIP_DELETE_")) {
            handleTripDeleteSelect(data, chatId, messageId, bot);
            return;
        }

        // отчёт по заявкам — фильтр по статусу
        if (data.startsWith("REP_REQ_STATUS_")) {
            handleReportRequestsStatus(data, chatId, messageId, bot);
            return;
        }


        // отчёт по сотруднику — выбор сотрудника
        if (data.startsWith("REP_EMP_SELECT_")) {
            handleReportEmployeeSelect(data, chatId, messageId, bot);
            return;
        }
        // отчёт по сотруднику — выбор периода (формат: REP_EMP_<PERIOD>_<empId>)
        if (data.startsWith("REP_EMP_") && !data.equals("REP_EMPLOYEE")) {
            handleReportEmployeePeriod(data, chatId, messageId, bot);
            return;
        }

        switch (data) {
            // ===== ГЛАВНОЕ МЕНЮ =====

            // назад в главное меню
            case "BACK_TO_MAIN":
                userStateManager.clearState(chatId);
                text = "🏠 Главное меню.\nВыберите раздел:";
                keyboard = menuBuilder.mainMenu();
                break;

            // ===== РАЗДЕЛЫ ГЛАВНОГО МЕНЮ =====
            case "EMPLOYEES":
                text = "👥 Управление сотрудниками.\nВыберите действие:";
                keyboard = menuBuilder.employeesMenu();
                break;
            // СОТРУДНИКИ

            // Возврат в меню сотрудников (с очисткой FSM)
            case "BACK_TO_EMPLOYEES":
                userStateManager.clearState(chatId);
                text = "👥 Управление сотрудниками.\nВыберите действие:";
                keyboard = menuBuilder.employeesMenu();
                break;

            // сотрудники добавление
            case "EMP_ADD":
                userStateManager.setState(chatId, UserState.WAITING_EMPLOYEE_NAME);
                text = "➕ Добавление сотрудника.\n\n" +
                        "Введите имя сотрудника или его @username.\n\n" +
                        "Примеры:\n" +
                        "• Иван Иванов\n" +
                        "• @AnnaBaranova23";
                keyboard = menuBuilder.addEmployeeMenu();
                break;

            // список всех сотрудников
            case "EMP_LIST":  //
                List<Employee> employees = employeeRepository.findAll();
                if (employees.isEmpty()) {
                    text = "📋 Список сотрудников:\n\n" +
                            "📭 Пока нет ни одного сотрудника.\n\n" +
                            "Добавьте первого через меню выше.";
                    keyboard = menuBuilder.employeesMenu();
                } else {
                    text = "📋 Список сотрудников (всего: " + employees.size() ;
                    keyboard = menuBuilder.employeesListMenu(employees);
                }
                break;

            // сотрудники удаление
            case "EMP_DELETE":
                List<Employee> employeesForDelete = employeeRepository.findAll();

                if (employeesForDelete.isEmpty()) {
                    text = "🗑️ Удаление сотрудника.\n\n📭 Нет сотрудников для удаления.";
                    keyboard = menuBuilder.employeesMenu();
                } else {
                    text = "🗑️ Удаление сотрудника.\n\nВыберите сотрудника для удаления:";
                    keyboard = menuBuilder.employeesListMenuForDelete(employeesForDelete);
                }
                break;


            // ЗАЯВКИ

            case "REQUESTS":
                userStateManager.clearState(chatId);
                text = "📝 Управление заявками.\nВыберите действие:";
                keyboard = menuBuilder.requestsMenu();
                break;

            // добавление новой заявки
            case "REQ_ADD":
                List<Employee> employeesForRequest = employeeService.findAll();
                if (employeesForRequest.isEmpty()) {
                    text = "➕ Создание заявки.\n\n📭 Сначала добавьте хотя бы одного сотрудника.";
                    keyboard = menuBuilder.requestsMenu();
                } else {
                    userStateManager.setState(chatId, UserState.WAITING_REQUEST_EMPLOYEE_SELECT);
                    text = "➕ Создание заявки.\n\nШаг 1 из 2: выберите сотрудника, оформившего заявку:";
                    keyboard = menuBuilder.employeesListForRequest(employeesForRequest);
                }
                break;

            // подключение заявки
            case "REQ_CONNECT":
                List<Request> openRequests = requestService.findByCondition(RequestStatus.OPEN);
                if (openRequests.isEmpty()) {
                    text = "✅ Подключение заявки.\n\n📭 Нет открытых заявок.";
                    keyboard = menuBuilder.requestsMenu();
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append("✅ Выберите заявку для подключения:\n\n");

                    for (Request req : openRequests) {
                        String empName = req.getCooperator() != null
                                ? req.getCooperator().getName()
                                : "не указан";

                        sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("📋 Заявка #").append(req.getId()).append("\n");
                        sb.append("🕐 Открыта: ").append(DateTimeUtils.formatMoscow(req.getTimeOfCreation())).append("\n");
                        sb.append("👤 Сотрудник: ").append(empName).append("\n");
                        sb.append("🏠 Адрес: ").append(req.getAddress()).append("\n");
                        sb.append("👤 Клиент: ").append(req.getSubName()).append("\n");
                        sb.append("📞 Телефон: ").append(req.getPhoneNumber()).append("\n");
                        sb.append("💵 Сумма: ").append(req.getRate()).append(" ₽\n");
                    }

                    sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                    sb.append("Нажмите кнопку для подключения:");

                    text = sb.toString();
                    keyboard = menuBuilder.openRequestsListMenu(openRequests);
                }
                break;

            // редактирование заявки
            case "REQ_EDIT":
                List<Request> openRequestsForEdit = requestService.findByCondition(RequestStatus.OPEN);
                if (openRequestsForEdit.isEmpty()) {
                    text = "✏️ Редактирование заявки.\n\n📭 Нет открытых заявок для редактирования.\n\n" +
                            "Можно редактировать только заявки в статусе «Открыта».";
                    keyboard = menuBuilder.requestsMenu();
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append("✏️ Выберите заявку для редактирования:\n\n");

                    for (Request req : openRequestsForEdit) {
                        String empName = req.getCooperator() != null
                                ? req.getCooperator().getName()
                                : "не указан";

                        sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("📋 Заявка #").append(req.getId()).append("\n");
                        sb.append("🕐 Открыта: ").append(DateTimeUtils.formatMoscow(req.getTimeOfCreation())).append("\n");
                        sb.append("👤 Сотрудник: ").append(empName).append("\n");
                        sb.append("🏠 Адрес: ").append(req.getAddress()).append("\n");
                        sb.append("👤 Клиент: ").append(req.getSubName()).append("\n");
                        sb.append("📞 Телефон: ").append(req.getPhoneNumber()).append("\n");
                        sb.append("💵 Сумма: ").append(req.getRate()).append(" ₽\n");
                    }

                    sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                    sb.append("Нажмите кнопку для редактирования:");

                    text = sb.toString();
                    keyboard = menuBuilder.openRequestsForEditMenu(openRequestsForEdit);
                }
                break;

            // удаление заявки
            case "REQ_DELETE":
                List<Request> openRequestsForDelete = requestService.findByCondition(RequestStatus.OPEN);
                if (openRequestsForDelete.isEmpty()) {
                    text = "🗑️ Удаление заявки.\n\n📭 Нет открытых заявок для удаления.\n\n" +
                            "Удалить можно только заявки в статусе «Открыта».";
                    keyboard = menuBuilder.requestsMenu();
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append("🗑️ Выберите заявку для удаления:\n\n");

                    for (Request req : openRequestsForDelete) {
                        String empName = req.getCooperator() != null
                                ? req.getCooperator().getName()
                                : "не указан";

                        sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("📋 Заявка #").append(req.getId()).append("\n");
                        sb.append("🕐 Открыта: ").append(DateTimeUtils.formatMoscow(req.getTimeOfCreation())).append("\n");
                        sb.append("👤 Сотрудник: ").append(empName).append("\n");
                        sb.append("🏠 Адрес: ").append(req.getAddress()).append("\n");
                        sb.append("👤 Клиент: ").append(req.getSubName()).append("\n");
                        sb.append("📞 Телефон: ").append(req.getPhoneNumber()).append("\n");
                        sb.append("💵 Сумма: ").append(req.getRate()).append(" ₽\n");
                    }

                    sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                    sb.append("⚠️ Удаление нельзя отменить!");

                    text = sb.toString();
                    keyboard = menuBuilder.openRequestsForDeleteMenu(openRequestsForDelete);
                }
                break;

            // закрытие заявки
            case "REQ_CLOSE":
                List<Request> openRequestsForClose = requestService.findByCondition(RequestStatus.OPEN);
                if (openRequestsForClose.isEmpty()) {
                    text = "❌ Закрытие заявки.\n\n📭 Нет открытых заявок для закрытия.\n\n" +
                            "Закрыть можно только заявки в статусе «Открыта».";
                    keyboard = menuBuilder.requestsMenu();
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append("❌ Выберите заявку для закрытия (отмены):\n\n");

                    for (Request req : openRequestsForClose) {
                        String empName = req.getCooperator() != null
                                ? req.getCooperator().getName()
                                : "не указан";

                        sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("📋 Заявка #").append(req.getId()).append("\n");
                        sb.append("🕐 Открыта: ").append(DateTimeUtils.formatMoscow(req.getTimeOfCreation())).append("\n");
                        sb.append("👤 Сотрудник: ").append(empName).append("\n");
                        sb.append("🏠 Адрес: ").append(req.getAddress()).append("\n");
                        sb.append("👤 Клиент: ").append(req.getSubName()).append("\n");
                        sb.append("📞 Телефон: ").append(req.getPhoneNumber()).append("\n");
                        sb.append("💵 Сумма: ").append(req.getRate()).append(" ₽\n");
                    }

                    sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                    sb.append("⚠️ Закрытая заявка НЕ будет учтена в расчёте зарплаты!");

                    text = sb.toString();
                    keyboard = menuBuilder.openRequestsForCloseMenu(openRequestsForClose);
                }
                break;

            // возвращение в меню заявок
            case "BACK_TO_REQUESTS":
                userStateManager.clearState(chatId);
                text = "📝 Управление заявками.\nВыберите действие:";
                keyboard = menuBuilder.requestsMenu();
                break;


            // ВЫЕЗДЫ

            // назад в меню выезды
            case "BACK_TO_TRIPS":
                userStateManager.clearState(chatId);
                text = "🚗 Управление выездами.\nВыберите действие:";
                keyboard = menuBuilder.tripsMenu();
                break;

            case "TRIPS":
                text = "🚗 Управление выездами.\nВыберите действие:";
                keyboard = menuBuilder.tripsMenu();
                break;

            // добавление выезда
            case "TRIP_ADD":
                userStateManager.setState(chatId, UserState.WAITING_TRIP_DATA);
                text = "➕ Добавление выезда.\n\n" +
                        "Отправьте ОДНИМ сообщением 3 строки:\n\n" +
                        "1️⃣ Дата выезда (ДД.ММ.ГГГГ)\n" +
                        "2️⃣ Описание выезда\n" +
                        "3️⃣ Стоимость в скобках\n\n" +
                        "Пример:\n" +
                        "21.06.2026\n" +
                        "Выезд в ТЦ «Океан»\n" +
                        "(5000)";
                keyboard = menuBuilder.tripsMenu();
                break;

            // изменения данных выезда
            case "TRIP_EDIT":
                List<Trip> allTrips = tripService.findAll();
                if (allTrips.isEmpty()) {
                    text = "✏️ Изменение выезда.\n\n📭 Нет выездов для редактирования.";
                    keyboard = menuBuilder.tripsMenu();
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append("✏️ Выберите выезд для редактирования:\n\n");

                    java.time.format.DateTimeFormatter formatter =
                            java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

                    for (Trip trip : allTrips) {
                        String dateStr = trip.getDate() != null ? trip.getDate().format(formatter) : "—";
                        sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("🚗 Выезд #").append(trip.getId()).append("\n");
                        sb.append("📅 Дата: ").append(dateStr).append("\n");
                        sb.append("📝 Описание: ").append(trip.getDescription()).append("\n");
                        sb.append("💵 Стоимость: ").append(trip.getCost()).append(" ₽\n");
                        sb.append("👥 Участников: ").append(
                                trip.getParticipants() != null ? trip.getParticipants().size() : 0
                        ).append("\n");
                    }

                    sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                    sb.append("Нажмите на выезд для редактирования:");

                    text = sb.toString();
                    keyboard = menuBuilder.tripsForEditMenu(allTrips);
                }
                break;

            // удаление выезда
            case "TRIP_DELETE":
                List<Trip> allTripsForDelete = tripService.findAll();
                if (allTripsForDelete.isEmpty()) {
                    text = "🗑️ Удаление выезда.\n\n📭 Нет выездов для удаления.";
                    keyboard = menuBuilder.tripsMenu();
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append("🗑️ Выберите выезд для удаления:\n\n");

                    java.time.format.DateTimeFormatter formatter =
                            java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

                    for (Trip trip : allTripsForDelete) {
                        String dateStr = trip.getDate() != null ? trip.getDate().format(formatter) : "—";
                        sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("🚗 Выезд #").append(trip.getId()).append("\n");
                        sb.append("📅 Дата: ").append(dateStr).append("\n");
                        sb.append("📝 Описание: ").append(trip.getDescription()).append("\n");
                        sb.append("💵 Стоимость: ").append(trip.getCost()).append(" ₽\n");
                        sb.append("👥 Участников: ").append(
                                trip.getParticipants() != null ? trip.getParticipants().size() : 0
                        ).append("\n");
                    }

                    sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");
                    sb.append("⚠️ Удаление нельзя отменить!");

                    text = sb.toString();
                    keyboard = menuBuilder.tripsForDeleteMenu(allTripsForDelete);
                }
                break;




            // ОТЧЕТЫ

            case "REPORTS":
                text = "👤 Отчет по сотруднику.\n\nВыберите сотрудника для формирования отчёта:";
                keyboard = menuBuilder.reportsMenu();
                break;

            // отчет по заявкам

            case "REP_REQUESTS":
                userStateManager.clearState(chatId);
                text = "📝 Отчёт по заявкам.\n\nВыберите период:";
                keyboard = menuBuilder.reportRequestsMenu();
                break;

            // Недели
            case "REP_REQ_CURRENT_WEEK":
                text = "📅 Текущая неделя\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getCurrentWeekStart(),
                                DateTimeUtils.getCurrentWeekEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("CURRENT_WEEK");
                break;

            case "REP_REQ_LAST_WEEK":
                text = "📅 Прошлая неделя\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getLastWeekStart(),
                                DateTimeUtils.getLastWeekEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("LAST_WEEK");
                break;

// Месяцы
            case "REP_REQ_CURRENT_MONTH":
                text = "📆 " + DateTimeUtils.getCurrentMonthName() + "\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getCurrentMonthStart(),
                                DateTimeUtils.getCurrentMonthEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("CURRENT_MONTH");
                break;

            case "REP_REQ_LAST_MONTH":
                text = "📆 " + DateTimeUtils.getLastMonthName() + "\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getLastMonthStart(),
                                DateTimeUtils.getLastMonthEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("LAST_MONTH");
                break;

// Кварталы
            case "REP_REQ_CURRENT_QUARTER":
                text = "📊 " + DateTimeUtils.getCurrentQuarterName() + "\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getCurrentQuarterStart(),
                                DateTimeUtils.getCurrentQuarterEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("CURRENT_QUARTER");
                break;

            case "REP_REQ_LAST_QUARTER":
                text = "📊 " + DateTimeUtils.getLastQuarterName() + "\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getLastQuarterStart(),
                                DateTimeUtils.getLastQuarterEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("LAST_QUARTER");
                break;

// Год
            case "REP_REQ_CURRENT_YEAR":
                text = "🗓️ " + java.time.LocalDate.now(java.time.ZoneId.of("Europe/Moscow")).getYear() + " год\n" +
                        DateTimeUtils.formatWeekRange(
                                DateTimeUtils.getCurrentYearStart(),
                                DateTimeUtils.getCurrentYearEnd()) + "\n\n" +
                        "Выберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("CURRENT_YEAR");
                break;

            case "REP_REQ_ALL":
                text = "📋 Все заявки (за всё время)\n\nВыберите фильтр по статусу:";
                keyboard = menuBuilder.reportRequestsStatusFilterMenu("ALL");
                break;


            case "REP_EMPLOYEE":
                userStateManager.clearState(chatId);
                List<Employee> employeesForReport = employeeService.findAll();
                if (employeesForReport.isEmpty()) {
                    text = "👤 Отчёт по сотруднику.\n\n📭 Нет сотрудников для отчёта.";
                    keyboard = menuBuilder.reportsMenu();
                } else {
                    text = "👤 Отчёт по сотруднику.\n\nВыберите сотрудника:";
                    keyboard = menuBuilder.reportEmployeeSelectMenu(employeesForReport);
                }
                break;



            default:
                text = "❓ Неизвестное действие: " + data;
        }

        editMessage(chatId, messageId, text, keyboard, bot);
    }

    private void editMessage(Long chatId, Integer messageId, String text,
                             InlineKeyboardMarkup keyboard, TelegramBot bot) {

        EditMessageText edit = new EditMessageText();
        edit.setChatId(String.valueOf(chatId));
        edit.setMessageId(messageId);
        edit.setText(text);
        edit.setReplyMarkup(keyboard);

        try {
            bot.execute(edit);
        } catch (TelegramApiException e) {
            logger.error("Ошибка редактирования: " + e.getMessage());
        }

    }

    //обработка выбора конкретного сотрудника
    private void handleEmployeeSelect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("EMP_SELECT_".length()));
            var optional = employeeRepository.findById(empId);

            if (optional.isPresent()) {
                Employee emp = optional.get();
                String text = "👤 Сотрудник: " + emp.getName() + "\n" +
                        "🆔 ID: " + emp.getId() + "\n\n" +
                        "Заявок: " + (emp.getRequestList() != null ? emp.getRequestList().size() : 0) + "\n" +
                        "Выездов: " + (emp.getTrips() != null ? emp.getTrips().size() : 0);

                editMessage(chatId, messageId, text, menuBuilder.employeesListMenu(employeeRepository.findAll()), bot);
            } else {
                editMessage(chatId, messageId,
                        "❌ Сотрудник не найден.",
                        menuBuilder.employeesMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
            editMessage(chatId, messageId,
                    "❌ Некорректный ID сотрудника.",
                    menuBuilder.employeesMenu(), bot);
        }
    }

    // запрос на удаление сотрудника
    private void handleDeleteRequest(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("EMP_DELETE_".length()));
            var optional = employeeRepository.findById(empId);

            if (optional.isPresent()) {
                Employee emp = optional.get();
                String text = "⚠️ Удаление сотрудника\n\n" +
                        "👤 " + emp.getName() + "\n" +
                        "🆔 ID: " + emp.getId() + "\n\n" +
                        "Вы уверены? Это действие нельзя отменить.\n" +
                        "Все заявки сотрудника также будут удалены.";
                var keyboard = menuBuilder.confirmDeleteMenu(empId);
                editMessage(chatId, messageId, text, keyboard, bot);
            } else {
                editMessage(chatId, messageId, "❌ Сотрудник не найден.", menuBuilder.employeesMenu(), bot);
            }
        }catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
        }
    }

    // подтверждение удаления сотрудника
    private void handleDeleteConfirm(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("EMP_DELETE_CONFIRM_".length()));

            // ✅ Используем сервис с @Transactional
            boolean deleted = employeeService.deleteEmployee(empId);

            if (deleted) {
                logger.info("✅ Сотрудник с id={} удалён", empId);
                String text = "✅ Сотрудник успешно удалён.\n\nВыберите действие:";
                var keyboard = menuBuilder.employeesMenu();
                editMessage(chatId, messageId, text, keyboard, bot);
            } else {
                editMessage(chatId, messageId, "❌ Сотрудник не найден.",
                        menuBuilder.employeesMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
            editMessage(chatId, messageId, "❌ Некорректный ID.",
                    menuBuilder.employeesMenu(), bot);
        }
    }

    // отмена удаления сотрудника
    private void handleDeleteCancel(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("EMP_DELETE_CANCEL_".length()));
            var optional = employeeRepository.findById(empId);

            if (optional.isPresent()) {
                Employee emp = optional.get();
                String text = "✅ Удаление отменено.\n\n" +
                        "👤 " + emp.getName() + "\n" +
                        "🆔 ID: " + emp.getId();
                var keyboard = menuBuilder.employeesMenu();
                editMessage(chatId, messageId, text, keyboard, bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
        }
    }

    // подключение заявки
    private void handleRequestConnect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_CONNECT_".length()));
            boolean connected = requestService.connectRequest(requestId);

            if (connected) {
                var optional = requestService.findById(requestId);
                if (optional.isPresent()) {
                    Request req = optional.get();

                    String empName = req.getCooperator() != null
                            ? req.getCooperator().getName()
                            : "не указан";

                    String text = "✅ Заявка #" + req.getId() + " подключена!\n\n" +
                            "👤 Сотрудник: " + empName + "\n" +
                            "🏠 Адрес: " + req.getAddress() + "\n" +
                            "👤 Клиент: " + req.getSubName() + "\n" +
                            "📞 Телефон: " + req.getPhoneNumber() + "\n" +
                            "💵 Сумма: " + req.getRate() + " ₽\n\n" +
                            "🕐 Открыта: " + DateTimeUtils.formatMoscow(req.getTimeOfCreation()) + "\n" +
                            "🕐 Подключена: " + DateTimeUtils.formatMoscow(req.getConnectedAt()) + "\n\n" +
                            "✅ Заявка выполнена и будет учтена при расчёте ЗП.";

                    bot.sendMessage(chatId, text, menuBuilder.requestsMenu());
                }
            } else {
                bot.sendMessage(chatId,
                        "❌ Не удалось подключить заявку.\n" +
                                "Возможно, она уже выполнена или отменена.",
                        menuBuilder.requestsMenu());
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
        }
    }

    // редактирование заявки - показываем данные и ждем ввод
    private void handleRequestEdit(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_EDIT_".length()));
            var optional = requestService.findById(requestId);

            if (optional.isEmpty()) {
                bot.sendMessage(chatId, "❌ Заявка не найдена.", menuBuilder.requestsMenu());
                return;
            }

            Request req = optional.get();

            if (req.getCondition() != RequestStatus.OPEN) {
                bot.sendMessage(chatId,
                        "❌ Можно редактировать только открытые заявки.\n" +
                                "Эта заявка в статусе: " + req.getCondition(),
                        menuBuilder.requestsMenu());
                return;
            }

            String empName = req.getCooperator() != null
                    ? req.getCooperator().getName()
                    : "не указан";

            // ✅ Сохраняем ID редактируемой заявки
            userStateManager.setData(chatId, "EDIT_REQUEST_ID", requestId.toString());

            // ✅ Устанавливаем состояние (используйте .name() если setState принимает String)
            userStateManager.setState(chatId, UserState.WAITING_REQUEST_EDIT_DATA);

            String text = "✏️ Редактирование заявки #" + req.getId() + "\n\n" +
                    "👤 Сотрудник: " + empName + "\n" +
                    "🏠 Адрес: " + req.getAddress() + "\n" +
                    "👤 Клиент: " + req.getSubName() + "\n" +
                    "📞 Телефон: " + req.getPhoneNumber() + "\n" +
                    "💵 Сумма: " + req.getRate() + " ₽\n\n" +
                    "Отправьте ОДНИМ сообщением 4 строки с новыми данными:\n\n" +
                    "1️⃣ Новый адрес\n" +
                    "2️⃣ Новый телефон\n" +
                    "3️⃣ Новое имя клиента\n" +
                    "4️⃣ Новая сумма в скобках\n\n" +
                    "Пример:\n" +
                    "ул. Пушкина 20\n" +
                    "+79991234567\n" +
                    "Пётр Сидоров\n" +
                    "(2000)";

            editMessage(chatId, messageId, text, menuBuilder.requestsMenu(), bot);

        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
        }
    }

    // выбор сотрудника для создания новой заявки
    private void handleRequestEmployeeSelect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("REQ_EMP_SELECT_".length()));
            var optional = employeeService.findById(empId);

            if (optional.isPresent()) {
                Employee emp = optional.get();

                // Сохраняем ID выбранного сотрудника
                userStateManager.setData(chatId, "REQUEST_EMPLOYEE_ID", empId.toString());
                userStateManager.setState(chatId, UserState.WAITING_REQUEST_DATA);

                String text = "➕ Создание заявки.\n\n" +
                        "✅ Сотрудник: " + emp.getName() + "\n\n" +
                        "Шаг 2 из 2: отправьте сообщением  стандарт заявки" +
                        "первые 4 строки должны содержать:\n\n" +
                        "1️⃣ Адрес выезда\n" +
                        "2️⃣ Телефон клиента\n" +
                        "3️⃣ Имя абонента\n" +
                        "4️⃣ Стоимость заявки в скобках\n\n" +
                        "Пример:\n" +
                        "г. Симферополь. ул. Ленина 15\n" +
                        "+79001234567\n" +
                        "Иван Иванов\n" +
                        "Тариф 1000 Мб (1500 руб)";
                var keyboard = menuBuilder.requestsMenu();
                editMessage(chatId, messageId, text, keyboard, bot);
            } else {
                editMessage(chatId, messageId, "❌ Сотрудник не найден.",
                        menuBuilder.requestsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID: " + data);
        }
    }

    // выбор заявки для удаления
    private void handleRequestDeleteSelect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_DELETE_".length()));
            var optional = requestService.findById(requestId);

            if (optional.isPresent()) {
                Request req = optional.get();

                if (req.getCondition() != RequestStatus.OPEN) {
                    bot.sendMessage(chatId,
                            "❌ Можно удалять только открытые заявки.\n" +
                                    "Эта заявка в статусе: " + req.getCondition(),
                            menuBuilder.requestsMenu());
                    return;
                }

                String empName = req.getCooperator() != null
                        ? req.getCooperator().getName()
                        : "не указан";

                String text = "⚠️ Удаление заявки #" + req.getId() + "\n\n" +
                        "👤 Сотрудник: " + empName + "\n" +
                        "🏠 Адрес: " + req.getAddress() + "\n" +
                        "👤 Клиент: " + req.getSubName() + "\n" +
                        "📞 Телефон: " + req.getPhoneNumber() + "\n" +
                        "💵 Сумма: " + req.getRate() + " ₽\n\n" +
                        "Вы уверены? Это действие нельзя отменить.";

                editMessage(chatId, messageId, text,
                        menuBuilder.confirmDeleteRequestMenu(requestId), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID заявки: {}", data);
        }
    }

    // подтверждение удаления заявки
    private void handleRequestDeleteConfirm(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_DELETE_CONFIRM_".length()));

            boolean deleted = requestService.deleteRequest(requestId);

            if (deleted) {
                String text = "✅ Заявка #" + requestId + " успешно удалена.\n\n" +
                        "Выберите действие:";
                editMessage(chatId, messageId, text, menuBuilder.requestsMenu(), bot);
            } else {
                editMessage(chatId, messageId,
                        "❌ Не удалось удалить заявку.\n" +
                                "Возможно, она уже не в статусе «Открыта».",
                        menuBuilder.requestsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID заявки: {}", data);
        }
    }

    // отмена удаления заявки
    private void handleRequestDeleteCancel(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_DELETE_CANCEL_".length()));
            var optional = requestService.findById(requestId);

            if (optional.isPresent()) {
                String text = "✅ Удаление отменено.\n\n" +
                        "Заявка #" + requestId + " остаётся в системе.\n\n" +
                        "Выберите действие:";
                editMessage(chatId, messageId, text, menuBuilder.requestsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID заявки: {}", data);
        }
    }

    // выбор заявки для закрытия
    private void handleRequestCloseSelect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_CLOSE_".length()));
            var optional = requestService.findById(requestId);

            if (optional.isPresent()) {
                Request req = optional.get();

                if (req.getCondition() != RequestStatus.OPEN) {
                    bot.sendMessage(chatId,
                            "❌ Можно закрывать только открытые заявки.\n" +
                                    "Эта заявка в статусе: " + req.getCondition(),
                            menuBuilder.requestsMenu());
                    return;
                }

                String empName = req.getCooperator() != null
                        ? req.getCooperator().getName()
                        : "не указан";

                String text = "❌ Закрытие заявки #" + req.getId() + "\n\n" +
                        "👤 Сотрудник: " + empName + "\n" +
                        "🏠 Адрес: " + req.getAddress() + "\n" +
                        "👤 Клиент: " + req.getSubName() + "\n" +
                        "📞 Телефон: " + req.getPhoneNumber() + "\n" +
                        "💵 Сумма: " + req.getRate() + " ₽\n\n" +
                        "⚠️ Закрытая заявка НЕ будет учтена в расчёте зарплаты.\n\n" +
                        "Вы уверены?";

                editMessage(chatId, messageId, text,
                        menuBuilder.confirmCloseRequestMenu(requestId), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID заявки: {}", data);
        }
    }

    // подтверждение закрытия заявки
    private void handleRequestCloseConfirm(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_CLOSE_CONFIRM_".length()));

            boolean closed = requestService.closeRequest(requestId);

            if (closed) {
                String text = "✅ Заявка #" + requestId + " закрыта (отменена).\n\n" +
                        "Заявка НЕ будет учтена в расчёте зарплаты.\n\n" +
                        "Выберите действие:";
                editMessage(chatId, messageId, text, menuBuilder.requestsMenu(), bot);
            } else {
                editMessage(chatId, messageId,
                        "❌ Не удалось закрыть заявку.\n" +
                                "Возможно, она уже не в статусе «Открыта».",
                        menuBuilder.requestsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID заявки: {}", data);
        }
    }

    // отмена закрытия заявки
    private void handleRequestCloseCancel(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long requestId = Long.parseLong(data.substring("REQ_CLOSE_CANCEL_".length()));
            var optional = requestService.findById(requestId);

            if (optional.isPresent()) {
                String text = "✅ Закрытие отменено.\n\n" +
                        "Заявка #" + requestId + " остаётся открытой.\n\n" +
                        "Выберите действие:";
                editMessage(chatId, messageId, text, menuBuilder.requestsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID заявки: {}", data);
        }
    }

    // переключение участника выезда
    private void handleTripParticipantToggle(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("TRIP_PARTICIPANT_TOGGLE_".length()));

            // Получаем текущий список выбранных
            String participantsStr = userStateManager.getData(chatId, "TRIP_PARTICIPANTS");
            List<Long> selectedIds = parseParticipantsList(participantsStr);

            // Переключаем
            if (selectedIds.contains(empId)) {
                selectedIds.remove(empId);
            } else {
                selectedIds.add(empId);
            }

            // Сохраняем
            userStateManager.setData(chatId, "TRIP_PARTICIPANTS", serializeParticipantsList(selectedIds));

            // Показываем обновлённое меню
            List<Employee> employees = employeeService.findAll();
            String newText = "👥 Выберите участников выезда.\n\n" +
                    "✅ — выбран, ⬜ — не выбран\n" +
                    "Выбрано: " + selectedIds.size() + " чел.";

            editMessage(chatId, messageId, newText,
                    menuBuilder.tripParticipantsMenu(employees, selectedIds), bot);

        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID сотрудника: {}", data);
        }
    }

    // завершение создания выезда
    private void handleTripFinish(Long chatId, Integer messageId, TelegramBot bot) {
        try {
            String dateStr = userStateManager.getData(chatId, "TRIP_DATE");
            String description = userStateManager.getData(chatId, "TRIP_DESCRIPTION");
            String costStr = userStateManager.getData(chatId, "TRIP_COST");
            String participantsStr = userStateManager.getData(chatId, "TRIP_PARTICIPANTS");

            if (dateStr == null || description == null || costStr == null) {
                bot.sendMessage(chatId, "❌ Ошибка: данные выезда не найдены.", menuBuilder.tripsMenu());
                userStateManager.clearState(chatId);
                return;
            }

            LocalDate date = LocalDate.parse(dateStr);
            double cost = Double.parseDouble(costStr);
            List<Long> selectedIds = parseParticipantsList(participantsStr);

            if (selectedIds.isEmpty()) {
                bot.sendMessage(chatId,
                        "⚠️ Не выбран ни один участник.\n\n" +
                                "Выберите хотя бы одного сотрудника или нажмите «❌ Отмена».",
                        menuBuilder.tripParticipantsMenu(
                                employeeService.findAll(), selectedIds));
                return;
            }

            // загружаем сотрудников
            List<Employee> participants = new ArrayList<>();
            for (Long empId : selectedIds) {
                employeeService.findById(empId).ifPresent(participants::add);
            }

            // Создаём выезд
            Trip trip = tripService.createTrip(date, description, cost, participants);

            userStateManager.clearState(chatId);

            // Формируем список участников для отображения
            StringBuilder participantsList = new StringBuilder();
            for (Employee emp : participants) {
                participantsList.append("• ").append(emp.getName()).append("\n");
            }

            java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

            String text = "✅ Выезд успешно создан!\n\n" +
                    "🆔 ID выезда: " + trip.getId() + "\n" +
                    "📅 Дата: " + date.format(formatter) + "\n" +
                    "📝 Описание: " + description + "\n" +
                    "💵 Стоимость: " + cost + " ₽\n" +
                    "👥 Участники (" + participants.size() + "):\n" +
                    participantsList + "\n" +
                    "Выберите действие:";

            editMessage(chatId, messageId, text, menuBuilder.tripsMenu(), bot);

        } catch (Exception e) {
            logger.error("Ошибка создания выезда: {}", e.getMessage());
            bot.sendMessage(chatId, "❌ Ошибка при создании выезда.", menuBuilder.tripsMenu());
            userStateManager.clearState(chatId);
        }
    }

    // отмена создания выезда
    private void handleTripCancel(Long chatId, Integer messageId, TelegramBot bot) {
        userStateManager.clearState(chatId);
        String text = "✅ Создание выезда отменено.\n\nВыберите действие:";
        editMessage(chatId, messageId, text, menuBuilder.tripsMenu(), bot);
    }

    // редактирование выезда. показываем данные и ждем ввод
    private void handleTripEdit(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long tripId = Long.parseLong(data.substring("TRIP_EDIT_".length()));
            var optional = tripService.findById(tripId);

            if (optional.isEmpty()) {
                bot.sendMessage(chatId, "❌ Выезд не найден.", menuBuilder.tripsMenu());
                return;
            }

            Trip trip = optional.get();

            // сохраняем ID редактируемого выезда
            userStateManager.setData(chatId, "EDIT_TRIP_ID", tripId.toString());
            userStateManager.setState(chatId, UserState.WAITING_TRIP_EDIT_DATA);

            java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
            String dateStr = trip.getDate() != null ? trip.getDate().format(formatter) : "—";

            String text = "✏️ Редактирование выезда #" + trip.getId() + "\n\n" +
                    "📅 Дата: " + dateStr + "\n" +
                    "📝 Описание: " + trip.getDescription() + "\n" +
                    "💵 Стоимость: " + trip.getCost() + " ₽\n" +
                    "👥 Участников: " + (trip.getParticipants() != null ? trip.getParticipants().size() : 0) + "\n\n" +
                    "Отправьте ОДНИМ сообщением 3 строки с новыми данными:\n\n" +
                    "1️⃣ Новая дата (ДД.ММ.ГГГГ)\n" +
                    "2️⃣ Новое описание\n" +
                    "3️⃣ Новая стоимость в скобках\n\n" +
                    "Пример:\n" +
                    "22.06.2026\n" +
                    "Выезд в ТЦ «Мега»\n" +
                    "(6000)\n\n" +
                    "⚠️ Участники останутся прежними.";

            editMessage(chatId, messageId, text, menuBuilder.tripsMenu(), bot);

        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID выезда: {}", data);
        }
    }

    // выбор выезда для удаления
    private void handleTripDeleteSelect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long tripId = Long.parseLong(data.substring("TRIP_DELETE_".length()));
            var optional = tripService.findById(tripId);

            if (optional.isPresent()) {
                Trip trip = optional.get();

                java.time.format.DateTimeFormatter formatter =
                        java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
                String dateStr = trip.getDate() != null ? trip.getDate().format(formatter) : "—";

                // Формируем список участников
                StringBuilder participantsList = new StringBuilder();
                if (trip.getParticipants() != null && !trip.getParticipants().isEmpty()) {
                    for (Employee emp : trip.getParticipants()) {
                        participantsList.append("• ").append(emp.getName()).append("\n");
                    }
                } else {
                    participantsList.append("—\n");
                }

                String text = "⚠️ Удаление выезда #" + trip.getId() + "\n\n" +
                        "📅 Дата: " + dateStr + "\n" +
                        "📝 Описание: " + trip.getDescription() + "\n" +
                        "💵 Стоимость: " + trip.getCost() + " ₽\n" +
                        "👥 Участники:\n" + participantsList + "\n" +
                        "Вы уверены? Это действие нельзя отменить.";

                editMessage(chatId, messageId, text,
                        menuBuilder.confirmDeleteTripMenu(tripId), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID выезда: {}", data);
        }
    }

    // подтверждение удаления вызова
    private void handleTripDeleteConfirm(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long tripId = Long.parseLong(data.substring("TRIP_DELETE_CONFIRM_".length()));

            boolean deleted = tripService.deleteTrip(tripId);

            if (deleted) {
                String text = "✅ Выезд #" + tripId + " успешно удалён.\n\nВыберите действие:";
                editMessage(chatId, messageId, text, menuBuilder.tripsMenu(), bot);
            } else {
                editMessage(chatId, messageId,
                        "❌ Не удалось удалить выезд.\nВозможно, он уже удалён.",
                        menuBuilder.tripsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID выезда: {}", data);
        }
    }

    // отмена удаления вызова
    private void handleTripDeleteCancel(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long tripId = Long.parseLong(data.substring("TRIP_DELETE_CANCEL_".length()));
            var optional = tripService.findById(tripId);

            if (optional.isPresent()) {
                String text = "✅ Удаление отменено.\n\n" +
                        "Выезд #" + tripId + " остаётся в системе.\n\n" +
                        "Выберите действие:";
                editMessage(chatId, messageId, text, menuBuilder.tripsMenu(), bot);
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID выезда: {}", data);
        }
    }

    // ===== ОТЧЁТ ПО ЗАЯВКАМ — ВЫВОД СПИСКА С ФИЛЬТРОМ =====
    private void handleReportRequestsStatus(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            // Формат: REP_REQ_STATUS_<STATUS>_<PERIOD>
            String withoutPrefix = data.substring("REP_REQ_STATUS_".length());
            int underscoreIdx = withoutPrefix.indexOf("_");
            if (underscoreIdx < 0) {
                bot.sendMessage(chatId, "❌ Ошибка формата кнопки.", menuBuilder.reportsMenu());
                return;
            }

            String statusKey = withoutPrefix.substring(0, underscoreIdx);
            String periodKey = withoutPrefix.substring(underscoreIdx + 1);

            // Определяем статус
            RequestStatus status = null;
            switch (statusKey) {
                case "ALL":
                    status = null;
                    break;
                case "OPEN":
                    status = RequestStatus.OPEN;
                    break;
                case "COMPLETED":
                    status = RequestStatus.COMPLETED;
                    break;
                case "CANCELLED":
                    status = RequestStatus.CANCELLED;
                    break;
                default:
                    bot.sendMessage(chatId, "❌ Неизвестный статус.", menuBuilder.reportsMenu());
                    return;
            }

            // Определяем период
            Instant from = null;
            Instant to = null;
            String periodLabel;

            switch (periodKey) {
                case "CURRENT_WEEK":
                    from = DateTimeUtils.getCurrentWeekStart();
                    to = DateTimeUtils.getCurrentWeekEnd();
                    periodLabel = "Текущая неделя (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "LAST_WEEK":
                    from = DateTimeUtils.getLastWeekStart();
                    to = DateTimeUtils.getLastWeekEnd();
                    periodLabel = "Прошлая неделя (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "CURRENT_MONTH":
                    from = DateTimeUtils.getCurrentMonthStart();
                    to = DateTimeUtils.getCurrentMonthEnd();
                    periodLabel = DateTimeUtils.getCurrentMonthName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "LAST_MONTH":
                    from = DateTimeUtils.getLastMonthStart();
                    to = DateTimeUtils.getLastMonthEnd();
                    periodLabel = DateTimeUtils.getLastMonthName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "CURRENT_QUARTER":
                    from = DateTimeUtils.getCurrentQuarterStart();
                    to = DateTimeUtils.getCurrentQuarterEnd();
                    periodLabel = DateTimeUtils.getCurrentQuarterName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "LAST_QUARTER":
                    from = DateTimeUtils.getLastQuarterStart();
                    to = DateTimeUtils.getLastQuarterEnd();
                    periodLabel = DateTimeUtils.getLastQuarterName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "CURRENT_YEAR":
                    from = DateTimeUtils.getCurrentYearStart();
                    to = DateTimeUtils.getCurrentYearEnd();
                    periodLabel = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Moscow")).getYear() + " год (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "ALL":
                    periodLabel = "За всё время";
                    break;
                default:
                    bot.sendMessage(chatId, "❌ Неизвестный период.", menuBuilder.reportsMenu());
                    return;
            }
            // Получаем заявки
            List<Request> requests;
            if (from == null) {
                requests = status == null
                        ? requestService.findAll()
                        : requestService.findByCondition(status);
            } else {
                requests = requestService.findByPeriodAndStatus(from, to, status);
            }

            // Формируем отчёт
            String statusLabel = status == null ? "Все статусы" : status.name();
            StringBuilder sb = new StringBuilder();
            sb.append("📝 Отчёт по заявкам\n\n");
            sb.append("📅 Период: ").append(periodLabel).append("\n");
            sb.append("🔍 Статус: ").append(statusLabel).append("\n\n");

            if (requests.isEmpty()) {
                sb.append("📭 Заявок не найдено.\n");
            } else {
                // Считаем статистику
                int total = requests.size();
                double totalSum = 0;
                int openCount = 0, completedCount = 0, cancelledCount = 0;
                double completedSum = 0;

                for (Request req : requests) {
                    if (req.getCondition() == RequestStatus.OPEN) openCount++;
                    else if (req.getCondition() == RequestStatus.COMPLETED) {
                        completedCount++;
                        completedSum += req.getRate();
                    }
                    else if (req.getCondition() == RequestStatus.CANCELLED) cancelledCount++;
                    totalSum += req.getRate();
                }

                sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
                sb.append("📊 ИТОГО:\n");
                sb.append("📋 Всего заявок: ").append(total).append("\n");
                sb.append("🟢 Открытых: ").append(openCount).append("\n");
                sb.append("✅ Выполненных: ").append(completedCount).append("\n");
                sb.append("❌ Отменённых: ").append(cancelledCount).append("\n");
                sb.append("💵 Общая сумма: ").append(formatMoney(totalSum)).append(" ₽\n");
                sb.append("💵 Сумма выполненных: ").append(formatMoney(completedSum)).append(" ₽\n");
                sb.append("━━━━━━━━━━━━━━━━━━━━━━\n\n");

                sb.append("📋 СПИСОК ЗАЯВОК:\n\n");

                int shown = 0;
                for (Request req : requests) {
                    if (shown >= 20) {
                        sb.append("... и ещё ").append(total - 20).append(" заявок\n");
                        break;
                    }

                    String empName = req.getCooperator() != null
                            ? req.getCooperator().getName()
                            : "—";
                    String statusIcon = switch (req.getCondition()) {
                        case OPEN -> "🟢";
                        case COMPLETED -> "✅";
                        case CANCELLED -> "❌";
                    };

                    sb.append(statusIcon).append(" #").append(req.getId()).append("\n");
                    sb.append("👤 ").append(empName).append("\n");
                    sb.append("🏠 ").append(req.getAddress()).append("\n");
                    sb.append("💵 ").append(formatMoney(req.getRate())).append(" ₽\n");
                    sb.append("🕐 ").append(DateTimeUtils.formatDateMoscow(req.getTimeOfCreation())).append("\n\n");
                    shown++;
                }
            }

            // Кнопки возврата
            List<List<InlineKeyboardButton>> rows = new ArrayList<>();
            rows.add(List.of(button("◀️ К выбору периода", "REP_REQUESTS")));
            rows.add(List.of(button("🏠 Главное меню", "BACK_TO_MAIN")));
            InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup(rows);

            bot.sendMessage(chatId, sb.toString(), keyboard);

        } catch (Exception e) {
            logger.error("Ошибка формирования отчёта: {}", e.getMessage());
            bot.sendMessage(chatId, "❌ Ошибка при формировании отчёта.", menuBuilder.reportsMenu());
        }
    }

    // выбор сотрудника для отчета
    private void handleReportEmployeeSelect(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            Long empId = Long.parseLong(data.substring("REP_EMP_SELECT_".length()));
            var optional = employeeService.findById(empId);

            if (optional.isEmpty()) {
                bot.sendMessage(chatId, "❌ Сотрудник не найден.", menuBuilder.reportsMenu());
                return;
            }

            Employee emp = optional.get();

            String text = "👤 Отчёт по сотруднику: " + emp.getName() + "\n\n" +
                    "Выберите период для формирования отчёта:";

            editMessage(chatId, messageId, text,
                    menuBuilder.reportEmployeePeriodMenu(empId), bot);

        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга ID сотрудника: {}", data);
        }
    }

    // отчет по сотруднику за период
    private void handleReportEmployeePeriod(String data, Long chatId, Integer messageId, TelegramBot bot) {
        try {
            // Формат: REP_EMP_<PERIOD>_<empId>
            String withoutPrefix = data.substring("REP_EMP_".length());
            int lastUnderscore = withoutPrefix.lastIndexOf("_");
            if (lastUnderscore < 0) {
                bot.sendMessage(chatId, "❌ Ошибка формата кнопки.", menuBuilder.reportsMenu());
                return;
            }

            String periodKey = withoutPrefix.substring(0, lastUnderscore);
            Long empId = Long.parseLong(withoutPrefix.substring(lastUnderscore + 1));

            var optional = employeeService.findById(empId);
            if (optional.isEmpty()) {
                bot.sendMessage(chatId, "❌ Сотрудник не найден.", menuBuilder.reportsMenu());
                return;
            }
            Employee emp = optional.get();

            // Определяем период
            java.time.Instant from = null;
            java.time.Instant to = null;
            String periodLabel;

            switch (periodKey) {
                case "CURRENT_WEEK":
                    from = DateTimeUtils.getCurrentWeekStart();
                    to = DateTimeUtils.getCurrentWeekEnd();
                    periodLabel = "Текущая неделя (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "LAST_WEEK":
                    from = DateTimeUtils.getLastWeekStart();
                    to = DateTimeUtils.getLastWeekEnd();
                    periodLabel = "Прошлая неделя (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "CURRENT_MONTH":
                    from = DateTimeUtils.getCurrentMonthStart();
                    to = DateTimeUtils.getCurrentMonthEnd();
                    periodLabel = DateTimeUtils.getCurrentMonthName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "LAST_MONTH":
                    from = DateTimeUtils.getLastMonthStart();
                    to = DateTimeUtils.getLastMonthEnd();
                    periodLabel = DateTimeUtils.getLastMonthName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "CURRENT_QUARTER":
                    from = DateTimeUtils.getCurrentQuarterStart();
                    to = DateTimeUtils.getCurrentQuarterEnd();
                    periodLabel = DateTimeUtils.getCurrentQuarterName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "LAST_QUARTER":
                    from = DateTimeUtils.getLastQuarterStart();
                    to = DateTimeUtils.getLastQuarterEnd();
                    periodLabel = DateTimeUtils.getLastQuarterName() + " (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "CURRENT_YEAR":
                    from = DateTimeUtils.getCurrentYearStart();
                    to = DateTimeUtils.getCurrentYearEnd();
                    int year = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Moscow")).getYear();
                    periodLabel = year + " год (" + DateTimeUtils.formatWeekRange(from, to) + ")";
                    break;
                case "ALL":
                    periodLabel = "За всё время";
                    break;
                default:
                    bot.sendMessage(chatId, "❌ Неизвестный период.", menuBuilder.reportsMenu());
                    return;
            }

            // получаем ВСЕ заявки сотрудника (для статистики) =====
            List<Request> allEmployeeRequests;
            if (from == null) {
                allEmployeeRequests = requestService.findByEmployee(empId);
            } else {
                allEmployeeRequests = requestService.findByEmployeeAndPeriod(empId, from, to);
            }

            // получаем ПОДКЛЮЧЁННЫЕ заявки по connectedAt (для расчёта ЗП)
            List<Request> completedRequests;
            if (from == null) {
                completedRequests = requestService.findCompletedByEmployee(empId);
            } else {
                completedRequests = requestService.findCompletedByEmployeeAndPeriod(empId, from, to);
            }

            // ===== Получаем выезды сотрудника =====
            List<Trip> allTrips = tripService.findByEmployee(empId);
            List<Trip> trips;
            if (from == null) {
                trips = allTrips;
            } else {
                java.time.LocalDate fromDate = from.atZone(java.time.ZoneId.of("Europe/Moscow")).toLocalDate();
                java.time.LocalDate toDate = to.atZone(java.time.ZoneId.of("Europe/Moscow")).toLocalDate();
                trips = new java.util.ArrayList<>();
                for (Trip t : allTrips) {
                    if (t.getDate() != null && !t.getDate().isBefore(fromDate) && t.getDate().isBefore(toDate)) {
                        trips.add(t);
                    }
                }
            }

            // ===== Формируем отчёт =====
            StringBuilder sb = new StringBuilder();
            sb.append("👤 Отчёт по сотруднику: ").append(emp.getName()).append("\n\n");
            sb.append("📅 Период: ").append(periodLabel).append("\n\n");

            // ===== Статистика по заявкам =====
            final double REQUEST_COEFFICIENT = 1.5;

            // общая статистика по всем заявкам сотрудника (по timeOfCreation)
            int reqTotal = allEmployeeRequests.size();
            int reqOpen = 0, reqCancelled = 0;
            for (Request req : allEmployeeRequests) {
                if (req.getCondition() == RequestStatus.OPEN) reqOpen++;
                else if (req.getCondition() == RequestStatus.CANCELLED) reqCancelled++;
            }

            // статистика по ПОДКЛЮЧЁННЫМ заявкам (по connectedAt — для ЗП)
            int reqCompleted = completedRequests.size();
            double reqBaseSum = 0;
            for (Request req : completedRequests) {
                reqBaseSum += req.getRate();
            }

            // применяем коэффициент к сумме выполненных заявок
            double reqCompletedSum = reqBaseSum * REQUEST_COEFFICIENT;

            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
            sb.append("📝 ЗАЯВКИ (коэфф. ×1.5):\n");
            sb.append("📋 Всего: ").append(reqTotal).append("\n");
            sb.append("🟢 Открытых: ").append(reqOpen).append("\n");
            sb.append("✅ Выполненных: ").append(reqCompleted).append("\n");
            sb.append("❌ Отменённых: ").append(reqCancelled).append("\n");
            sb.append("💵 Базовая сумма: ").append(formatMoney(reqBaseSum)).append(" ₽\n");
            sb.append("💰 С коэффициентом ×1.5: ").append(formatMoney(reqCompletedSum)).append(" ₽\n");
            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");

            // ===== Статистика по выездам (НОВАЯ ФОРМУЛА: полная сумма) =====
            int tripsCount = trips.size();
            double tripsTotalSum = 0;

            for (Trip trip : trips) {
                tripsTotalSum += trip.getCost();
            }

            sb.append("\n🚗 ВЫЕЗДЫ:\n");
            sb.append("📋 Всего выездов: ").append(tripsCount).append("\n");
            sb.append("💵 Сумма выездов: ").append(formatMoney(tripsTotalSum)).append(" ₽\n");
            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");

            // ===== ИТОГО =====
            double totalSalary = reqCompletedSum + tripsTotalSum;

            sb.append("\n💰 ИТОГО К ВЫПЛАТЕ:\n");
            sb.append("📝 По заявкам: ").append(formatMoney(reqCompletedSum)).append(" ₽\n");
            sb.append("🚗 По выездам: ").append(formatMoney(tripsTotalSum)).append(" ₽\n");
            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
            sb.append("💰 ВСЕГО: ").append(formatMoney(totalSalary)).append(" ₽\n");
            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");

            // ===== Детализация по заявкам (если немного) =====
            if (reqCompleted > 0 && reqCompleted <= 10) {
                sb.append("\n📋 Детализация по заявкам (учтённым в ЗП):\n");
                java.time.format.DateTimeFormatter dateFormatter =
                        java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
                for (Request req : completedRequests) {
                    String connectedDate = DateTimeUtils.formatDateMoscow(req.getConnectedAt());
                    sb.append("✅ #").append(req.getId())
                            .append(" — ").append(truncate(req.getAddress(), 20))
                            .append(" — ").append(formatMoney(req.getRate())).append(" ₽")
                            .append(" (подкл. ").append(connectedDate).append(")\n");
                }
            }

            // ===== Детализация по выездам (если немного) =====
            if (tripsCount > 0 && tripsCount <= 10) {
                sb.append("\n🚗 Детализация по выездам:\n");
                java.time.format.DateTimeFormatter dateFormatter =
                        java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
                for (Trip trip : trips) {
                    String dateStr = trip.getDate() != null ? trip.getDate().format(dateFormatter) : "—";
                    sb.append("🚗 #").append(trip.getId())
                            .append(" ").append(dateStr)
                            .append(" — ").append(formatMoney(trip.getCost())).append(" ₽\n");
                }
            }

            // Кнопки возврата
            List<List<InlineKeyboardButton>> rows = new ArrayList<>();
            rows.add(List.of(button("🔄 Другой период", "REP_EMP_SELECT_" + empId)));
            rows.add(List.of(button("👤 Другой сотрудник", "REP_EMPLOYEE")));
            rows.add(List.of(button("🏠 Главное меню", "BACK_TO_MAIN")));
            InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup(rows);

            bot.sendMessage(chatId, sb.toString(), keyboard);

        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга callback: {}", data);
        } catch (Exception e) {
            logger.error("Ошибка формирования отчёта по сотруднику: {}", e.getMessage());
            bot.sendMessage(chatId, "❌ Ошибка при формировании отчёта.", menuBuilder.reportsMenu());
        }
    }

    // Вспомогательный метод форматирования денег
    private String formatMoney(double amount) {
        if (amount == Math.floor(amount)) {
            return String.valueOf((long) amount);
        }
        return String.valueOf(amount);
    }

    // вспомогательные методы для списка участников
    private List<Long> parseParticipantsList(String str) {
        List<Long> result = new ArrayList<>();
        if (str == null || str.isEmpty()) {
            return result;
        }
        for (String part : str.split(",")) {
            if (!part.isEmpty()) {
                try {
                    result.add(Long.parseLong(part));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return result;
    }

    private String serializeParticipantsList(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(ids.get(i));
        }
        return sb.toString();
    }

    // ===== Вспомогательный метод для создания кнопок =====
    private InlineKeyboardButton button(String text, String callbackData) {
        InlineKeyboardButton btn = new InlineKeyboardButton();
        btn.setText(text);
        btn.setCallbackData(callbackData);
        return btn;
    }
}
