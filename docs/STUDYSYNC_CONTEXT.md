# StudySync Backend — контекст проекта для AI-агента

> Этот файл читай ПЕРВЫМ перед генерацией любого кода.
> Он описывает всю архитектуру, решения и соглашения проекта.
> Последнее обновление: 2026-03-17

---

## 1. Что это за проект

Мобильное приложение **StudySync** — трекер обучения и прогресса.
Этот репозиторий: **бэкенд на Spring Boot**.
Клиент: Android-приложение на Kotlin + Jetpack Compose (отдельный репозиторий).

**Стек:**
- Java 17, Spring Boot **3.5.11**, Maven
- Spring Web (REST), Spring Security (JWT), Spring Data JPA, Spring WebFlux (WebClient)
- MySQL 8, WebClient (для внешних API)
- Lombok, Jakarta Validation
- jjwt 0.12.6

---

## 2. Структура пакетов

```
com.studysync
├── config/          # SecurityConfig, JwtConfig, WebClientConfig, DataInitializer
├── controller/      # AuthController, SearchController, ProgressController,
│                    # SessionController, SavedController, TopicController,
│                    # GlobalExceptionHandler
├── service/         # интерфейс + Impl для каждого контроллера + StreakService
├── external/        # NlpClient, YoutubeClient, WikipediaClient, EdxClient, DevToClient
├── repository/      # JpaRepository-интерфейсы
├── entity/          # JPA @Entity классы
├── dto/             # Java record DTO (request/response)
└── security/        # JwtUtil, JwtAuthFilter, UserDetailsServiceImpl
```

**Правило слоёв:** Controller → Service → Repository/External.
Controller не знает про JPA, Service не знает про HTTP.

---

## 3. Сущности (entity)

### User (`users`)
```java
Long id, String username, String email, String passwordHash,
int xpTotal (default 0), int level (default 1),
int streakDays (default 0), LocalDate lastActivityDate,
LocalDateTime createdAt (@CreationTimestamp)
```

### Topic (`topics`)
```java
Long id, String name, String slug (UNIQUE),
String description, String wikiSummary, LocalDateTime cachedAt
```

### UserTopic (`user_topics`)
```java
Long id,
@ManyToOne User user,
@ManyToOne Topic topic,
int xpEarned (default 0),
Float progressPercent (default 0),
Integer totalStudySeconds (default 0),  // суммарное время сессий по теме
LocalDateTime startedAt
```

### LearningSession (`learning_sessions`)
```java
Long id,
@ManyToOne User user,
@ManyToOne Topic topic,
int durationSeconds, int xpGained,
LocalDate sessionDate,
LocalDateTime createdAt
```

### StreakLog (`streak_log`)
```java
Long id,
@ManyToOne User user,
LocalDate logDate,
int xpGained, int sessionsCount
```

### StreakFreeze (`streak_freeze`)
```java
Long id,
@ManyToOne User user,
LocalDate usedAt,      // null = не использована
LocalDate createdAt
```

### SavedContent (`saved_content`)
```java
Long id,
@ManyToOne User user,
@Enumerated ContentType contentType  // YOUTUBE | EDX | WIKIPEDIA | BOOK | CUSTOM_YOUTUBE | CUSTOM_URL | CUSTOM_NOTE
String externalId, String title, String sourceUrl, String thumbnailUrl,
String noteContent (TEXT, nullable),  // только для CUSTOM_NOTE
boolean isCompleted (default false),
LocalDateTime savedAt,
Long topicId   // nullable, без @ManyToOne — хранится как plain Long
```

### SearchHistory (`search_history`)
```java
Long id,
@ManyToOne User user,
String rawQuery, String extractedTags,
LocalDateTime searchedAt
```

### ContentType (enum)
```java
YOUTUBE,        // видео из поиска YouTube API
EDX,            // книга из Google Books API (класс EdxClient — историческое название)
WIKIPEDIA,      // статья Википедии
BOOK,           // книга (тип результата из Google Books)
CUSTOM_YOUTUBE, // YouTube-ссылка, добавленная вручную пользователем
CUSTOM_URL,     // произвольная веб-ссылка, добавленная вручную
CUSTOM_NOTE     // заметка пользователя (без sourceUrl, externalId = UUID)
```

---

## 4. REST API — все эндпоинты

**Базовый путь:** `/api`
**Аутентификация:** JWT Bearer в заголовке `Authorization`.
**Публичные** (без токена): `POST /api/auth/register`, `POST /api/auth/login`.

### Auth — `/api/auth`
| Метод | Путь        | Тело запроса / Параметры           | Ответ                          |
|-------|-------------|------------------------------------|--------------------------------|
| POST  | /register   | `RegisterRequest`                  | `201 AuthResponse`             |
| POST  | /login      | `LoginRequest`                     | `200 AuthResponse`             |
| GET   | /me         | —                                  | `200 AuthResponse`             |

### Search — `/api/search`
| Метод | Путь        | Параметры                          | Ответ                          |
|-------|-------------|------------------------------------|--------------------------------|
| GET   | /           | `?q=текст`                         | `200 SearchResponse`           |
| GET   | /history    | —                                  | `200 List<SearchHistoryItem>`  |

### Topics — `/api/topics`
| Метод  | Путь        | Тело / Параметры                   | Ответ                          |
|--------|-------------|------------------------------------|--------------------------------|
| GET    | /           | —                                  | `200 List<Topic>`              |
| GET    | /my         | —                                  | `200 List<UserTopicResponse>`  |
| POST   | /my         | `AddTopicRequest`                  | `201 UserTopicResponse`        |
| DELETE | /my/{id}    | —                                  | `204`                          |

> `GET /api/topics` — публично доступный каталог тем (требует JWT), реализован в `SearchController`, возвращает все темы из БД, отсортированные по имени.

### Progress — `/api/progress`
| Метод | Путь        | Параметры                          | Ответ                          |
|-------|-------------|------------------------------------|--------------------------------|
| GET   | /           | —                                  | `200 ProgressResponse`         |
| GET   | /weekly     | —                                  | `200 List<WeeklyDay>`          |
| GET   | /streak     | —                                  | `200 StreakResponse`           |
| GET   | /freeze     | —                                  | `200 FreezeResponse`           |
| GET   | /analytics  | —                                  | `200 AnalyticsResponse`        |

### Sessions — `/api/sessions`
| Метод  | Путь    | Тело / Параметры                   | Ответ                          |
|--------|---------|------------------------------------|--------------------------------|
| POST   | /       | `SessionRequest`                   | `201 SessionResponse`          |
| GET    | /       | —                                  | `200 List<SessionItem>`        |
| DELETE | /{id}   | —                                  | `204`                          |

### Saved — `/api/saved`
| Метод | Путь          | Тело / Параметры                              | Ответ                    |
|-------|---------------|-----------------------------------------------|--------------------------|
| GET   | /             | `?type=YOUTUBE&status=active&topicId=1`       | `200 List<SavedItem>`    |
| POST  | /             | `SavedRequest`                                | `201 SavedItem`          |
| PUT   | /{id}/complete| —                                             | `200 SessionResponse`    |
| DELETE| /{id}         | —                                             | `204`                    |

---

## 5. DTO — структуры

### Requests
```java
// Аутентификация
record RegisterRequest(@NotBlank String username, @Email String email, @Size(min=6) String password)
record LoginRequest(@Email String email, @NotBlank String password)

// Темы
record AddTopicRequest(@NotBlank String name, String slug)  // slug необязателен; если null/blank — генерируется автоматически транслитерацией из name

// Сессия
record SessionRequest(@NotNull Long topicId, @Min(1) int durationSeconds)

// Сохранённые
record SavedRequest(
    @NotBlank String contentType,   // "YOUTUBE" | "EDX" | "WIKIPEDIA" | "BOOK" |
                                    // "CUSTOM_YOUTUBE" | "CUSTOM_URL" | "CUSTOM_NOTE"
    String externalId,              // обязателен для YOUTUBE/EDX/WIKIPEDIA/BOOK; для остальных — nullable
    @NotBlank String title,
    String sourceUrl,               // обязателен для CUSTOM_YOUTUBE, CUSTOM_URL и обычных типов;
                                    // null для CUSTOM_NOTE
    String thumbnailUrl,
    @NotNull Long topicId,          // обязателен — привязка к теме пользователя
    String noteContent              // только для CUSTOM_NOTE
)
```

### Responses
```java
// Авторизация
record AuthResponse(String token, Long id, String username, String email, int level, int xpTotal, int streakDays)

// Темы пользователя
record UserTopicResponse(Long id, Long topicId, String name, String slug,
                         Float progressPercent, Integer xpEarned, String startedAt,
                         Integer totalStudyMinutes)

// Прогресс
record ProgressResponse(int level, int xpTotal, int xpToNextLevel, int streakDays, List<TopicProgress> topics)
record TopicProgress(Long topicId, String name, Float progressPercent, int xpEarned)
record WeeklyDay(String date, int durationMinutes, int xpGained, int sessionsCount)
record StreakResponse(int currentStreak, List<StreakDayInfo> log)
record StreakDayInfo(String date, boolean active, int sessionsCount, int xpGained)
record FreezeResponse(int freezesAvailable, int freezesUsed)

// Аналитика
record TopicTimeStats(Long topicId, String name, int totalMinutes)
record AnalyticsResponse(
    int totalSessions,
    int totalMinutes,
    int totalXpEarned,
    int avgSessionMinutes,
    String topTopicName,
    List<WeeklyDay> weekly,
    String bestDayOfWeek,       // null если нет данных, на русском: "Понедельник"..
    int currentWeekXp,
    int previousWeekXp,
    List<TopicTimeStats> topicStats
)

// Сессии
record SessionResponse(Long sessionId, int xpGained, int newTotalXp, int newLevel, boolean leveledUp)
record SessionItem(Long id, String topicName, int durationSeconds, int xpGained, String sessionDate)

// Сохранённые
record SavedItem(Long id, String contentType, String title, String sourceUrl,
                 String thumbnailUrl, boolean isCompleted, String savedAt,
                 Long topicId, String topicName, String noteContent)

// Поиск
record SearchResult(String type, String title, String url, String thumbnail, String description, String source)
record SearchResponse(List<String> tags, List<SearchResult> results)
record SearchHistoryItem(Long id, String rawQuery, List<String> extractedTags, String searchedAt)
```

---

## 6. Ключевые архитектурные решения

### JWT-аутентификация
- Токен генерируется при login/register, живёт **24 часа** (86400000 мс)
- `JwtAuthFilter extends OncePerRequestFilter` — перехватывает каждый запрос
- Текущий пользователь в контроллерах через `@AuthenticationPrincipal UserDetails`
- Email хранится как `username` в UserDetails (т.е. `userDetails.getUsername()` → email)
- Получение userId в контроллере:
  ```java
  userRepository.findByEmail(userDetails.getUsername()).orElseThrow().getId()
  ```
- Библиотека: `io.jsonwebtoken:jjwt-api:0.12.6` + `jjwt-impl` + `jjwt-jackson`

### Геймификация — система XP и уровней
```
Формула уровня: XP_needed(n) = 100 × n²
Уровень 1: 0–99 XP
Уровень 2: 100–399 XP
Уровень 3: 400–899 XP
...

Начисление XP за сессию (baseXp × multiplier + streakBonus):

baseXp по длительности:
- < 10 мин  (< 600 сек):   +5 XP
- 10–29 мин (600–1799 сек): +15 XP
- 30–59 мин (1800–3599 сек): +25 XP
- 60+ мин   (3600+ сек):    +40 XP

multiplier за стрик:
- streakDays < 3:  × 1.0
- streakDays 3–6:  × 1.2
- streakDays 7+:   × 1.5

streakBonus = min(streakDays, 7) × 15

totalXp = round(baseXp × multiplier) + streakBonus

Отметил complete (PUT /saved/{id}/complete): +10 XP (без множителя)
```

`POST /sessions` — @Transactional метод, делает всё атомарно:
1. Записывает `LearningSession`
2. Считает `baseXp` через `calculateXp(durationSeconds)`
3. Вызывает `streakService.updateStreak(userId)` → получает `newStreak`
4. Применяет `multiplier = calculateMultiplier(newStreak)`
5. `sessionXp = round(baseXp × multiplier)`
6. `streakBonus = min(newStreak, 7) × 15`
7. Обновляет `UserTopic.totalStudySeconds += durationSeconds`, пересчитывает `progressPercent`
8. Начисляет XP пользователю, пересчитывает `level`
9. Возвращает `SessionResponse { sessionId, xpGained=totalXp, newTotalXp, newLevel, leveledUp }`

### Прогресс темы (progressPercent)
```
progressPercent = (completedMaterials / totalMaterials) × 100
Диапазон: 0..100.
Пересчитывается при: создании сессии, complete материала, удалении материала.

Примечание: при 0 материалах в теме → progressPercent = 0.
```

`SessionServiceImpl.createSession()` пересчитывает прогресс по количеству завершённых / всего материалов в теме.

### Пользовательские материалы (CUSTOM_*)

При `POST /api/saved` логика определения `externalId` и `sourceUrl` зависит от типа:

| Тип            | externalId                          | sourceUrl              | noteContent |
|----------------|-------------------------------------|------------------------|-------------|
| YOUTUBE/EDX/etc| обязателен (`request.externalId`)   | обязателен             | —           |
| CUSTOM_YOUTUBE | извлекается из YouTube URL          | обязателен (YouTube URL)| —          |
| CUSTOM_URL     | равен sourceUrl                     | обязателен (http/https)| —           |
| CUSTOM_NOTE    | `UUID.randomUUID()` (авто)          | null                   | обязателен  |

- `CUSTOM_NOTE` не проверяется на дубликаты (каждый раз новый UUID)
- `CUSTOM_YOUTUBE` принимает форматы: `youtube.com/watch?v=`, `youtu.be/`, `/shorts/`
- При сохранении любого материала: `userTopic.xpEarned += 5`

### Заморозка стрика
- Таблица `streak_freeze`: одна запись = одна заморозка
- `usedAt = null` — заморозка доступна; `usedAt = дата` — использована
- Выдаётся автоматически при `newStreak % 7 == 0`, максимум 2 доступных одновременно
- Применяется в `StreakServiceImpl`: если пропущен день и есть доступная заморозка —
  стрик продолжается, `usedAt` заполняется датой пропущенного дня
- `GET /api/progress/freeze` → `{ freezesAvailable, freezesUsed }`

### Поиск — поток данных
```
Android → GET /search?q=текст
  → NlpClient.extractTags(q)            // простое разбиение по пробелам
  → CompletableFuture.allOf(
      YoutubeClient.search(tags),        // YouTube Data API v3
      EdxClient.search(tags),            // Google Books API (исторически "edX")
      WikipediaClient.getSummary(tags),  // Wikipedia REST API
      DevToClient.search(tags)           // DEV.to API (статьи по тегу)
    )
  → маппинг в List<SearchResult>
  → порядок в ответе: YouTube → DEV.to → Wikipedia → Google Books
  → сохранение в search_history
  → SearchResponse { tags, results }
```

Все четыре внешних вызова идут параллельно через `CompletableFuture`.

### Паттерны и соглашения
- **Service layer**: всегда интерфейс + Impl (`AuthService` / `AuthServiceImpl`)
- **DTO**: Java `record` — без Lombok-аннотаций
- **Entity**: Lombok `@Data` / `@Builder` / `@NoArgsConstructor` / `@AllArgsConstructor`
- **Ошибки**: `GlobalExceptionHandler` (`@ControllerAdvice`) → `{ error, message, status }`
- **Валидация**: `@Valid` на `@RequestBody`, jakarta-аннотации на полях DTO
- **Логирование**: `@Slf4j` (Lombok) на всех классах сервисов и контроллеров

---

## 7. Внешние API — детали интеграции

### YouTube Data API v3
- Эндпоинт: `https://www.googleapis.com/youtube/v3/search`
- Параметры: `q`, `type=video`, `maxResults=5`, `key=${youtube.api.key}`
- Маппинг: `items[].snippet` → `{ title, channelTitle, thumbnails.default.url }`
- URL видео: `https://youtube.com/watch?v={items[].id.videoId}`

### Google Books API (класс EdxClient — историческое название)
- Эндпоинт: `https://www.googleapis.com/books/v1/volumes`
- Параметры: `q`, `maxResults=3`, `printType=books`, `key=${google.books.api.key}` (необязателен)
- Если запрос содержит кириллицу — добавляется `langRestrict=ru`
- Маппинг: `items[].volumeInfo` → `{ title, authors[0], description, imageLinks.thumbnail }`
- URL книги: `https://books.google.com/books?id={items[].id}`

### DEV.to API (DevToClient)
- Эндпоинт: `https://dev.to/api/articles?tag={tag}&per_page=3`
- Без аутентификации
- Стратегия: сначала поиск по первому тегу; если пусто — по второму; иначе пустой список
- Маппинг: `articles[].title`, `articles[].url`, `articles[].social_image`, `articles[].description`
- Тип результата: `"article"`, источник: `"DEV.to"`

### Wikipedia REST API (бесплатно, без ключа)
- Шаг 1: `https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch={query}&srlimit=3`
- Шаг 2: для каждого найденного заголовка — `https://en.wikipedia.org/api/rest_v1/page/summary/{title}`
- Поле ответа: `extract` — краткое описание, обрезается до 300 символов

### NLP (NlpClient — локальный, без внешних запросов)
- Разбивает строку по пробелам, фильтрует слова длиной > 2 символов
- Удаляет стоп-слова (русские или английские — по наличию кириллицы)
- Интеграция с HuggingFace отключена; `huggingface.api.key` в properties не используется

---

## 8. application.properties (актуальный шаблон)

```properties
spring.application.name=studysync-backend

# БД
spring.datasource.url=jdbc:mysql://localhost:3306/studysync
spring.datasource.username=root
spring.datasource.password=ЗАМЕНИ
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA / Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# JWT
jwt.secret=ЗАМЕНИ_НА_СТРОКУ_МИНИМУМ_32_СИМВОЛА
jwt.expiration=86400000

# Внешние API
youtube.api.key=ЗАМЕНИ
google.books.api.key=ЗАМЕНИ_ИЛИ_ОСТАВИТЬ_ПУСТЫМ   # необязателен
huggingface.api.key=ЗАМЕНИ                          # не используется в коде

# Сервер
server.port=8080
```

---

## 8.1. Flyway-миграции

| Файл                              | Содержание                                          |
|-----------------------------------|-----------------------------------------------------|
| `V2__add_custom_materials.sql`    | `ALTER TABLE saved_content ADD COLUMN note_content TEXT NULL` |

---

## 9. Что НЕ реализовано (намеренно, MVP)

- Кеширование (Redis)
- Email-верификация при регистрации
- Refresh tokens
- Пагинация списков (можно добавить через `Pageable`)
- Загрузка аватара пользователя
- Push-уведомления

---

## 10. Инструкции для агента

**При генерации нового файла:**
1. Определи слой файла (controller / service / entity / dto / etc.)
2. Следуй паттернам из раздела 6 — интерфейс+Impl для сервисов, record для DTO
3. Используй `@Slf4j` (Lombok) для логирования во всех сервисах и контроллерах
4. Все методы сервисов — `public` или package-private, НЕ `protected`
5. Не создавай статических утилитных методов в entity-классах
6. Для получения ID текущего пользователя — через `userRepository.findByEmail(userDetails.getUsername())`, НЕ через `SecurityContextHolder` напрямую
7. `@RequestMapping` на контроллере — полный путь с `/api/...`

**При изменении существующего файла:**
1. Не меняй сигнатуры методов в интерфейсах без крайней необходимости
2. `@Transactional` — только на методах сервисов, не репозиториев
3. Не добавляй бизнес-логику в контроллеры — только вызов сервиса и `return ResponseEntity`

**Типичные зависимости в контроллере:**
```java
private final XxxService xxxService;
private final UserRepository userRepository; // для getUserId()
```

**Важные нюансы из практики:**
- `UserTopic.totalStudySeconds` — тип `Integer` (не `int`), защита от null:
  `ut.getTotalStudySeconds() != null ? ut.getTotalStudySeconds() : 0`
- `SavedContent.topicId` хранится как `Long` (не через @ManyToOne)
- При создании сессии проверять наличие `UserTopic` — тема могла быть удалена
- `SavedRequest.topicId` — `@NotNull`, всегда обязателен при сохранении материала
- `SavedRequest.externalId` и `sourceUrl` — без `@NotBlank`; валидация происходит в сервисном слое в зависимости от типа
- `CUSTOM_NOTE`: `externalId` генерируется автоматически (UUID), дубли не проверяются
- `UserTopicResponse.totalStudyMinutes` = `totalStudySeconds / 60` (int-деление)
- `GET /api/topics` — реализован в `SearchController` (путь `/api/topics` под `@RequestMapping("/api")`), возвращает все темы БД
