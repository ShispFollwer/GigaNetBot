package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.models.Employee;
import com.romanov.GigaNetBot.models.Request;
import com.romanov.GigaNetBot.models.RequestStatus;
import com.romanov.GigaNetBot.repository.RequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class RequestService {

    private static final Logger logger = LoggerFactory.getLogger(RequestService.class);

    private final RequestRepository requestRepository;

    public RequestService(RequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    @Transactional
    public Request createRequest(Employee cooperator, String address,
                                 String phoneNumber, String subName, double rate) {
        Request request = new Request();
        request.setCooperator(cooperator);
        request.setAddress(address);
        request.setPhoneNumber(phoneNumber);
        request.setSubName(subName);
        request.setRate(rate);
        request.setCondition(RequestStatus.OPEN);  // ← изменили с NEW на OPEN

        Request saved = requestRepository.save(request);
        logger.info("✅ Заявка создана: id={}, адрес={}, сотрудник={}",
                saved.getId(), address, cooperator.getName());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Request> findAll() {
        return requestRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Request> findById(Long id) {
        return requestRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Request> findByCondition(RequestStatus condition) {
        return requestRepository.findByCondition(condition);
    }

    // подключение заявки — меняет статус на COMPLETED
    @Transactional
    public boolean connectRequest(Long requestId) {
        Optional<Request> optional = requestRepository.findById(requestId);
        if (optional.isEmpty()) {
            return false;
        }

        Request request = optional.get();

        // Можно подключать только открытые заявки
        if (request.getCondition() != RequestStatus.OPEN) {
            logger.warn("⚠️ Заявка id={} уже в статусе {}", requestId, request.getCondition());
            return false;
        }

        request.setCondition(RequestStatus.COMPLETED);
        request.setConnectedAt(Instant.now());
        requestRepository.save(request);

        logger.info("✅ Заявка id={} подключена (выполнена). Сотрудник: {}, сумма: {}",
                requestId,
                request.getCooperator() != null ? request.getCooperator().getName() : "не указан",
                request.getRate());
        return true;
    }

    // полное обновление заявки (кроме сотрудника)
    @Transactional
    public boolean updateRequest(Long requestId, String newAddress,
                                 String newPhone, String newClient, double newRate) {
        Optional<Request> optional = requestRepository.findById(requestId);
        if (optional.isEmpty()) {
            return false;
        }

        Request request = optional.get();

        if (request.getCondition() != RequestStatus.OPEN) {
            logger.warn("⚠️ Заявка id={} в статусе {}, редактирование запрещено",
                    requestId, request.getCondition());
            return false;
        }

        request.setAddress(newAddress);
        request.setPhoneNumber(newPhone);
        request.setSubName(newClient);
        request.setRate(newRate);

        requestRepository.save(request);
        logger.info("✅ Заявка id={} полностью обновлена", requestId);
        return true;
    }

    // удаление заявки (только если она OPEN)
    @Transactional
    public boolean deleteRequest(Long requestId) {
        Optional<Request> optional = requestRepository.findById(requestId);
        if (optional.isEmpty()) {
            return false;
        }

        Request request = optional.get();

        if (request.getCondition() != RequestStatus.OPEN) {
            logger.warn("⚠️ Заявка id={} в статусе {}, удаление запрещено",
                    requestId, request.getCondition());
            return false;
        }

        requestRepository.delete(request);
        logger.info("🗑️ Заявка id={} удалена", requestId);
        return true;
    }

    // закрытие заявки: OPEN → CANCELLED (отмена)
    @Transactional
    public boolean closeRequest(Long requestId) {
        Optional<Request> optional = requestRepository.findById(requestId);
        if (optional.isEmpty()) {
            return false;
        }

        Request request = optional.get();

        if (request.getCondition() != RequestStatus.OPEN) {
            logger.warn("⚠️ Заявка id={} в статусе {}, закрытие запрещено",
                    requestId, request.getCondition());
            return false;
        }

        request.setCondition(RequestStatus.CANCELLED);
        requestRepository.save(request);

        logger.info("❌ Заявка id={} закрыта (отменена). Сотрудник: {}",
                requestId,
                request.getCooperator() != null ? request.getCooperator().getName() : "не указан");
        return true;
    }

    // все заявки за период
    @Transactional(readOnly = true)
    public List<Request> findByPeriod(Instant from, Instant to) {
        return requestRepository.findByTimeOfCreationBetween(from, to);
    }

    // заявки за период с фильтром по статусу
    @Transactional(readOnly = true)
    public List<Request> findByPeriodAndStatus(Instant from, Instant to, RequestStatus status) {
        if (status == null) {
            return requestRepository.findByTimeOfCreationBetween(from, to);
        }
        return requestRepository.findByConditionAndTimeOfCreationBetween(status, from, to);
    }

    // все заявки сотрудника за период
    @Transactional(readOnly = true)
    public List<Request> findByEmployeeAndPeriod(Long employeeId, Instant from, Instant to) {
        return requestRepository.findByCooperatorIdAndTimeOfCreationBetween(employeeId, from, to);
    }

    // все заявки сотрудника (без ограничения по времени)
    @Transactional(readOnly = true)
    public List<Request> findByEmployee(Long employeeId) {
        return requestRepository.findByCooperatorId(employeeId);
    }

    // подключённые заявки сотрудника за период (по connectedAt — для ЗП)
    @Transactional(readOnly = true)
    public List<Request> findCompletedByEmployeeAndPeriod(Long employeeId, Instant from, Instant to) {
        return requestRepository.findByCooperatorIdAndConnectedAtBetween(employeeId, from, to);
    }

    // все подключённые заявки сотрудника (для отчёта "за всё время")
    @Transactional(readOnly = true)
    public List<Request> findCompletedByEmployee(Long employeeId) {
        return requestRepository.findByCooperatorIdAndCondition(employeeId, RequestStatus.COMPLETED);
    }
}