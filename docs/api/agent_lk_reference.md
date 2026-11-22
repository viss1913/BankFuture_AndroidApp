# Agent LK API — Справочник проекта

Полная спецификация OpenAPI 3.0.0 сохранена в рабочей области:
`public/assets/aistudio/Paste_November_21__2026_-_10_28AM_56c66cdc`

## Базовые параметры
- **API:** `Agent LK API (Личный кабинет агента)` v1.0.0
- **Servers (из спеки):** `/api` *(требуется уточнение реального домена/хоста сервера)*
- **Авторизация:** `Authorization: Bearer <JWT>` (`bearerAuth`)
- **Контекст проекта (опционально для `/client/calculate` и регистрации):** заголовок `x-project-key` / поле `project_key`

## Разделы эндпоинтов
1. **Регистрация и профиль агента:** `/auth/login`, `/auth/register-agent`, `/auth/verify-agent-registration`, `/auth/register-family-office`, `/auth/verify-family-office-registration`, `/auth/parse-partner-agent`, `/auth/me`, `/auth/agent-invite/preview`, `/auth/activate-agent-invite`, `/pfp/agents/me/partner-id-wizard`, `/pfp/agents/me/subagents`, `/pfp/agents/me/subagents/dashboard`, `/pfp/agents/me/invite-link`, `/pfp/agents/me/subagent-invite/send-email`, `/pfp/agents/me/family-office-invite`
2. **Продукты и портфели:** `/pfp/products`, `/pfp/products/{id}`, `/pfp/products/{id}/clone`, `/pfp/product-types`, `/pfp/portfolios`, `/pfp/portfolios/{id}`, `/pfp/portfolios/{id}/clone`, `/pfp/portfolios/classes`
3. **Resolut (AV Inform):** `/pfp/resolut/products`, `/pfp/resolut/quote`, `/pfp/resolut/client`, `/pfp/resolut/portfolio`, `/pfp/resolut/link`
4. **Настройки проекта:** `/pfp/settings`, `/pfp/settings/{key}`
5. **Расчёт ПФП и налоги:** `/client/calculate`, `/client/tax-planning/calculate`
6. **Клиенты B2C, CRM, NDA, PDF-отчёт:** `/pfp/clients`, `/pfp/clients/{clientId}/plans`, `/pfp/clients/{clientId}/plans/{planId}/take-over`, `/pfp/clients/nda/send`, `/pfp/clients/{clientId}/nda/send`, `/pfp/clients/{clientId}/life-insurance/send-email`, `/pfp/clients/{clientId}/broker-account/send-email`, `/pfp/reports/{clientId}/pdf/send-email`, `/pfp/crm/briefing`, `/pfp/crm/dashboard`, `/pfp/crm/status`
7. **Риск-профиль:** `/my/risk-profile/questionnaire`, `/my/risk-profile/questionnaire-v2`, `/my/risk-profile/answers`
8. **AI CRM (SSE-стриминг):** `/pfp/ai/assistants`, `/pfp/ai/history/{assistant_id}`, `/pfp/ai/chat`, `/pfp/ai/chat/stream`, `/pfp/ai/plan-assistant/chat`, `/pfp/ai/agent-client/chat/stream`, `/pfp/ai/agent-client/history/{client_id}`
9. **AI B2C (настройки site и chat_AI):** `/pfp/ai-b2c/brain-contexts`, `/pfp/ai-b2c/stages`, `/pfp/ai-b2c-chat/brain-contexts`, `/pfp/ai-b2c-chat/stages`, `/pfp/ai-b2c/settings`
10. **Конструктор ИИ (боты, CJM, рассылка):** `/pfp/constructor/bot`, `/pfp/constructor/bots`, `/pfp/constructor/clients`, `/pfp/constructor/messages/{clientId}`, `/pfp/constructor/send-message`, `/pfp/constructor/broadcast`, `/pfp/constructor/commands`, `/pfp/constructor/brain-contexts`
11. **Новости и Comon:** `/pfp/news/feed`, `/pfp/news/{id}/read`, `/pfp/news/sync`, `/pfp/comon/...`, `/pfp/agent/comon-strategies/...`

## Внешние $ref-схемы, упомянутые в спеке
- `openapi/OPENAPI_SPEC.yaml` (`Product`, `ProductCreate`, `Portfolio`, `PortfolioUpdate`, `SystemSetting`, `ClientPlan`)
- `openapi/pfp-api.yaml` (`CalculationRequest`, `CalculationResponse`, `TaxPlanningRequest`, `TaxPlanningResponse`)
- `openapi/pfpB2C.yaml` (`RiskQuestionnaire`)
- `docs/api/aiB2c.yaml` (`AiB2cBrainContextCreate`, `AiB2cStageCreate`, `AiB2cSettings`)
- `openapi/getReport.yaml`, `openapi/PDFsettings.yaml`, `docs/api/pfp_resolut.yaml`
