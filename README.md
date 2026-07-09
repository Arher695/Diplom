# 📁 StorageCloud4 — Облачное хранилище файлов


## 🧹 Обработка ошибок

### Кастомные исключения

| Исключение | HTTP статус | Описание |
|------------|-------------|----------|
| `StorageException` | - | Базовое исключение для всех ошибок хранилища |
| `FileNotFoundException` | 404 NOT FOUND | Запрашиваемый файл не найден |
| `FileStorageException` | 500 INTERNAL SERVER ERROR | Ошибка работы с файловой системой |
| `FileAccessDeniedException` | 401 UNAUTHORIZED | Невалидный или истёкший токен |
| `TransactionException` | 500 INTERNAL SERVER ERROR | Ошибка атомарной операции (БД + Файл) |

**Расположение:** `src/main/java/com/example/storagecloud4/exception/`

**Глобальный обработчик:** `GlobalExceptionHandler.java`

**Пример использования:**
```java
// В FileService.java - файл не найден
FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
    .orElseThrow(() -> new FileNotFoundException("File not found"));

// В FileService.java - ошибка файловой системы
} catch (IOException e) {
    throw new FileStorageException("Error deleting file", e);
}

// В FileController.java - невалидный токен
return authService.getUserByToken(cleanToken)
    .orElseThrow(() -> new FileAccessDeniedException("Unauthorized"));
```

### Транзакционная целостность

**Методы с @Transactional:**
- `uploadFile()` - БД + Файл
- `deleteFile()` - Файл + БД
- `renameFile()` - Файл + БД

**Защита:**
- Проверка существования файла перед операцией
- Уникальный ID транзакции для логирования
- `rollbackFor = Exception.class` для полного отката
---

## 🔒 Атомарность и целостность данных

### Решение

**1. Использование транзакций Spring**
```java
@Transactional(rollbackFor = {Exception.class})
public void deleteFile(User user, String filename) {
    // Вся операция атомарна
    // Если падает - откатывается и БД, и операции
}
```

**2. Проверка состояния перед операциями**
```java
// Проверяем существование файла перед удалением
if (!Files.exists(filePath)) {
    // Удаляем запись из БД, так как файл уже отсутствует
    fileRepository.delete(fileEntity);
    return;
}
```

**3. Использование транзакционных идентификаторов**
Каждая операция получает уникальный ID для отслеживания:
```java
String transactionId = TransactionHelper.generateTransactionId();
AppLogger.info("Transaction {}: Deleting file...", transactionId);
```

**4. Файловая утилита для безопасных операций**
`TransactionHelper.java` - утилита для проверок и логирования.

### Файлы:
- `TransactionHelper.java` - утилита для атомарных операций
- `TransactionException.java` - исключение для транзакционных ошибок
- `FileService.java` - все методы с DB+FS операциями обернуты в `@Transactional`

---

### Защита от NPE
Добавлена защита от потенциальных NullPointerException:

**Файлы:**
- `AuthService.java` - проверка `user == null` перед использованием методов
- `FileService.java` - проверка null для `originalFilename` и пустых строк в `getExtension()`
- `FileController.java` - проверка `token == null || token.isEmpty()`
- `AuthController.java` - проверка `request == null` в методе login
- `GlobalExceptionHandler.java` - null-check для сообщений исключений

**Примеры:**
```java
// AuthService.java
User user = authToken.getUser();
if (user == null) {
    AppLogger.warn("AuthService: user not found in auth token");
    return Optional.empty();
}

// FileService.java
private String getExtension(String filename) {
    if (filename == null || filename.isEmpty() || filename.lastIndexOf(".") == -1) {
        return "";
    }
    return filename.substring(filename.lastIndexOf(".") + 1);
}

// FileController.java
if (token == null || token.isEmpty()) {
    AppLogger.warn("Unauthorized: token is null or empty");
    throw new FileAccessDeniedException("Unauthorized");
}
```

**Тесты:**
- `FileControllerTest` — 8 тестов ✅
- `AuthServiceTest` — 8 тестов ✅
- `FileServiceTest` — 12 тестов ✅
- `Exception tests` — 13 тестов для кастомных исключений ✅
- `IntegrationTests` - 1 тест (требует Docker)
- `StorageCloud4ApplicationTests` - 1 тест (требует Docker)

**Статус:**
- ✅ Все юнит-тесты (41 тест) проходят успешно
- ⚠️ Интеграционные тесты требуют Docker environment

---

## 📊 Архитектура приложения

```mermaid
graph TB
    subgraph "Frontend Layer (Vue.js + TypeScript)"
        FE[Vue.js SPA]
        Router[Vue Router]
        Store[Vuex Store]
        Logger[Frontend Logger]
    end

    subgraph "Network Layer"
        HTTP[HTTP/HTTPS]
        JWT[Token Authentication]
    end

    subgraph "Backend Layer (Spring Boot 3.2.4)"
        API[REST API Controller]
        Auth[AuthService]
        File[FileService]
        Sec[Security Filter Chain]
    end

    subgraph "Persistence Layer"
        JPA[JPA / Hibernate]
        Repo[Repositories]
    end

    subgraph "Data Storage"
        DB[(PostgreSQL 15)]
        FS[(File System)]
    end

    FE -->|/cloud| HTTP
    HTTP --> API
    API --> Auth
    API --> File
    API --> Sec
    Auth --> JPA
    File --> JPA
    JPA --> Repo
    Repo --> DB
    File --> FS

    FE -->|LocalStorage| Logger
    API -->|SLF4J| Logger
    Auth -->|SLF4J| Logger

    style DB fill:#336791,stroke:#333,stroke-width:2px
    style FS fill:#8B4513,stroke:#333,stroke-width:2px
    style FE fill:#4FC08D,stroke:#333,stroke-width:2px
    style API fill:#6DB33F,stroke:#333,stroke-width:2px
```

---

## 🗃️ Структура базы данных

### Таблица `users`
Хранение пользователей системы.

| Поле | Тип | Ограничение | Описание |
|------|-----|-------------|----------|
| `id` | BIGSERIAL | PRIMARY KEY | Уникальный идентификатор |
| `login` | VARCHAR(255) | UNIQUE, NOT NULL | Логин пользователя |
| `password_hash` | VARCHAR(255) | NOT NULL | BCrypt хэш пароля |
| `role` | VARCHAR(50) | NOT NULL | Роль (ADMIN / USER) |

**Данные по умолчанию:**
- `admin` / `admin123` (ADMIN)
- `user` / `user123` (USER)

---

### Таблица `auth_tokens`
Управление сессиями пользователей через UUID токены.

| Поле | Тип | Ограничение | Описание |
|------|-----|-------------|----------|
| `id` | BIGSERIAL | PRIMARY KEY | Уникальный идентификатор |
| `user_id` | BIGINT | FK, NOT NULL | Ссылка на пользователя |
| `token` | VARCHAR(255) | UNIQUE, NOT NULL | UUID токен (без префикса Bearer) |
| `created_at` | TIMESTAMP | NOT NULL | Дата создания |
| `expires_at` | TIMESTAMP | NOT NULL | Срок действия (1 час) |

**Особенности:**
- Токены хранятся в БД (не JWT)
- Срок действия: 1 час
- Привязаны к конкретному пользователю

---

### Таблица `file_entities`
Метаданные файлов пользователей.

| Поле | Тип | Ограничение | Описание |
|------|-----|-------------|----------|
| `id` | BIGSERIAL | PRIMARY KEY | Уникальный идентификатор |
| `user_id` | BIGINT | FK, NOT NULL | Ссылка на владельца файла |
| `filename` | VARCHAR(255) | UNIQUE, NOT NULL | Уникальное имя файла (UUID) |
| `original_filename` | VARCHAR(255) | NOT NULL | Оригинальное имя файла |
| `file_path` | VARCHAR(500) | NOT NULL | Полный путь к файлу на диске |
| `size` | BIGINT | NOT NULL | Размер файла в байтах |
| `uploaded_at` | TIMESTAMP | NOT NULL | Дата загрузки |

**Структура хранения файлов:**
```
{upload-dir}/{user_id}/{uuid_filename}
Например: uploads/1/a1b2c3d4-e5f6-7890-abcd-ef1234567890.pdf
```

---

## 📂 Где хранятся данные?

### Конфигурация (настройки)
**Файл:** `src/main/resources/application.yml`

**Ключевые настройки:**
```yaml
server:
  port: 8082
  context-path: /cloud

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/storagecloud
    username: postgres
    password: postgres

  storage:
    upload-dir: C:/Users/vsk/IdeaProjects/StorageCloud4/uploads
```

**Переменные окружения:**
- `VUE_APP_BASE_URL` — URL бэкенда (для фронтенда)
- `VUE_APP_LOG_LEVEL` — уровень логирования (DEBUG/INFO/WARN/ERROR)

---

### Большие файлы
**Хранение:** Файловая система (не в БД!)

**Структура:**
```
C:/Users/vsk/IdeaProjects/StorageCloud4/uploads/
├── 1/                      # user_id = 1 (admin)
│   ├── a1b2c3d4.pdf
│   └── e5f6g7h8.jpg
└── 2/                      # user_id = 2 (user)
    └── i9j0k1l2.txt
```

**Почему не в БД?**
- Базы данных не оптимизированы для хранения больших бинарных объектов
- Файловая система быстрее отдаёт статические файлы
- Проще делать резервные копии отдельно

---

---

## 🧩 Технологический стек

### Backend
| Технология | Версия | Назначение |
|------------|--------|------------|
| **Spring Boot** | 3.2.4 | Основной фреймворк |
| **Spring Security** | 6.2.3 | Аутентификация и авторизация |
| **Spring Data JPA** | 3.2.4 | Работа с БД |
| **PostgreSQL** | 15 | База данных |
| **Hibernate** | 6.4.4 | ORM |
| **SLF4J + Logback** | 2.0.12 | Логирование |
| **Maven** | 3.8+ | Сборка проекта |
| **Swagger/OpenAPI** | 2.5.0 | Документация API |
| **BCrypt** | - | Хэширование паролей |

### Frontend
| Технология | Версия | Назначение |
|------------|--------|------------|
| **Vue.js** | 3.x | Основной фреймворк |
| **TypeScript** | 5.3+ | Типизированный JavaScript |
| **Vuex** | - | Управление состоянием |
| **Vue Router** | - | Маршрутизация |
| **Axios** | - | HTTP-клиент |
| **browser-cookies** | - | Управление cookie |
| **LocalStorage** | - | Локальное хранение логов |

---

## 🔌 API Endpoints

### Авторизация
```
POST /cloud/login           — Вход (без токена)
POST /cloud/logout          — Выход (с токеном)
```

**Ошибки:**
- `401 Unauthorized` — невалидный или истёкший токен

### Управление файлами
```
POST   /cloud/file          — Загрузка файла
GET    /cloud/file          — Скачивание файла
DELETE /cloud/file          — Удаление файла
PUT    /cloud/file          — Переименование файла
GET    /cloud/list          — Список файлов
```

**Ошибки:**
- `401 Unauthorized` — невалидный токен
- `404 Not Found` — файл не найден
- `500 Internal Server Error` — ошибка работы с файловой системой

**Формат токена:****
- Backend возвращает: `{"auth-token": "uuid-string"}`
- Frontend отправляет: `auth-token: Bearer uuid-string`

---

## 🚀 Запуск проекта

### Бэкенд (Spring Boot)
```bash
cd StorageCloud4

# Запуск через Maven
mvn spring-boot:run

# Сборка JAR
mvn clean package
java -jar target/storagecloud4-0.0.1-SNAPSHOT.jar
```

**Порт:** 8082  
**Контекст:** `/cloud`  
**Swagger UI:** http://localhost:8082/cloud/swagger-ui.html

---

### Фронтенд (Vue.js)
```bash
cd diploma/netology-diplom-frontend

# Установка зависимостей
npm install

# Создание .env файла
echo "VUE_APP_BASE_URL=http://localhost:8082/cloud" > .env
echo "VUE_APP_LOG_LEVEL=DEBUG" >> .env

# Запуск
npm run serve
```

**Порт:** 8081 (или 8082, если 8081 занят)  
**Логи:** LocalStorage (ключ: `app-logs`)

---

## 📝 Логирование

### Backend (SLF4J)
```java
AppLogger.debug("Debug message");
AppLogger.info("Info message");
AppLogger.warn("Warning message");
AppLogger.error("Error message");
AppLogger.infoWithMetadata("Message", Map.of("key", "value"));
```

**Уровни:** DEBUG, INFO, WARN, ERROR  
**Формат:** `[timestamp] [class.method] message`

### Frontend (LocalStorage)
```typescript
Logger.debug("Debug message");
Logger.info("Info message");
Logger.warn("Warning message");
Logger.error("Error message");
```

**Уровни:** DEBUG, INFO, WARN, ERROR  
**Хранение:** LocalStorage (ключ: `app-logs`, максимум 100 записей)  
**Экспорт:** `LoggerUtils.exportLogs('logs.json')`

---

## 🔐 Безопасность

- **Пароли:** BCrypt хэширование
- **Сессии:** UUID токены (1 час)
- **Авторизация:** Заголовок `auth-token: Bearer {token}`
- **CORS:** Настроен для `http://localhost:8081`
- **CSRF:** Отключён (REST API)

### Защита от NPE

| Файл | Проблема | Решение |
|------|----------|----------|
| `AuthService.java` | `user` может быть null при загрузке из БД | Проверка `if (user == null)` перед использованием |
| `FileService.java` | `originalFilename` может быть null | Проверка `filename.isEmpty()` в `getExtension()` |
| `FileController.java` | `token` может быть null/пустой | Проверка `if (token == null || token.isEmpty())` |
| `AuthController.java` | `request` может быть null | Проверка `if (request == null)` |
| `GlobalExceptionHandler.java` | `ex.getMessage()` может быть null | Дефолтные сообщения при null |

**Транзакции:**
- Все методы с операциями в БД+Файл обернуты в `@Transactional`
- Проверка существования файлов перед операциями
- Уникальные ID транзакций для логирования

**Глобальный обработчик:** `GlobalExceptionHandler.java` - автоматически возвращает правильные HTTP статусы.

---

## 👥 Роли пользователей

| Роль | Права |
|------|-------|
| **ADMIN** | Все права (загрузка, просмотр, удаление, переименование любых файлов) |
| **USER** | Просмотр и управление своими файлами |

---

## 📈 Масштабируемость

**Текущая архитектура поддерживает:**
- ✅ Горизонтальное масштабирование бэкенда ( Stateless API )
- ✅ Отдельное хранение файлов (можно перенести на NFS/S3)
- ✅ Кэширование токенов (Redis)
- ✅ Балансировка нагрузки (Nginx/HAProxy)




