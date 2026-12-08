Распределённое веб-приложение онлайн-магазина с фронтом на шаблонизаторе Thymeleaf.
Задание по курсу Яндекс.Практикум "Middle Java разработчик"

Сборка проекта (с поднятой БД для прогона интеграционных тестов) :
```bash
mvn clean package
```

Запуск без контейнера :
```bash
java -jar market-app/target/my-market-app-0.0.1.jar --server.port=8080
```

Запуск системы целиком в контейнере :
```bash
docker compose --env-file env/.env up -d --build 
```
Вместо env/.env подкладываем путь до своего файла с настройками запуска приложения вида:
`DB_HOST=host.docker.internal
DB_PORT=5433
DB_USER=practicum_user
DB_PASSWORD=mysecretpassword
POSTGRES_USER=practicum_user
POSTGRES_PASSWORD=mysecretpassword
POSTGRES_DB=postgres
CATALOG_CSV='C:\Users\Home\catalog.csv'`
Загрузка csv из каталога в кластере не работает, т.к. из контейнера нет доступа в локальную файловую систему.
Можно подкладывать в контейнер.

Запуск БД из корня проекта:
```bash
docker run --name yp-database --rm --env-file env/.env -v postgres_data:/var/lib/postgresql/data -p 5433:5432 postgres:16
```

Запуск Redis из корня проекта:
```bash
docker run --name yp-redis --rm -v redis_data:/var/lib/redis/data -p 6379:6379 redis:7 redis-server
```
Вместо env/.env подкладываем путь до своего файла с настройками БД вида:
`POSTGRES_USER=user
POSTGRES_PASSWORD=password'`
Накат БД выполняется автоматически при сборке проекта. Тестовая БД накатывается при прогоне интеграционных тестов.
 
Для отработки успешного сценария в БД нужно создать тестовый аккаунт c балансом:
```sql
INSERT INTO payments.accounts
(id, user_id, balance)
VALUES(nextval('payments.accounts_id_seq'::regclass), 1, 1000);
```

06/11/2026 была изменена миграция 1.0.1, если у вас установлена более ранняя версия, то перед установкой приложения нужно выполнить следующий скрипт отката старой миграции:
```sql
BEGIN;

SET search_path TO market;

ALTER TABLE cart_items DROP CONSTRAINT IF EXISTS chk_cart_items_count_positive;
DELETE FROM flyway_schema_history WHERE installed_rank = 2;

SET search_path TO markettest;

ALTER TABLE cart_items DROP CONSTRAINT IF EXISTS chk_cart_items_count_positive;
DELETE FROM flyway_schema_history WHERE installed_rank = 2;

COMMIT;
```