## 📌 О репозитории
Данный репозиторий предназначен для сдачи домашних заданий в рамках модуля Программирование на языке Java

## 👤 Студент
- **ФИО:** Блохин Владислав Романович
- **Группа:** М26-535 (1 курс)
- **Номер зачетной книжки:** М265632

### 🔄 Процесс сдачи заданий
- Каждое домашнее задание разрабатывается в отдельной ветке (/hw**-_`).
- Сдача и проверка осуществляются через **(PR / MR)** в ветку `main`, просьба ревьюеру оставлять комментарии или жать апрув 🙃

---

## 📂 Список выполненных заданий
| 1 | **Консольный калькулятор** | Интерактивный калькулятор с поддержкой непрерывных вычислений, операций `+`, `-`, `*`, `/`, сброса (`C`) и завершения (`S`). | PR #2 (`hw01-calculator`) | ✅ Принято |
| 2 | **Сервис Яндекс Погоды** | Клиент на базе `HttpClient` к API Яндекс Погоды v2 (`forecast?lat=...&lon=...&limit=...`), вывод полного JSON, температуры `fact.temp` и средней дневной температуры за период. | `feature/hw02-weather` | ⏳ На проверке |
| 3 | **Итоговый проект: Сервис коротких ссылок (URL Shortener)** | Сервис сокращения URL с UUID-идентификацией, лимитами переходов, автоматической очисткой по TTL, переходом в браузер, конфигурацией и набором unit/интеграционных тестов. | Модуль [:url-shortener](url-shortener/README.md) (`feature/final-url-shortener`) | Выполнено |
| 4 | **Итоговый проект ПООП: Система управления личными финансами** | Учет доходов и расходов, управление бюджетами категорий, оповещения о перерасходе и 80% лимита, сохранение в JSON, экспорт/импорт CSV. | Модуль [:personal-finance](personal-finance/README.md) (`feature/oop-personal-finance`) | Выполнено |

---

## 🐳 Docker и CI/CD (GitHub Actions)
В репозитории настроен полный конвейер CI/CD (`.github/workflows/ci-cd.yml`):
1. **Безопасность (Shift Left)**: параллельные проверки `security-sast` (Semgrep), `security-sca` (Trivy FS), `security-secrets` (Gitleaks) и `security-dockerfile` (Hadolint).
2. **Тестирование (`test`)**: прогон unit-, интеграционных и HTTP-тестов Gradle с сохранением отчётов в артефакты.
3. **Проверка образа и E2E (`docker-verify`)**: локальная сборка multi-stage образа, сканирование уязвимостей Trivy Image и сквозной E2E-сценарий (`scripts/e2e-test.sh`) против запущенного контейнера.
4. **Публикация (`publish`)**: загрузка образа в GitHub Container Registry (GHCR) с тегами `sha-<short>` и `latest` (на ветке `main` или при ручном запуске).
5. **Деплой через Ansible (`deploy`)**: идемпотентное развёртывание контейнера на удалённом Linux-сервере по SSH (`ansible/deploy.yml`), проверка повторного запуска (`changed=0`) и контрольный HTTP-запрос `/health`.

### Запуск опубликованного Docker-образа
```bash
docker pull ghcr.io/vblokhinn/mephi-java-homework/personal-finance:latest
docker run -d --name personal-finance -p 8080:8080 ghcr.io/vblokhinn/mephi-java-homework/personal-finance:latest
curl http://127.0.0.1:8080/health
```

### Деплой через Ansible
Шаблон инвентаря находится в [`ansible/inventory.example.ini`](ansible/inventory.example.ini). Для работы `deploy` job в GitHub Actions Secrets должны быть заданы:
- `SERVER_HOST` - IP-адрес или домен удалённого сервера;
- `SERVER_PORT` - SSH-порт;
- `SERVER_USER` - имя пользователя для подключения по SSH;
- `SERVER_SSH_KEY` - приватный SSH-ключ;
- `APP_PORT` (опционально) - внешний HTTP-порт сервиса (по умолчанию `8080`).

