package ru.reservio;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
class Visit {
    @Id Long id;
    LocalDateTime startedAt;
    String client;
    String master;
    String service;
}
