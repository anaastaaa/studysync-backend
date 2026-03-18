package com.studysync.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;

    @Column(unique = true)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "xp_total")
    @Builder.Default
    private int xpTotal = 0;

    @Builder.Default
    private int level = 1;

    @Column(name = "streak_days")
    @Builder.Default
    private int streakDays = 0;

    @Column(name = "last_activity_date")
    private LocalDate lastActivityDate;

    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;
}

