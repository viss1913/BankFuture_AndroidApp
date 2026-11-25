package com.example

import com.example.data.repository.PfpDashboardParser
import com.example.ui.dashboard.components.buildTrajectoryPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PfpDashboardParserTest {

    @Test
    fun parseClientDashboardJson_extractsFullCalculationConsolidatedPortfolioTaxAndLifeRisks() {
        val raw = """
            {
              "client": {
                "id": 77,
                "first_name": "Алексей",
                "last_name": "Морозов",
                "email": "morozov@example.com",
                "phone": "+79990001122",
                "birth_date": "1990-05-12",
                "avg_monthly_income": 320000,
                "assets_total": 4500000,
                "liabilities_total": 1200000,
                "net_worth": 3300000,
                "has_plan": true,
                "risk_profile_result": {
                  "risk_profile": "BALANCED",
                  "risk_profile_extended": "BALANCED",
                  "final_score": 62,
                  "explanation": {
                    "title": "Сбалансированный профиль",
                    "summary": "Оптимальный баланс роста и умеренной волатильности.",
                    "recommendations": ["Держать 15-20% в ликвидном резерве"]
                  }
                },
                "assets": [
                  {"type": "DEPOSIT", "name": "Вклад в банке", "current_value": 1500000, "yield_percent": 14}
                ],
                "liabilities": [
                  {"type": "MORTGAGE", "name": "Ипотека", "balance": 1200000, "monthlyPayment": 38000, "rate": 11.5}
                ],
                "goals_summary": {
                  "summary": {
                    "goals_count": 4,
                    "total_capital": 24800000,
                    "total_state_benefit": 1245000,
                    "consolidated_portfolio": {
                      "total_initial_capital": 1500000,
                      "total_monthly_replenishment": 55000,
                      "assets_allocation": [
                        {"name": "ОФЗ и облигации", "share": 55, "amount": 825000, "yield": 15.2, "product_type": "BOND"},
                        {"name": "ПДС Баланс", "share": 45, "amount": 675000, "yield": 16.5, "product_type": "PDS"}
                      ],
                      "cash_flow_allocation": [
                        {"name": "ПДС Баланс", "share": 60, "amount": 33000, "yield": 16.5, "product_type": "PDS"},
                        {"name": "ИИС-3 Акции", "share": 40, "amount": 22000, "yield": 18.0, "product_type": "IIS"}
                      ]
                    },
                    "tax_benefits_summary": {
                      "pds_benefits": {"deduction_2026": 15600, "cofinancing_2026": 36000, "total_deductions": 180000, "total_cofinancing": 360000},
                      "iis_benefits": {"deduction_2026": 34320, "total_deductions": 420000},
                      "nsj_benefits": {"annual_premium": 85000, "deduction_2026": 11050, "total_deductions": 165750},
                      "children_benefits": {"deduction_2026": 1820, "total_deductions": 21840},
                      "totals": {"deduction_2026": 62790, "cofinancing_2026": 36000, "total_deductions": 787590, "total_cofinancing": 360000, "total_state_benefits": 1245000}
                    }
                  },
                  "goals": [
                    {
                      "goal_id": 1,
                      "goal_name": "Финансовый резерв",
                      "goal_type": "FIN_RESERVE",
                      "goal_type_id": 7,
                      "term_months": 12,
                      "summary": {"status": "OK", "initial_capital": 600000, "projected_capital_at_end": 690000, "accumulation_yield_percent": 15.0}
                    },
                    {
                      "goal_id": 2,
                      "goal_name": "Пассивный доход",
                      "goal_type": "PASSIVE_INCOME",
                      "goal_type_id": 2,
                      "term_months": 180,
                      "summary": {
                        "status": "OK",
                        "initial_capital": 500000,
                        "monthly_replenishment": 35000,
                        "desired_monthly_income": 150000,
                        "required_capital_at_end": 18500000,
                        "projected_capital_at_end": 18900000,
                        "payout_age_at_goal": 51,
                        "payout_yield_percent": 11.5,
                        "total_tax_benefit": 420000,
                        "total_cofinancing": 360000
                      },
                      "details": {
                        "portfolio_name": "Стратегия Рост ПДС + ИИС",
                        "monthly_schedule": [
                          {"date": "2026-12-01", "total_capital": 950000, "tax_deduction": 0, "cofinancing": 36000},
                          {"date": "2031-12-01", "total_capital": 5200000, "tax_deduction": 45000, "cofinancing": 36000},
                          {"date": "2041-12-01", "total_capital": 18900000, "tax_deduction": 52000, "cofinancing": 0}
                        ]
                      }
                    },
                    {
                      "goal_id": 3,
                      "goal_name": "Защита жизни и здоровья",
                      "goal_type": "LIFE",
                      "goal_type_id": 5,
                      "term_months": 180,
                      "summary": {
                        "status": "OK",
                        "target_coverage": 3500000,
                        "annual_premium": 85000,
                        "expected_cash_value": 1650000
                      },
                      "details": {
                        "program_name": "Накопительное страхование Family",
                        "company_name": "СК Будущее",
                        "risks": [
                          {"risk_name": "Уход из жизни (НС)", "limit_amount": 3500000},
                          {"risk_name": "Критическое заболевание", "limit_amount": 1750000}
                        ]
                      }
                    },
                    {
                      "goal_id": 4,
                      "goal_name": "Рентный доход",
                      "goal_type": "RENT",
                      "goal_type_id": 8,
                      "term_months": 120,
                      "summary": {
                        "status": "OK",
                        "initial_capital": 2000000,
                        "projected_monthly_income": 28500,
                        "payout_yield_percent": 17.1
                      },
                      "details": {
                        "portfolio_name": "Рентный портфель",
                        "instruments": [
                          {"name": "ЗПИФ Недвижимость", "share": 100, "amount": 2000000, "yield": 17.1}
                        ]
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val dashboard = PfpDashboardParser.parseClientDashboardJson(raw)
        assertNotNull(dashboard)
        dashboard!!
        assertEquals(77, dashboard.clientId)
        assertEquals("Морозов Алексей", dashboard.displayName)
        assertEquals(3300000.0, dashboard.netWorth ?: 0.0, 0.1)
        assertEquals("Сбалансированный профиль", dashboard.riskProfileResult?.explanation?.title)
        assertEquals(1, dashboard.assets.size)
        assertEquals(1, dashboard.liabilities.size)

        val calc = dashboard.calculation!!
        assertEquals(4, calc.goals.size)
        assertEquals(24800000.0, calc.summary?.totalCapital ?: 0.0, 0.1)
        assertEquals(1245000.0, calc.summary?.totalStateBenefit ?: 0.0, 0.1)
        assertEquals(2, calc.summary?.consolidatedPortfolio?.assetsAllocation?.size)
        assertEquals(2, calc.summary?.consolidatedPortfolio?.cashFlowAllocation?.size)
        assertEquals(360000.0, calc.summary?.taxBenefitsSummary?.pdsBenefits?.totalCofinancing ?: 0.0, 0.1)

        val lifeGoal = calc.goals[2]
        assertEquals("LIFE", lifeGoal.goalType)
        assertEquals(3500000.0, lifeGoal.summary?.targetCoverage ?: 0.0, 0.1)
        assertEquals("СК Будущее", lifeGoal.details?.companyName)
        assertEquals(2, lifeGoal.details?.risks?.size)

        val rentGoal = calc.goals[3]
        assertEquals(28500.0, rentGoal.summary?.projectedMonthlyIncome ?: 0.0, 0.1)
        assertEquals(1, rentGoal.details?.instruments?.size)

        val trajectory = buildTrajectoryPoints(calc.goals)
        assertTrue(trajectory.size >= 3)
        assertEquals("2026", trajectory.first().label)
        assertEquals("2041", trajectory.last().label)
        assertTrue(trajectory.last().totalCapital > trajectory.first().totalCapital)
    }

    @Test
    fun parseCalculationResponseJson_parsesSerializedStringGoalsSummary() {
        val rowRaw = """
            {
              "id": 301,
              "first_name": "Ольга",
              "last_name": "Белова",
              "goals_summary": "{\"summary\":{\"goals_count\":2,\"total_capital\":5400000},\"goals\":[{\"goal_name\":\"Резерв\",\"goal_type_id\":7,\"summary\":{\"projected_capital_at_end\":600000}},{\"goal_name\":\"Инвестиции\",\"goal_type_id\":3,\"summary\":{\"projected_capital_at_end\":4800000}}]}"
            }
        """.trimIndent()

        val row = PfpDashboardParser.parseClientRow(org.json.JSONObject(rowRaw))
        assertNotNull(row)
        row!!
        assertEquals(2, row.parsedSummaryGoalsCount)
        assertEquals(5400000.0, row.parsedSummaryTotalCapital ?: 0.0, 0.1)

        val calc = PfpDashboardParser.parseCalculationResponseJson(row.goalsSummary)
        assertNotNull(calc)
        assertEquals(2, calc!!.goals.size)
        assertEquals(5400000.0, calc.summary?.totalCapital ?: 0.0, 0.1)
    }

    @Test
    fun parseClientDashboardJson_extractsFinancialsPdsCofinancingAndRiskScores() {
        val raw = """
            {
              "client": {
                "id": 95,
                "first_name": "Дарья",
                "last_name": "Соколова",
                "has_plan": true,
                "risk_profile_result": {
                  "risk_profile": "BALANCED",
                  "risk_profile_extended": "MODERATELY_AGGRESSIVE",
                  "questionnaire_version_id": 1,
                  "questionnaire_version_code": "finam-risk-v1",
                  "base_score": 2.95,
                  "behavior_score": 2.125,
                  "behavior_coefficient": 1.025,
                  "final_score": 3.12,
                  "max_final_score_by_capacity": 2.6
                },
                "risk_profile_explanation": {
                  "version": "v2",
                  "title": "Пояснение по риск-профилю клиента",
                  "summary": "По итогам оценки определён умеренно-агрессивный профиль.",
                  "key_factors": [
                    "Базовая ёмкость риска: 2.95",
                    "Устойчивая реакция на просадку рынка"
                  ],
                  "recommendations": [
                    "Сохраняйте подушку безопасности на депозитах"
                  ],
                  "caution": "Пояснение носит информационный характер."
                },
                "goals_summary": {
                  "summary": {
                    "goals_count": 1,
                    "total_capital": 12450000
                  },
                  "goals": [
                    {
                      "goal_id": 10,
                      "goal_name": "Квартира у моря",
                      "goal_type": "INVESTMENT",
                      "goal_type_id": 3,
                      "term_months": 96,
                      "financials": {
                        "cost_initial": 8000000,
                        "cost_with_inflation": 12450000,
                        "inflation_annual_percent": 5.6,
                        "initial_capital": 1500000,
                        "capital_gap": 4200000,
                        "recommended_replenishment": 68500,
                        "monthly_replenishment_without_pds": 74000,
                        "portfolio_yield_annual_percent": 15.8
                      },
                      "pds_cofinancing": {
                        "cofinancing_next_year": 36000,
                        "total_cofinancing_nominal": 288000,
                        "total_cofinancing_with_investment": 495000,
                        "pds_yield_annual_percent": 14.5,
                        "new_capital_gap": 3705000
                      },
                      "summary": {
                        "status": "OK",
                        "projected_capital_at_end": 12450000
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val dashboard = PfpDashboardParser.parseClientDashboardJson(raw)
        assertNotNull(dashboard)
        dashboard!!

        val risk = dashboard.riskProfileResult!!
        assertEquals("BALANCED", risk.riskProfile)
        assertEquals("MODERATELY_AGGRESSIVE", risk.riskProfileExtended)
        assertEquals(1, risk.questionnaireVersionId)
        assertEquals("finam-risk-v1", risk.questionnaireVersionCode)
        assertEquals(2.95, risk.baseScore ?: 0.0, 0.001)
        assertEquals(2.125, risk.behaviorScore ?: 0.0, 0.001)
        assertEquals(1.025, risk.behaviorCoefficient ?: 0.0, 0.001)
        assertEquals(3.12, risk.finalScore ?: 0.0, 0.001)
        assertEquals(2.6, risk.maxFinalScoreByCapacity ?: 0.0, 0.001)

        val exp = risk.explanation!!
        assertEquals("Пояснение по риск-профилю клиента", exp.title)
        assertEquals(2, exp.keyFactors.size)
        assertEquals("Пояснение носит информационный характер.", exp.caution)

        val goal = dashboard.calculation!!.goals.single()
        val fin = goal.financials!!
        assertEquals(12450000.0, fin.costWithInflation ?: 0.0, 0.1)
        assertEquals(4200000.0, fin.capitalGap ?: 0.0, 0.1)
        assertEquals(68500.0, fin.recommendedReplenishment ?: 0.0, 0.1)
        assertEquals(74000.0, fin.monthlyReplenishmentWithoutPds ?: 0.0, 0.1)
        assertEquals(15.8, fin.portfolioYieldAnnualPercent ?: 0.0, 0.01)

        val pds = goal.pdsCofinancing!!
        assertEquals(36000.0, pds.cofinancingNextYear ?: 0.0, 0.1)
        assertEquals(495000.0, pds.totalCofinancingWithInvestment ?: 0.0, 0.1)
        assertEquals(3705000.0, pds.newCapitalGap ?: 0.0, 0.1)
    }

    @Test
    fun parseClientDashboardJson_parsesNestedDetailsPortfolioAndRootConsolidatedPortfolio() {
        val raw = """
            {
              "client": {
                "id": 108,
                "first_name": "Ирина",
                "last_name": "Крылова",
                "goals_summary": {
                  "consolidated_portfolio": {
                    "total_initial_capital": 0,
                    "total_monthly_replenishment": 42000,
                    "cash_flow_allocation": [
                      {"name": "ОФЗ", "share": 0.6, "amount": 25200, "yield": 15.0},
                      {"name": "ПДС", "share": 0.4, "amount": 16800, "yield": 16.5}
                    ]
                  },
                  "goals": [
                    {
                      "goal_id": 11,
                      "goal_name": "Защита семьи",
                      "goal_type": "LIFE",
                      "goal_type_id": 5,
                      "term_months": 120,
                      "nsj_calculation": {
                        "success": true,
                        "total_premium": 120000,
                        "total_limit": 4500000,
                        "term_years": 10
                      },
                      "details": {
                        "target_capital_required": 4500000,
                        "portfolio": {
                          "id": 31,
                          "name": "НСЖ Защитный Премиум",
                          "instruments": [
                            {"name": "Полис НСЖ Премиум", "share": 100, "yield": 10.5}
                          ]
                        }
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val dashboard = PfpDashboardParser.parseClientDashboardJson(raw)
        assertNotNull(dashboard)
        val calc = dashboard!!.calculation!!
        assertEquals(4500000.0, calc.summary?.totalCapital ?: 0.0, 0.1)
        assertEquals(2, calc.summary?.consolidatedPortfolio?.cashFlowAllocation?.size)

        val goal = calc.goals.single()
        assertEquals("НСЖ Защитный Премиум", goal.details?.portfolioName)
        assertEquals(1, goal.details?.instruments?.size)
        assertEquals("Полис НСЖ Премиум", goal.details?.instruments?.first()?.name)
        assertEquals(4500000.0, goal.details?.targetCapitalRequired ?: 0.0, 0.1)
    }

    @Test
    fun pensionAndPassiveIncome_neverTreatMonthlyTargetAmountFutureAsCapital() {
        val raw = """
            {
              "client": {
                "id": 695,
                "first_name": "Алексей",
                "last_name": "Смирнов",
                "goals_summary": {
                  "goals": [
                    {
                      "goal_id": 1,
                      "goal_name": "Достойная пенсия",
                      "goal_type": "PENSION",
                      "goal_type_id": 1,
                      "term_months": 228,
                      "summary": {
                        "status": "OK",
                        "target_amount_initial": 120000,
                        "target_amount_future": 252822,
                        "state_pension_monthly_today": 54797,
                        "inflation_rate": 4.0,
                        "payout_yield_percent": 10.0,
                        "monthly_replenishment": 11357,
                        "total_tax_benefit": 995758
                      }
                    },
                    {
                      "goal_id": 2,
                      "goal_name": "Пассивный доход в будущем",
                      "goal_type": "PASSIVE_INCOME",
                      "goal_type_id": 2,
                      "term_months": 144,
                      "summary": {
                        "status": "OK",
                        "target_amount_initial": 80000,
                        "target_amount_future": 128083,
                        "monthly_replenishment": 21241,
                        "inflation_rate": 4.0,
                        "payout_yield_percent": 10.0
                      },
                      "passive_income_calculation": {
                        "desired_monthly_income_initial": 80000,
                        "desired_monthly_income_with_inflation": 128083,
                        "required_capital": 15369909,
                        "yield_percent": 10.0
                      },
                      "financials": {
                        "cost_initial": 15369909,
                        "cost_with_inflation": 15369909
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val dashboard = PfpDashboardParser.parseClientDashboardJson(raw)
        assertNotNull(dashboard)
        val goals = dashboard!!.calculation!!.goals
        assertEquals(2, goals.size)

        val pension = goals[0]
        val pensionCapital = com.example.ui.dashboard.PortfolioAnalytics.effectiveTargetOrProjectedCapital(pension)
        val pensionFutureMonthly = com.example.ui.dashboard.PortfolioAnalytics.effectiveDesiredMonthlyIncomeFuture(pension)
        assertEquals(252822.0, pensionFutureMonthly ?: 0.0, 1.0)
        // Required capital for ~137,373 RUB/mo gap at 10% payout yield is ~16.48M RUB (never 252,822!)
        assertTrue("Expected pension capital ~16.5M, got $pensionCapital", pensionCapital in 16_400_000.0..16_600_000.0)

        val passive = goals[1]
        val passiveCapital = com.example.ui.dashboard.PortfolioAnalytics.effectiveTargetOrProjectedCapital(passive)
        val passiveToday = com.example.ui.dashboard.PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(passive)
        val passiveFuture = com.example.ui.dashboard.PortfolioAnalytics.effectiveDesiredMonthlyIncomeFuture(passive)
        assertEquals(15_369_909.0, passiveCapital, 1.0)
        assertEquals(80_000.0, passiveToday ?: 0.0, 1.0)
        assertEquals(128_083.0, passiveFuture ?: 0.0, 1.0)
    }
}


