package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.models.Employee;
import com.romanov.GigaNetBot.models.Trip;
import com.romanov.GigaNetBot.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class TripService {

    private static final Logger logger = LoggerFactory.getLogger(TripService.class);

    private final TripRepository tripRepository;

    public TripService(TripRepository tripRepository) {
        this.tripRepository = tripRepository;
    }


    // создаёт выезд с участниками.
    @Transactional
    public Trip createTrip(LocalDate date, String description, double cost, List<Employee> participants) {
        Trip trip = new Trip();
        trip.setDate(date);
        trip.setDescription(description);
        trip.setCost(cost);
        trip.setParticipants(participants != null ? participants : new ArrayList<>());

        Trip saved = tripRepository.save(trip);
        logger.info("✅ Выезд создан: id={}, дата={}, участников={}, стоимость={}",
                saved.getId(), date, saved.getParticipants().size(), cost);
        return saved;
    }

    // полное обновление выезда (данные, участники остаются)
    @Transactional
    public boolean updateTrip(Long tripId, LocalDate newDate, String newDescription, double newCost) {
        Optional<Trip> optional = tripRepository.findById(tripId);
        if (optional.isEmpty()) {
            return false;
        }

        Trip trip = optional.get();
        trip.setDate(newDate);
        trip.setDescription(newDescription);
        trip.setCost(newCost);

        tripRepository.save(trip);
        logger.info("✅ Выезд id={} обновлён", tripId);
        return true;
    }

    // удаление выезда с очисткой связей
    @Transactional
    public boolean deleteTrip(Long tripId) {
        Optional<Trip> optional = tripRepository.findById(tripId);
        if (optional.isEmpty()) {
            return false;
        }

        Trip trip = optional.get();

        // очищаем связи с участниками (чтобы не было проблем с ManyToMany)
        if (trip.getParticipants() != null) {
            trip.getParticipants().clear();
            tripRepository.save(trip);
        }

        tripRepository.delete(trip);
        logger.info("🗑️ Выезд id={} удалён", tripId);
        return true;
    }

    @Transactional(readOnly = true)
    public List<Trip> findAll() {
        return tripRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Trip> findById(Long id) {
        return tripRepository.findById(id);
    }

    // все выезды сотрудника
    @Transactional(readOnly = true)
    public List<Trip> findByEmployee(Long employeeId) {
        return tripRepository.findByParticipantsId(employeeId);
    }


}