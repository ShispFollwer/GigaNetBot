package com.romanov.GigaNetBot.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "requests")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Request {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cooperator_id")
    private Employee cooperator;

    private String address;
    private String phoneNumber;
    private String subName;
    private double rate;

    @Enumerated(EnumType.STRING)
    private RequestStatus condition;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant timeOfCreation;

    @Column(name = "time_of_change")
    @UpdateTimestamp
    private Instant timeOfChange;

    private Instant connectedAt;
}