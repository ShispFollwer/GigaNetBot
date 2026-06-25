package com.romanov.GigaNetBot.repository;

import com.romanov.GigaNetBot.models.Request;
import com.romanov.GigaNetBot.models.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface RequestRepository extends JpaRepository<Request, Long> {

    List<Request> findByCondition(RequestStatus condition);

    List<Request> findByConditionAndTimeOfCreationBetween(
            RequestStatus condition, Instant from, Instant to);

    List<Request> findByTimeOfCreationBetween(Instant from, Instant to);

    List<Request> findByCooperatorIdAndTimeOfCreationBetween(
            Long cooperatorId, Instant from, Instant to);

    List<Request> findByCooperatorId(Long cooperatorId);

    // заявки сотрудника по времени подключения (для ЗП)
    List<Request> findByCooperatorIdAndConnectedAtBetween(
            Long cooperatorId, Instant from, Instant to);

    // все подключённые заявки сотрудника (для отчёта "за всё время")
    List<Request> findByCooperatorIdAndCondition(
            Long cooperatorId, RequestStatus condition);
}