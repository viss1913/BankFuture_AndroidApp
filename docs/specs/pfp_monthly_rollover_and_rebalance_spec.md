# Техническое задание (Backend): Автоматический ежемесячный сдвиг ПФП (Monthly Rollover) и полугодовая ребалансировка

## 1. Цель и бизнес-сценарий

1. **Ежемесячный автоматический сдвиг плана (без участия клиента)**
   - Клиента **не беспокоим** ежемесячными формами корректировки целей.
   - Раз в календарный месяц (при первом обращении клиента/агента к плану в новом месяце — *lazy rollover*, либо фоновым cron-заданием 1-го числа месяца) система автоматически продвигает план на 1 месяц вперёд:
     - текущий капитал по каждой накопительной/инвестиционной цели увеличивается на расчётную месячную доходность + плановое ежемесячное пополнение;
     - оставшийся срок цели уменьшается на `1` месяц;
     - стоимость цели (`target_amount` / `desired_monthly_income`) остаётся неизменной;
     - запускается существующий движок пересчёта по всем целям, обновляется `goals_summary` и сохраняется снапшот в историю.
2. **Полугодовая сверка и ребалансировка (раз в 6 месяцев, опционально)**
   - Когда с даты `last_rebalance_at` (или создания плана) прошло **≥ 6 месяцев**, клиент получает мягкое предложение проверить цели и провести ребалансировку портфеля.
   - Клиент может:
     - отредактировать одну или несколько целей (через существующее редактирование целей);
     - применить полугодовую ребалансировку (включая glide-path снижение риска для целей с оставшимся сроком ≤ 18 мес и актуализацию актуальных ставок/инструментов);
     - **отказаться / оставить всё как есть** — система фиксирует решение и не показывает баннер до следующего полугодового цикла (или откладывает на выбранный срок).

---

## 2. Финансовая математика

### 2.1. Ежемесячный сдвиг (Rollover) на `N` прошедших месяцев (`N >= 1`)
Для каждой активной цели клиента:
- Определяем месячную расчётную доходность:
  `r_month = (portfolio_yield_annual_percent / 100.0) / 12.0`
- Итеративно для `m = 1..N` (сложный процент):
  - **Накопительные / Инвестиции / Резерв / Пенсия / Пассивный доход / Наследство** (`goal_type_id` ∈ `{1, 2, 3, 4, 7, 11}`):
    ```
    yield_gain_m = capital * r_month
    capital = capital + yield_gain_m + monthly_replenishment
    ```
    - `initial_capital_new = round(capital)`
    - `term_months_new = max(1, term_months - N)` (если `term_months - N <= 0` — помечать цель флагом `status = "MATURED"` и не уводить срок в 0/минус).
    - `target_amount` и `desired_monthly_income` **не изменяются**.
  - **Рента** (`goal_type_id = 8`):
    - капитал обновляется по той же формуле (если есть пополнение/доходность), `term_months` для бессрочной ренты не уменьшается.
  - **Защита жизни / НСЖ** (`goal_type_id = 5`):
    - `initial_capital` остаётся `0`; `term_months_new = max(1, term_months - N)`; страховое покрытие и регулярный взнос сохраняются.
- После обновления параметров всех целей вызывается стандартный калькулятор плана (как в `POST /client/calculate` / `POST /my/plan/{goalId}/recalculate`), возвращающий пересчитанный `CalculationResponse` по всем целям и консолидированному портфелю.

### 2.2. Полугодовая ребалансировка (раз в 6 месяцев)
1. **Glide Path (защита капитала перед сроком цели)**:
   - Для целей с редактируемым риск-профилем (`goal_type_id` ∉ `{5, 7}`): если `term_months <= 18` и текущий `risk_profile != "CONSERVATIVE"`, формируется рекомендация перевести цель в `CONSERVATIVE`.
2. **Актуализация ставок и инструментов**:
   - Подтягиваются текущие справочные доходности и модельные портфели проекта.
3. **Расчёт перекоса долей (если переданы фактические остатки по инструментам/активам)**:
   - Вычисляется `drift_percent = actual_share - target_share`.
   - Приоритетная рекомендация — **ребалансировка новыми пополнениями** (без лишних продаж и НДФЛ), с указанием суммы доинвестирования по классам активов.

---

## 3. Изменения в базе данных

### 3.1. Поля в таблице `clients` (или `client_plans`)
| Поле | Тип | Описание |
|---|---|---|
| `last_rollover_month` | `VARCHAR(7)` NULL | Последний месяц (`YYYY-MM`), за который выполнен rollover. Гарантирует идемпотентность. |
| `last_rebalance_at` | `TIMESTAMP` NULL | *(уже существует)* Дата последней ребалансировки / подтверждения полугодовой сверки. |
| `rebalance_snoozed_until` | `DATE` NULL | Дата, до которой скрыт баннер полугодовой сверки (если клиент нажал «Позже»). |

### 3.2. Таблица истории `pfp_plan_snapshots`
```sql
CREATE TABLE pfp_plan_snapshots (
  id BIGSERIAL PRIMARY KEY,
  client_id INT NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
  snapshot_month VARCHAR(7) NOT NULL, -- 'YYYY-MM'
  trigger_type VARCHAR(32) NOT NULL,  -- 'first_run' | 'monthly_rollover' | 'manual_edit' | 'rebalance'
  total_capital NUMERIC(16,2),
  total_initial_capital NUMERIC(16,2),
  total_monthly_replenishment NUMERIC(16,2),
  yield_gain_delta NUMERIC(16,2) DEFAULT 0,
  replenishment_delta NUMERIC(16,2) DEFAULT 0,
  goals_summary_json JSONB NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX ux_pfp_rollover_client_month
  ON pfp_plan_snapshots (client_id, snapshot_month)
  WHERE trigger_type = 'monthly_rollover';
```
*Уникальный partial index гарантирует защиту от двойного начисления при параллельных запросах с нескольких устройств.*

---

## 4. API-контракты (OpenAPI)

### 4.1. Расширение `GET /my/plan` и `GET /pfp/clients/{clientId}/plans`
Добавить блок `lifecycle_status` в ответ:
```json
{
  "lifecycle_status": {
    "last_rollover_month": "2026-11",
    "rollover_applied_now": true,
    "rollover_months_processed": 1,
    "rollover_capital_delta": 52400.0,
    "last_rebalance_at": "2026-05-15T10:00:00Z",
    "months_since_rebalance": 6,
    "rebalance_due": true,
    "rebalance_snoozed_until": null
  }
}
```
> При включённом `auto_rollover=1` (по умолчанию для B2C ЛК): если `current_month > last_rollover_month`, бэкенд атомарно (под row-level lock `SELECT ... FOR UPDATE` на клиенте) выполняет rollover до возврата ответа и ставит `rollover_applied_now: true`.

### 4.2. `POST /my/plan/monthly-rollover` (и `POST /pfp/clients/{clientId}/monthly-rollover`)
Явный идемпотентный запуск ежемесячного сдвига (используется cron-задачей или мобильным клиентом).

**Request:**
```json
{
  "target_month": "2026-11",
  "mode": "projected"
}
```
- `target_month` (опционально, по умолчанию текущий месяц в TZ `Europe/Moscow`).
- `mode`: `"projected"` (по умолчанию, автосдвиг по формуле) | `"dry_run"` (только предпросмотр без сохранения).

**Response `200 OK`:**
```json
{
  "applied": true,
  "already_processed": false,
  "months_processed": 1,
  "target_month": "2026-11",
  "deltas": {
    "capital_total_delta": 52400.0,
    "yield_gain_delta": 12400.0,
    "replenishment_delta": 40000.0
  },
  "calculation": { "...полный CalculationResponse по всем целям..." }
}
```
Если за `target_month` rollover уже выполнялся — возвращается `200 OK` с `"applied": false, "already_processed": true` и текущим `calculation`.

### 4.3. `GET /my/plan/rebalance/preview` (и `GET /pfp/clients/{clientId}/rebalance/preview`)
Возвращает предпросмотр полугодовой ребалансировки без мутации БД.

**Response `200 OK`:**
```json
{
  "rebalance_due": true,
  "months_since_rebalance": 6,
  "recommendations": [
    {
      "goal_id": 102,
      "goal_name": "Квартира",
      "remaining_term_months": 14,
      "current_risk_profile": "BALANCED",
      "recommended_risk_profile": "CONSERVATIVE",
      "reason": "GLIDE_PATH_NEAR_HORIZON",
      "human_message": "До цели осталось меньше 1,5 лет — рекомендуем перевести цель в консервативный портфель"
    }
  ],
  "preview_calculation": { "...расчёт после применения рекомендаций..." }
}
```

### 4.4. `POST /my/plan/rebalance` (и `POST /pfp/clients/{clientId}/rebalance`)
Фиксирует решение клиента по полугодовой сверке.

**Request:**
```json
{
  "action": "apply",
  "apply_glide_path": true,
  "goal_overrides": [
    {
      "goal_id": 102,
      "target_amount": 5500000,
      "term_months": 48,
      "risk_profile": "CONSERVATIVE"
    }
  ]
}
```
Поддерживаемые значения `action`:
- `"apply"` — применить правки / glide-path, пересчитать весь план, обновить `last_rebalance_at = NOW()`, записать снапшот `trigger_type = 'rebalance'`.
- `"keep_as_is"` — клиент не хочет менять цели; обновить `last_rebalance_at = NOW()` без изменения параметров целей.
- `"snooze"` — отложить напоминание на 30 дней (`rebalance_snoozed_until = CURRENT_DATE + INTERVAL '30 days'`).

**Response `200 OK`:**
```json
{
  "status": "applied",
  "last_rebalance_at": "2026-11-23T18:30:00Z",
  "calculation": { "...обновлённый полный CalculationResponse..." }
}
```

---

## 5. Edge-cases и критерии приёмки

1. **Идемпотентность**: 10 параллельных запросов `GET /my/plan` или `POST /my/plan/monthly-rollover` в одном месяце срабатывают строго **1 раз** (row lock + unique index).
2. **Новый план**: при `POST /my/plan/first-run` или `POST /client/first-run` сразу выставляется `last_rollover_month = текущий YYYY-MM` и `last_rebalance_at = NOW()`, чтобы в день создания плана rollover и ребалансировка не запускались.
3. **Пропуск нескольких месяцев**: если клиент не заходил 3 месяца, `months_processed = 3`, формула применяется итеративно 3 раза (сложный процент), а `term_months` уменьшается на 3. Ограничение безопасности: максимум 12 месяцев за один автопроход.
4. **Завершение срока цели**: если `term_months <= N`, срок фиксируется на `1` (или цель переводится в статус `MATURED` и исключается из дальнейших списаний пополнений).
5. **Обратная совместимость**: структура `CalculationResponse` не ломается; мобильное приложение после выхода этих эндпоинтов просто переключает триггер с клиентского fallback (Вариант А) на серверный `lifecycle_status` + `POST /my/plan/rebalance`.
