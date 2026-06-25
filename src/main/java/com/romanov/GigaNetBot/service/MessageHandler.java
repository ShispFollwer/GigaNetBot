package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.models.Employee;
import com.romanov.GigaNetBot.models.Request;
import com.romanov.GigaNetBot.models.RequestStatus;
import com.romanov.GigaNetBot.models.Trip;
import com.romanov.GigaNetBot.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Message;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class MessageHandler {

    private static final Logger logger = LoggerFactory.getLogger(MessageHandler.class);

    private final MenuBuilder menuBuilder;
    private final UserStateManager userStateManager;
    private final EmployeeService employeeService;
    private final RequestService requestService;
    private final TripService tripService;

    public MessageHandler(MenuBuilder menuBuilder, UserStateManager userStateManager, EmployeeRepository employeeRepository, EmployeeService employeeService, RequestService requestService, TripService tripService) {
        this.menuBuilder = menuBuilder;
        this.userStateManager = userStateManager;
        this.employeeService = employeeService;
        this.requestService = requestService;
        this.tripService = tripService;
    }

    public void handle(Message message, TelegramBot bot) {
        String text = message.getText();
        Long chatId = message.getChatId();
        String userName = message.getFrom().getFirstName();

        logger.info("🔍 Сообщение от {}: '{}'", userName, text);
        logger.info("🔍 FSM состояние: {}", userStateManager.getState(chatId));
        logger.info("🔍 FSM данные: REQUEST_EMPLOYEE_ID = {}",
                userStateManager.getData(chatId, "REQUEST_EMPLOYEE_ID"));

        // Проверяем FSM-состояние пользователя
        UserState state = userStateManager.getState(chatId);
        if (state != null) {
            handleState(chatId,text, bot, state);
            return;
        }


        switch (text) {
            case "/start":
                bot.sendMessage(chatId,
                        "👋 Привет, " + userName + "!\n\n" +
                                "Добро пожаловать в Giganet Promo Bot 🤖\n\n" +
                                "Выберите раздел:",
                        menuBuilder.mainMenu());
                break;

            case "/help":
                bot.sendMessage(chatId, TelegramBot.HELP_TEXT, menuBuilder.mainMenu());
                break;

            default:
                bot.sendMessage(chatId,
                        "Неизвестная команда.\n\nВыберите действие из меню:",
                        menuBuilder.mainMenu());
        }
    }

    // Обработка FSM-состояний
    private void handleState(Long chatId, String text, TelegramBot bot, UserState state) {
        switch (state) {

            // ожидание ввода имени сотрудника
            case WAITING_EMPLOYEE_NAME:
                handleEmployeeNameInput(chatId, text, bot);
                break;

            // выбор сотрудника подключившего заявку
            case WAITING_REQUEST_EMPLOYEE_SELECT:
                bot.sendMessage(chatId,
                        "⚠️ Сначала выберите сотрудника из списка выше.\n\n" +
                                "Нажмите на нужного сотрудника, затем отправьте данные заявки.",
                        menuBuilder.requestsMenu());
                break;

            // ожидание ввода заявки 1 сообщением
            case WAITING_REQUEST_DATA:
                handleRequestDataInput(chatId, text, bot);
                break;
            // ожидание ввода даты изменения заявки
            case WAITING_REQUEST_EDIT_DATA:
                handleRequestEditDataInput(chatId, text, bot);
                break;

            // ожидание ввода даты выезда
            case WAITING_TRIP_DATA:
                handleTripDataInput(chatId, text, bot);
                break;

            // ожидание ввода при изменении данных выезда
            case WAITING_TRIP_EDIT_DATA:
                handleTripEditDataInput(chatId, text, bot);
                break;


            default:
                userStateManager.clearState(chatId);
                bot.sendMessage(chatId, "Неизвестное состояние.\n\nВыберите действие из меню:",
                        menuBuilder.mainMenu());

        }
    }

    // Обработка ввода имени сотрудника (поддержка @username)
    private void handleEmployeeNameInput(Long chatId, String input, TelegramBot bot) {
        String trimmed = input.trim();

        // Валидация: не должно быть пустым
        if (trimmed.isEmpty()) {
            bot.sendMessage(chatId,
                    "❌ Имя не может быть пустым.\n\nВведите имя или @username сотрудника:",
                    menuBuilder.addEmployeeMenu());
            return;
        }

        Employee employee = new Employee();
        String confirmationText;

        // определяем формат ввода
        if (trimmed.startsWith("@")) {
            // Это Telegram username
            if (!isValidTelegramUsername(trimmed)) {
                bot.sendMessage(chatId,
                        "❌ Некорректный @username.\n\n" +
                                "Правила:\n" +
                                "• Длина: 5-32 символа\n" +
                                "• Только латинские буквы, цифры и _\n" +
                                "• Пример: @AnnaBaranova23\n\n" +
                                "Попробуйте ещё раз:",
                        menuBuilder.addEmployeeMenu());
                return;
            }

            employee.setTelegramUsername(trimmed);
            employee.setName(trimmed); // дублируем в name для отображения
            confirmationText = "✅ Сотрудник с username " + trimmed + " успешно добавлен!";
            logger.info("✅ Сотрудник добавлен (username): {}", trimmed);

        } else {
            // Это обычное имя (ФИО)
            if (trimmed.length() < 2) {
                bot.sendMessage(chatId,
                        "❌ Имя слишком короткое (минимум 2 символа).\n\n" +
                                "Введите имя или @username сотрудника:",
                        menuBuilder.addEmployeeMenu());
                return;
            }

            employee.setName(trimmed);
            confirmationText = "✅ Сотрудник \"" + trimmed + "\" успешно добавлен!";
            logger.info("✅ Сотрудник добавлен (имя): {}", trimmed);
        }

        // сохраняем в БД
        try {
            employeeService.save(employee);
        } catch (Exception e) {
            logger.error("Ошибка сохранения: " + e.getMessage());
            bot.sendMessage(chatId,
                    "❌ Ошибка: сотрудник с таким username уже существует.\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.addEmployeeMenu());
            return;
        }

        // очищаем FSM
        userStateManager.clearState(chatId);

        // Подтверждение + возврат в меню сотрудников
        bot.sendMessage(chatId,
                confirmationText + "\n\nВыберите действие:",
                menuBuilder.employeesMenu());
    }

    // валидация Telegram username
    private boolean isValidTelegramUsername(String username) {
        if (username == null || username.length() < 2 || username.length() > 33) {
            return false; // с учётом @ → 1 + 32 = 33
        }
        // Убираем @ и проверяем остаток
        String name = username.substring(1);
        // Только латинские буквы, цифры и _
        return name.matches("^[a-zA-Z0-9_]+$");
    }

    // ввод сотрудника для создания новой заявки
    private void handleRequestDataInput(Long chatId, String text, TelegramBot bot) {
        // 1. Получаем ID выбранного сотрудника
        String empIdStr = userStateManager.getData(chatId, "REQUEST_EMPLOYEE_ID");
        if (empIdStr == null) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId,
                    "❌ Ошибка: сотрудник не выбран.\nНачните заново.",
                    menuBuilder.mainMenu());
            return;
        }

        // 2. Разбиваем сообщение на строки
        String[] lines = text.split("\n");

        // 3. Проверяем минимум 4 строки
        if (lines.length < 4) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: нужно минимум 4 строки, получено " + lines.length + ".\n\n" +
                            "Формат:\n" +
                            "1️⃣ Адрес выезда\n" +
                            "2️⃣ Телефон клиента\n" +
                            "3️⃣ Имя абонента\n" +
                            "4️⃣ Стоимость заявки в скобках, например: Тариф 150 Мб(800 руб)\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        // 4. Берём только первые 4 строки
        String address = lines[0].trim();
        String phone = lines[1].trim();
        String clientName = lines[2].trim();
        String rateRaw = lines[3].trim();

        // 5. Логируем лишние строки
        if (lines.length > 4) {
            logger.info("ℹ️ Получено {} строк, использованы первые 4. Игнорируются: {} строк",
                    lines.length, lines.length - 4);
        }

        // 6. Валидация полей
        if (address.isEmpty() || phone.isEmpty() || clientName.isEmpty() || rateRaw.isEmpty()) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: одно из полей пустое.\n\nПопробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        // ✅ 7. Парсим стоимость из скобок
        Double rate = parseRateFromBrackets(rateRaw);
        if (rate == null) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: в 4-й строке не найдено число в скобках.\n\n" +
                            "Получено: \"" + rateRaw + "\"\n\n" +
                            "Примеры правильного ввода:\n" +
                            "• (800)\n" +
                            "• Стоимость (1500)\n" +
                            "• Цена: (1500.50)\n" +
                            "• Итого к оплате (1500) рублей\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        if (rate < 0) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: стоимость не может быть отрицательной.\n\nПопробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        // 8. Загружаем сотрудника
        Long empId;
        try {
            empId = Long.parseLong(empIdStr);
        } catch (NumberFormatException e) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId, "❌ Ошибка ID сотрудника.", menuBuilder.mainMenu());
            return;
        }

        var optional = employeeService.findById(empId);
        if (optional.isEmpty()) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId, "❌ Сотрудник не найден.", menuBuilder.mainMenu());
            return;
        }
        Employee cooperator = optional.get();

        // 9. Сохраняем заявку
        Request request = requestService.createRequest(cooperator, address, phone, clientName, rate);

        // 10. Очищаем состояние
        userStateManager.clearState(chatId);

        // 11. Подтверждение
        String confirmation = "✅ Заявка успешно создана!\n\n" +
                "🆔 ID заявки: " + request.getId() + "\n" +
                "👤 Сотрудник: " + cooperator.getName() + "\n" +
                "🏠 Адрес: " + address + "\n" +
                "📞 Телефон: " + phone + "\n" +
                "👤 Клиент: " + clientName + "\n" +
                "💵 Стоимость: " + rate + " ₽\n\n" +
                "Выберите действие:";

        bot.sendMessage(chatId, confirmation, menuBuilder.requestsMenu());
    }

    // полное редактирование заявки
    private void handleRequestEditDataInput(Long chatId, String text, TelegramBot bot) {
        // 1. Получаем ID редактируемой заявки
        String requestIdStr = userStateManager.getData(chatId, "EDIT_REQUEST_ID");
        if (requestIdStr == null) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId,
                    "❌ Ошибка: заявка не выбрана.\nНачните заново.",
                    menuBuilder.mainMenu());
            return;
        }

        Long requestId;
        try {
            requestId = Long.parseLong(requestIdStr);
        } catch (NumberFormatException e) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId, "❌ Ошибка ID заявки.", menuBuilder.mainMenu());
            return;
        }

        // 2. Проверяем, что заявка существует и открыта
        var optional = requestService.findById(requestId);
        if (optional.isEmpty()) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId, "❌ Заявка не найдена.", menuBuilder.mainMenu());
            return;
        }

        Request currentRequest = optional.get();
        if (currentRequest.getCondition() != RequestStatus.OPEN) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId,
                    "❌ Заявка уже не в статусе «Открыта».\nРедактирование отменено.",
                    menuBuilder.requestsMenu());
            return;
        }

        // 3. Разбиваем сообщение на строки
        String[] lines = text.split("\n");

        if (lines.length < 4) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: нужно минимум 4 строки, получено " + lines.length + ".\n\n" +
                            "Формат:\n" +
                            "1️⃣ Новый адрес\n" +
                            "2️⃣ Новый телефон\n" +
                            "3️⃣ Новое имя клиента\n" +
                            "4️⃣ Новая сумма в скобках\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        // 4. Берём только первые 4 строки
        String newAddress = lines[0].trim();
        String newPhone = lines[1].trim();
        String newClient = lines[2].trim();
        String rateRaw = lines[3].trim();

        if (lines.length > 4) {
            logger.info("ℹ️ Редактирование заявки #{}: получено {} строк, использованы первые 4",
                    requestId, lines.length);
        }

        // 5. Валидация полей
        if (newAddress.isEmpty() || newPhone.isEmpty() || newClient.isEmpty() || rateRaw.isEmpty()) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: одно из полей пустое.\n\nПопробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        // ✅ 6. Парсим сумму — метод parseRateFromBrackets уже есть в MessageHandler!
        Double newRate = parseRateFromBrackets(rateRaw);
        if (newRate == null) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: в 4-й строке не найдено число в скобках.\n\n" +
                            "Получено: \"" + rateRaw + "\"\n\n" +
                            "Примеры правильного ввода:\n" +
                            "• (800)\n" +
                            "• Стоимость (1500)\n" +
                            "• Цена: (1500.50)\n" +
                            "• Итого (1500) рублей\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        if (newRate < 0) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: сумма не может быть отрицательной.\n\nПопробуйте ещё раз:",
                    menuBuilder.requestsMenu());
            return;
        }

        // 7. Обновляем заявку
        boolean updated = requestService.updateRequest(requestId, newAddress, newPhone, newClient, newRate);

        // 8. Очищаем FSM
        userStateManager.clearState(chatId);

        if (!updated) {
            bot.sendMessage(chatId,
                    "❌ Не удалось обновить заявку.\n" +
                            "Возможно, она уже не в статусе «Открыта».",
                    menuBuilder.requestsMenu());
            return;
        }

        // 9. Показываем результат
        String empName = currentRequest.getCooperator() != null
                ? currentRequest.getCooperator().getName()
                : "не указан";

        String confirmation = "✅ Заявка #" + requestId + " успешно обновлена!\n\n" +
                "👤 Сотрудник: " + empName + "\n" +
                "🏠 Адрес: " + newAddress + "\n" +
                "👤 Клиент: " + newClient + "\n" +
                "📞 Телефон: " + newPhone + "\n" +
                "💵 Сумма: " + newRate + " ₽\n\n" +
                "Выберите действие:";

        bot.sendMessage(chatId, confirmation, menuBuilder.requestsMenu());
    }

    // ввод данных выезда
    private void handleTripDataInput(Long chatId, String text, TelegramBot bot) {
        String[] lines = text.split("\n");

        if (lines.length < 3) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: нужно минимум 3 строки, получено " + lines.length + ".\n\n" +
                            "Формат:\n" +
                            "1️⃣ Дата выезда (ДД.ММ.ГГГГ)\n" +
                            "2️⃣ Описание выезда\n" +
                            "3️⃣ Стоимость в скобках\n\n" +
                            "Пример:\n" +
                            "21.06.2026\n" +
                            "Выезд в ТЦ «Океан»\n" +
                            "(5000)",
                    menuBuilder.tripsMenu());
            return;
        }

        String dateStr = lines[0].trim();
        String description = lines[1].trim();
        String rateRaw = lines[2].trim();

        if (lines.length > 3) {
            logger.info("ℹ️ Создание выезда: получено {} строк, использованы первые 3", lines.length);
        }

        // Валидация
        if (dateStr.isEmpty() || description.isEmpty() || rateRaw.isEmpty()) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: одно из полей пустое.\n\nПопробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        // Парсим дату
        LocalDate tripDate;
        try {
            java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
            tripDate = LocalDate.parse(dateStr, formatter);
        } catch (Exception e) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: некорректная дата.\n\n" +
                            "Формат: ДД.ММ.ГГГГ\n" +
                            "Пример: 21.06.2026\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        // Парсим стоимость
        Double cost = parseRateFromBrackets(rateRaw);
        if (cost == null) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: в 3-й строке не найдено число в скобках.\n\n" +
                            "Получено: \"" + rateRaw + "\"\n\n" +
                            "Примеры:\n" +
                            "• (5000)\n" +
                            "• Стоимость (5000)\n" +
                            "• Итого (5000.50)\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        if (cost < 0) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: стоимость не может быть отрицательной.\n\nПопробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        // Сохраняем данные выезда в FSM
        userStateManager.setData(chatId, "TRIP_DATE", tripDate.toString());
        userStateManager.setData(chatId, "TRIP_DESCRIPTION", description);
        userStateManager.setData(chatId, "TRIP_COST", String.valueOf(cost));
        userStateManager.setData(chatId, "TRIP_PARTICIPANTS", "");  // пустой список

        // Переходим к выбору участников
        userStateManager.setState(chatId, UserState.WAITING_TRIP_PARTICIPANTS);

        List<Employee> employees = employeeService.findAll();
        if (employees.isEmpty()) {
            bot.sendMessage(chatId,
                    "⚠️ Нет сотрудников для выбора.\n\nСоздайте хотя бы одного сотрудника.",
                    menuBuilder.tripsMenu());
            userStateManager.clearState(chatId);
            return;
        }

        java.time.format.DateTimeFormatter displayFormatter =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

        String msg = "✅ Данные выезда приняты:\n\n" +
                "📅 Дата: " + tripDate.format(displayFormatter) + "\n" +
                "📝 Описание: " + description + "\n" +
                "💵 Стоимость: " + cost + " ₽\n\n" +
                "Теперь выберите участников выезда.\n" +
                "Нажимайте на сотрудников для выбора/отмены.\n" +
                "Когда закончите — нажмите «✅ Завершить создание».";

        bot.sendMessage(chatId, msg, menuBuilder.tripParticipantsMenu(employees, new ArrayList<>()));
    }

    // полное редактирование выезда
    private void handleTripEditDataInput(Long chatId, String text, TelegramBot bot) {
        //получаем ID редактируемого выезда
        String tripIdStr = userStateManager.getData(chatId, "EDIT_TRIP_ID");
        if (tripIdStr == null) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId,
                    "❌ Ошибка: выезд не выбран.\nНачните заново.",
                    menuBuilder.mainMenu());
            return;
        }

        Long tripId;
        try {
            tripId = Long.parseLong(tripIdStr);
        } catch (NumberFormatException e) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId, "❌ Ошибка ID выезда.", menuBuilder.mainMenu());
            return;
        }

        //проверяем, что выезд существует
        var optional = tripService.findById(tripId);
        if (optional.isEmpty()) {
            userStateManager.clearState(chatId);
            bot.sendMessage(chatId, "❌ Выезд не найден.", menuBuilder.mainMenu());
            return;
        }

        Trip currentTrip = optional.get();

        //разбиваем сообщение на строки
        String[] lines = text.split("\n");

        if (lines.length < 3) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: нужно минимум 3 строки, получено " + lines.length + ".\n\n" +
                            "Формат:\n" +
                            "1️⃣ Новая дата (ДД.ММ.ГГГГ)\n" +
                            "2️⃣ Новое описание\n" +
                            "3️⃣ Новая стоимость в скобках\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        //берём только первые 3 строки
        String dateStr = lines[0].trim();
        String newDescription = lines[1].trim();
        String rateRaw = lines[2].trim();

        if (lines.length > 3) {
            logger.info("ℹ️ Редактирование выезда #{}: получено {} строк, использованы первые 3",
                    tripId, lines.length);
        }

        //валидация полей
        if (dateStr.isEmpty() || newDescription.isEmpty() || rateRaw.isEmpty()) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: одно из полей пустое.\n\nПопробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        // парсим дату
        LocalDate newDate;
        try {
            java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
            newDate = LocalDate.parse(dateStr, formatter);
        } catch (Exception e) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: некорректная дата.\n\n" +
                            "Формат: ДД.ММ.ГГГГ\n" +
                            "Пример: 22.06.2026\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        //парсим стоимость из скобок (используем тот же метод, что и для заявок)
        Double newCost = parseRateFromBrackets(rateRaw);
        if (newCost == null) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: в 3-й строке не найдено число в скобках.\n\n" +
                            "Получено: \"" + rateRaw + "\"\n\n" +
                            "Примеры правильного ввода:\n" +
                            "• (5000)\n" +
                            "• Стоимость (6000)\n" +
                            "• Итого (5000.50)\n\n" +
                            "Попробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        if (newCost < 0) {
            bot.sendMessage(chatId,
                    "❌ Ошибка: стоимость не может быть отрицательной.\n\nПопробуйте ещё раз:",
                    menuBuilder.tripsMenu());
            return;
        }

        // обновляем выезд
        boolean updated = tripService.updateTrip(tripId, newDate, newDescription, newCost);

        // очищаем FSM
        userStateManager.clearState(chatId);

        if (!updated) {
            bot.sendMessage(chatId,
                    "❌ Не удалось обновить выезд.",
                    menuBuilder.tripsMenu());
            return;
        }

        // показываем результат
        java.time.format.DateTimeFormatter displayFormatter =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");

        int participantsCount = currentTrip.getParticipants() != null
                ? currentTrip.getParticipants().size()
                : 0;

        String confirmation = "✅ Выезд #" + tripId + " успешно обновлён!\n\n" +
                "📅 Дата: " + newDate.format(displayFormatter) + "\n" +
                "📝 Описание: " + newDescription + "\n" +
                "💵 Стоимость: " + newCost + " ₽\n" +
                "👥 Участников: " + participantsCount + " (без изменений)\n\n" +
                "Выберите действие:";

        bot.sendMessage(chatId, confirmation, menuBuilder.tripsMenu());
    }

    // извлекает первое число в скобках из любой строки игнорируя текст
    private Double parseRateFromBrackets(String input) {
        if (input == null || input.isEmpty()) {
            return null;
        }

        // 1. Находим ПЕРВУЮ пару скобок
        java.util.regex.Pattern bracketsPattern = java.util.regex.Pattern.compile("\\(([^)]*)\\)");
        java.util.regex.Matcher bracketsMatcher = bracketsPattern.matcher(input);

        if (!bracketsMatcher.find()) {
            return null;  // скобок нет
        }

        String insideBrackets = bracketsMatcher.group(1);  // содержимое скобок

        // 2. Ищем ПЕРВОЕ число внутри скобок
        //    -?           — необязательный минус
        //    \d+          — целая часть
        //    ([.,]\d+)?   — необязательная дробная часть
        java.util.regex.Pattern numberPattern = java.util.regex.Pattern.compile(
                "-?\\d+(?:[.,]\\d+)?"
        );
        java.util.regex.Matcher numberMatcher = numberPattern.matcher(insideBrackets);

        if (!numberMatcher.find()) {
            return null;  // числа внутри скобок нет
        }

        String numberStr = numberMatcher.group().replace(",", ".");

        // 3. Парсим число
        try {
            return Double.parseDouble(numberStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}