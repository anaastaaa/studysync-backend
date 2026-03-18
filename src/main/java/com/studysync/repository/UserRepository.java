package com.studysync.repository;

import com.studysync.entity.User;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    // Атомарное начисление XP — UPDATE без загрузки entity в память
    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.xpTotal = u.xpTotal + :xp, " +
           "u.level = :level WHERE u.id = :id")
    void updateXpAndLevel(@Param("id") Long id,
                          @Param("xp") int xp,
                          @Param("level") int level);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.streakDays = :streak, " +
           "u.lastActivityDate = :date WHERE u.id = :id")
    void updateStreak(@Param("id") Long id,
                      @Param("streak") int streak,
                      @Param("date") LocalDate date);
}

