package com.romanov.GigaNetBot.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "employees")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true)
    private String telegramUsername;

    // Обратная связь с Request
    @OneToMany(mappedBy = "cooperator", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Request> requestList = new ArrayList<>();

    // Обратная связь с Trip (ManyToMany)
    @ManyToMany(mappedBy = "participants")
    private List<Trip> trips = new ArrayList<>();
}