package com.romanov.GigaNetBot.repository;

import com.romanov.GigaNetBot.models.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {

    // все выезды, в которых участвует сотрудник
    List<Trip> findByParticipantsId(Long employeeId);
}