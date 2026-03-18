package com.studysync.config;

import com.studysync.entity.*;
import com.studysync.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final UserTopicRepository userTopicRepository;
    private final LearningSessionRepository learningSessionRepository;
    private final SavedContentRepository savedContentRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final StreakLogRepository streakLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("База данных уже содержит данные. Инициализация пропущена.");
            return;
        }

        log.info("Инициализация тестовых данных...");

        // ── Пользователи ──────────────────────────────────────────────────────
        User alice = userRepository.save(User.builder()
                .username("alice")
                .email("alice@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .xpTotal(1250)
                .level(5)
                .streakDays(7)
                .lastActivityDate(LocalDate.now())
                .build());

        User bob = userRepository.save(User.builder()
                .username("bob")
                .email("bob@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .xpTotal(630)
                .level(3)
                .streakDays(3)
                .lastActivityDate(LocalDate.now().minusDays(1))
                .build());

        User carol = userRepository.save(User.builder()
                .username("carol")
                .email("carol@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .xpTotal(200)
                .level(2)
                .streakDays(1)
                .lastActivityDate(LocalDate.now().minusDays(3))
                .build());

        log.info("Создано {} пользователей", 3);

        // ── Темы ──────────────────────────────────────────────────────────────
        Topic javaTopic = topicRepository.save(Topic.builder()
                .name("Java Programming")
                .slug("java-programming")
                .description("Объектно-ориентированный язык программирования Java")
                .wikiSummary("Java — высокоуровневый объектно-ориентированный язык программирования, " +
                        "разработанный компанией Sun Microsystems в 1995 году.")
                .cachedAt(LocalDateTime.now())
                .build());

        Topic springTopic = topicRepository.save(Topic.builder()
                .name("Spring Framework")
                .slug("spring-framework")
                .description("Фреймворк для создания enterprise Java-приложений")
                .wikiSummary("Spring Framework — универсальный фреймворк с открытым исходным кодом " +
                        "для Java-платформы.")
                .cachedAt(LocalDateTime.now())
                .build());

        Topic pythonTopic = topicRepository.save(Topic.builder()
                .name("Python")
                .slug("python")
                .description("Высокоуровневый язык программирования общего назначения")
                .wikiSummary("Python — высокоуровневый язык программирования общего назначения, " +
                        "ориентированный на повышение производительности разработчика.")
                .cachedAt(LocalDateTime.now())
                .build());

        Topic mlTopic = topicRepository.save(Topic.builder()
                .name("Machine Learning")
                .slug("machine-learning")
                .description("Раздел искусственного интеллекта, методы обучения машин")
                .wikiSummary("Машинное обучение — класс методов искусственного интеллекта, " +
                        "характерной чертой которых является не прямое решение задачи, " +
                        "а обучение в процессе применения решений множества сходных задач.")
                .cachedAt(LocalDateTime.now())
                .build());

        Topic sqlTopic = topicRepository.save(Topic.builder()
                .name("SQL")
                .slug("sql")
                .description("Язык структурированных запросов для работы с базами данных")
                .wikiSummary("SQL (Structured Query Language) — декларативный язык " +
                        "программирования для управления данными в реляционных базах данных.")
                .cachedAt(LocalDateTime.now())
                .build());

        log.info("Создано {} тем", 5);

        // ── UserTopic (прогресс пользователей по темам) ───────────────────────
        userTopicRepository.saveAll(List.of(
                UserTopic.builder().user(alice).topic(javaTopic)
                        .xpEarned(600).progressPercent(80f)
                        .startedAt(LocalDateTime.now().minusDays(30)).build(),
                UserTopic.builder().user(alice).topic(springTopic)
                        .xpEarned(400).progressPercent(55f)
                        .startedAt(LocalDateTime.now().minusDays(20)).build(),
                UserTopic.builder().user(alice).topic(sqlTopic)
                        .xpEarned(250).progressPercent(40f)
                        .startedAt(LocalDateTime.now().minusDays(10)).build(),

                UserTopic.builder().user(bob).topic(pythonTopic)
                        .xpEarned(430).progressPercent(65f)
                        .startedAt(LocalDateTime.now().minusDays(25)).build(),
                UserTopic.builder().user(bob).topic(mlTopic)
                        .xpEarned(200).progressPercent(30f)
                        .startedAt(LocalDateTime.now().minusDays(15)).build(),

                UserTopic.builder().user(carol).topic(javaTopic)
                        .xpEarned(200).progressPercent(25f)
                        .startedAt(LocalDateTime.now().minusDays(7)).build()
        ));

        log.info("Создана прогресс-таблица UserTopic");

        // ── Сессии обучения ───────────────────────────────────────────────────
        learningSessionRepository.saveAll(List.of(
                // Alice — Java
                LearningSession.builder().user(alice).topic(javaTopic)
                        .durationSeconds(3600).xpGained(120)
                        .sessionDate(LocalDate.now().minusDays(6)).build(),
                LearningSession.builder().user(alice).topic(javaTopic)
                        .durationSeconds(2700).xpGained(90)
                        .sessionDate(LocalDate.now().minusDays(5)).build(),
                // Alice — Spring
                LearningSession.builder().user(alice).topic(springTopic)
                        .durationSeconds(4500).xpGained(150)
                        .sessionDate(LocalDate.now().minusDays(4)).build(),
                LearningSession.builder().user(alice).topic(springTopic)
                        .durationSeconds(3000).xpGained(100)
                        .sessionDate(LocalDate.now().minusDays(3)).build(),
                // Alice — SQL
                LearningSession.builder().user(alice).topic(sqlTopic)
                        .durationSeconds(1800).xpGained(60)
                        .sessionDate(LocalDate.now().minusDays(2)).build(),
                LearningSession.builder().user(alice).topic(sqlTopic)
                        .durationSeconds(2400).xpGained(80)
                        .sessionDate(LocalDate.now().minusDays(1)).build(),
                LearningSession.builder().user(alice).topic(javaTopic)
                        .durationSeconds(1800).xpGained(60)
                        .sessionDate(LocalDate.now()).build(),

                // Bob — Python
                LearningSession.builder().user(bob).topic(pythonTopic)
                        .durationSeconds(3600).xpGained(120)
                        .sessionDate(LocalDate.now().minusDays(3)).build(),
                LearningSession.builder().user(bob).topic(pythonTopic)
                        .durationSeconds(2700).xpGained(90)
                        .sessionDate(LocalDate.now().minusDays(2)).build(),
                // Bob — ML
                LearningSession.builder().user(bob).topic(mlTopic)
                        .durationSeconds(3000).xpGained(100)
                        .sessionDate(LocalDate.now().minusDays(1)).build(),
                LearningSession.builder().user(bob).topic(mlTopic)
                        .durationSeconds(1800).xpGained(60)
                        .sessionDate(LocalDate.now()).build(),

                // Carol — Java
                LearningSession.builder().user(carol).topic(javaTopic)
                        .durationSeconds(2400).xpGained(80)
                        .sessionDate(LocalDate.now().minusDays(2)).build(),
                LearningSession.builder().user(carol).topic(javaTopic)
                        .durationSeconds(1800).xpGained(60)
                        .sessionDate(LocalDate.now()).build()
        ));

        log.info("Создано 13 сессий обучения");

        // ── Сохранённый контент ───────────────────────────────────────────────
        savedContentRepository.saveAll(List.of(
                SavedContent.builder().user(alice).contentType(ContentType.YOUTUBE)
                        .externalId("dQw4w9WgXcQ")
                        .title("Java Full Course for Beginners")
                        .sourceUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
                        .thumbnailUrl("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg")
                        .isCompleted(true).build(),

                SavedContent.builder().user(alice).contentType(ContentType.YOUTUBE)
                        .externalId("gPPu_AbK4sM")
                        .title("Spring Boot Tutorial")
                        .sourceUrl("https://www.youtube.com/watch?v=gPPu_AbK4sM")
                        .thumbnailUrl("https://img.youtube.com/vi/gPPu_AbK4sM/hqdefault.jpg")
                        .isCompleted(false).build(),

                SavedContent.builder().user(alice).contentType(ContentType.WIKIPEDIA)
                        .externalId("SQL")
                        .title("SQL — Википедия")
                        .sourceUrl("https://ru.wikipedia.org/wiki/SQL")
                        .isCompleted(false).build(),

                SavedContent.builder().user(alice).contentType(ContentType.EDX)
                        .externalId("course-v1:MITx+6.00.1x+2T2017")
                        .title("Introduction to Computer Science and Programming Using Python")
                        .sourceUrl("https://www.edx.org/course/introduction-to-computer-science-and-programming-7")
                        .isCompleted(false).build(),

                SavedContent.builder().user(bob).contentType(ContentType.YOUTUBE)
                        .externalId("rfscVS0vtbw")
                        .title("Learn Python - Full Course for Beginners")
                        .sourceUrl("https://www.youtube.com/watch?v=rfscVS0vtbw")
                        .thumbnailUrl("https://img.youtube.com/vi/rfscVS0vtbw/hqdefault.jpg")
                        .isCompleted(true).build(),

                SavedContent.builder().user(bob).contentType(ContentType.WIKIPEDIA)
                        .externalId("Machine_learning")
                        .title("Machine Learning — Wikipedia")
                        .sourceUrl("https://en.wikipedia.org/wiki/Machine_learning")
                        .isCompleted(false).build(),

                SavedContent.builder().user(carol).contentType(ContentType.YOUTUBE)
                        .externalId("eIrMbAQkjiE")
                        .title("Java Tutorial for Beginners")
                        .sourceUrl("https://www.youtube.com/watch?v=eIrMbAQkjiE")
                        .thumbnailUrl("https://img.youtube.com/vi/eIrMbAQkjiE/hqdefault.jpg")
                        .isCompleted(false).build()
        ));

        log.info("Создано 7 единиц сохранённого контента");

        // ── История поиска ────────────────────────────────────────────────────
        searchHistoryRepository.saveAll(List.of(
                SearchHistory.builder().user(alice).rawQuery("java collections framework")
                        .extractedTags("java,collections").build(),
                SearchHistory.builder().user(alice).rawQuery("spring security jwt")
                        .extractedTags("spring,security,jwt").build(),
                SearchHistory.builder().user(alice).rawQuery("sql joins explained")
                        .extractedTags("sql,joins").build(),
                SearchHistory.builder().user(alice).rawQuery("hibernate vs jpa")
                        .extractedTags("hibernate,jpa,java").build(),

                SearchHistory.builder().user(bob).rawQuery("python data science tutorial")
                        .extractedTags("python,data-science").build(),
                SearchHistory.builder().user(bob).rawQuery("machine learning algorithms")
                        .extractedTags("machine-learning,algorithms").build(),
                SearchHistory.builder().user(bob).rawQuery("pandas tutorial beginners")
                        .extractedTags("python,pandas").build(),

                SearchHistory.builder().user(carol).rawQuery("java for beginners")
                        .extractedTags("java,beginners").build(),
                SearchHistory.builder().user(carol).rawQuery("oop principles java")
                        .extractedTags("java,oop").build()
        ));

        log.info("Создано 9 записей истории поиска");

        // ── Streak log ────────────────────────────────────────────────────────
        for (int i = 6; i >= 0; i--) {
            streakLogRepository.save(StreakLog.builder()
                    .user(alice)
                    .logDate(LocalDate.now().minusDays(i))
                    .xpGained(i == 0 ? 60 : 100 + (i * 10))
                    .sessionsCount(i == 0 ? 1 : 2)
                    .build());
        }
        for (int i = 2; i >= 0; i--) {
            streakLogRepository.save(StreakLog.builder()
                    .user(bob)
                    .logDate(LocalDate.now().minusDays(i))
                    .xpGained(80 + (i * 15))
                    .sessionsCount(1)
                    .build());
        }
        streakLogRepository.save(StreakLog.builder()
                .user(carol)
                .logDate(LocalDate.now())
                .xpGained(80)
                .sessionsCount(1)
                .build());

        log.info("Создано {} записей streak log", 7 + 3 + 1);
        log.info("✅ Тестовые данные успешно загружены!");
    }
}

