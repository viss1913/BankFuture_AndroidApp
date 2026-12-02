package com.example.data.repository

import com.example.data.model.AgentClientRow
import com.example.data.model.AgentClientsListResponse
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientBalanceItemDto
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.ClientRawGoalDto
import com.example.data.model.ConsolidatedPortfolioDto
import com.example.data.model.FirstRunResponse
import com.example.data.model.GoalCalculationDetails
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.data.model.InsuranceMatrixRiskLine
import com.example.data.model.InsuranceRiskLine
import com.example.data.model.MonthlySchedulePoint
import com.example.data.model.NsjCalculationDetails
import com.example.data.model.NsjTaxBenefitDto
import com.example.data.model.PaginationMeta
import com.example.data.model.PassiveIncomeDetails
import com.example.data.model.PdsBenefitDto
import com.example.data.model.PdsCofinancingDto
import com.example.data.model.PortfolioInstrumentLine
import com.example.data.model.RiskProfileExplanationDto
import com.example.data.model.RiskProfileResultDto
import com.example.data.model.SimpleTaxBenefitDto
import com.example.data.model.TaxBenefitTotals
import com.example.data.model.TaxBenefitsSummary
import com.example.data.model.YearlyBreakdownLine
import org.json.JSONArray
import org.json.JSONObject

object PfpDashboardParser {

    fun parseClientsListJson(raw: String): AgentClientsListResponse {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return AgentClientsListResponse()

        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            val rows = buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { parseClientRow(it) }?.let(::add)
                }
            }
            return AgentClientsListResponse(data = rows)
        }

        if (!trimmed.startsWith("{")) return AgentClientsListResponse()

        val root = JSONObject(trimmed)
        val dataArray = root.optJSONArray("data")
            ?: root.optJSONArray("clients")
            ?: root.optJSONArray("items")

        val rows = buildList {
            if (dataArray != null) {
                for (i in 0 until dataArray.length()) {
                    dataArray.optJSONObject(i)?.let { parseClientRow(it) }?.let(::add)
                }
            } else if (root.has("id")) {
                parseClientRow(root)?.let(::add)
            }
        }

        val metaObj = root.optJSONObject("pagination") ?: root.optJSONObject("meta")
        val pagination = metaObj?.let {
            val parsedTotal = optInt(it, "total") ?: rows.size
            val parsedLimit = (optInt(it, "limit") ?: 50).coerceAtLeast(1)
            val explicitTotalPages = optInt(it, "totalPages") ?: optInt(it, "total_pages")
            val computedTotalPages = when {
                explicitTotalPages != null && explicitTotalPages > 0 -> explicitTotalPages
                parsedTotal > 0 -> (parsedTotal + parsedLimit - 1) / parsedLimit
                else -> 0
            }
            PaginationMeta(
                total = parsedTotal,
                page = optInt(it, "page") ?: 1,
                limit = parsedLimit,
                totalPages = computedTotalPages
            )
        }

        return AgentClientsListResponse(data = rows, pagination = pagination)
    }

    fun parseClientRow(obj: JSONObject): AgentClientRow? {
        val id = optInt(obj, "id") ?: return null
        val goalsArray = obj.optJSONArray("goals")
        val hasGoals = goalsArray != null && goalsArray.length() > 0

        val summaryRaw = obj.opt("goals_summary")
        val hasPlanSummary = isNonEmptyJsonValue(summaryRaw)
        val parsedSummary = parseCalculationResponseJson(summaryRaw)

        val riskResult = parseRiskProfileResult(
            riskObj = obj.optJSONObject("risk_profile_result"),
            fallbackExplanationObj = obj.optJSONObject("risk_profile_explanation")
        )
        val familyObj = obj.optJSONObject("family_profile")
        val maritalStatus = familyObj?.let { optString(it, "marital_status") }

        val goalsCount = parsedSummary?.summary?.goalsCount
            ?: parsedSummary?.goals?.size?.takeIf { it > 0 }
            ?: goalsArray?.length()?.takeIf { it > 0 }
        val totalCapital = parsedSummary?.summary?.totalCapital?.takeIf { it > 0.0 }

        return AgentClientRow(
            id = id,
            projectId = optInt(obj, "project_id"),
            agentId = optInt(obj, "agent_id"),
            firstName = optString(obj, "first_name") ?: optString(obj, "firstName"),
            lastName = optString(obj, "last_name") ?: optString(obj, "lastName"),
            middleName = optString(obj, "middle_name") ?: optString(obj, "middleName"),
            email = optString(obj, "email"),
            phone = optString(obj, "phone"),
            birthDate = optString(obj, "birth_date"),
            gender = optString(obj, "gender") ?: optString(obj, "sex"),
            avgMonthlyIncome = optDouble(obj, "avg_monthly_income"),
            assetsTotal = optDouble(obj, "assets_total"),
            liabilitiesTotal = optDouble(obj, "liabilities_total"),
            netWorth = optDouble(obj, "net_worth"),
            hasPlan = optBoolean(obj, "has_plan"),
            goalsSummary = if (hasPlanSummary) summaryRaw else null,
            lastRebalanceAt = optString(obj, "last_rebalance_at") ?: optString(obj, "lastRebalanceAt"),
            updatedAt = optString(obj, "updated_at") ?: optString(obj, "updatedAt"),
            createdAt = optString(obj, "created_at") ?: optString(obj, "createdAt"),
            ownerLabel = optString(obj, "owner_label"),
            riskProfileResult = riskResult,
            hasPlanSummary = hasPlanSummary,
            hasGoals = hasGoals,
            maritalStatus = maritalStatus,
            parsedSummaryGoalsCount = goalsCount,
            parsedSummaryTotalCapital = totalCapital,
            planGeneratedAt = parsedSummary?.generatedAt
                ?: optString(obj, "plan_updated_at")
                ?: optString(obj, "calculated_at")
        )
    }

    fun parseClientDashboardJson(
        rawJson: String,
        fallbackRow: AgentClientRow? = null
    ): ClientDashboardData? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null

        val root = JSONObject(trimmed)
        val obj = root.optJSONObject("client")
            ?: root.optJSONObject("data")
            ?: root

        val clientId = optInt(obj, "id") ?: fallbackRow?.id ?: return null
        val row = parseClientRow(obj)

        val assets = parseAssets(obj.optJSONArray("assets"))
        val liabilities = parseCredits(obj.optJSONArray("liabilities") ?: obj.optJSONArray("credits"))
        val expenses = parseExpenses(obj.optJSONArray("expenses"))
        val rawGoals = parseRawGoals(obj.optJSONArray("goals"))

        val latestPlanFromArray = extractLatestPlanFromArray(
            root.optJSONArray("plans") ?: obj.optJSONArray("plans")
        )
        val calcCandidate = latestPlanFromArray
            ?: root.opt("calculation")
            ?: obj.opt("calculation")
            ?: obj.opt("goals_summary")
            ?: obj.opt("plan")
            ?: fallbackRow?.goalsSummary

        var calculation = parseCalculationResponseJson(calcCandidate)
        if ((calculation == null || calculation.goals.isEmpty()) && rawGoals.isNotEmpty()) {
            val synthesizedGoals = rawGoals.map { g ->
                val isMonthlyIncomeGoal = g.goalTypeId in setOf(1, 2, 8)
                CalculatedGoalResultDto(
                    goalId = g.id,
                    goalName = g.name,
                    goalTypeId = g.goalTypeId,
                    termMonths = g.termMonths,
                    riskProfile = g.riskProfile,
                    summary = GoalCalculationSummary(
                        status = "OK",
                        initialCapital = g.initialCapital,
                        monthlyReplenishment = g.monthlyReplenishment,
                        targetMonths = g.termMonths,
                        targetAmountInitial = g.targetAmount,
                        projectedCapitalAtEnd = g.targetAmount,
                        desiredMonthlyIncome = if (isMonthlyIncomeGoal) g.targetAmount else null
                    )
                )
            }
            val existingSum = calculation?.summary
            calculation = CalculationResponse(
                summary = existingSum ?: CalculationSummary(
                    goalsCount = synthesizedGoals.size,
                    totalCapital = synthesizedGoals.sumOf { it.summary?.projectedCapitalAtEnd ?: 0.0 }
                ),
                goals = synthesizedGoals,
                generatedAt = calculation?.generatedAt
            )
        }

        val computedAssetsTotal = row?.assetsTotal
            ?: fallbackRow?.assetsTotal
            ?: assets.sumOf { it.currentValue }.takeIf { it > 0.0 }
        val computedLiabilitiesTotal = row?.liabilitiesTotal
            ?: fallbackRow?.liabilitiesTotal
            ?: liabilities.sumOf { it.balance }.takeIf { it > 0.0 }
        val computedNetWorth = row?.netWorth
            ?: fallbackRow?.netWorth
            ?: if (computedAssetsTotal != null || computedLiabilitiesTotal != null) {
                (computedAssetsTotal ?: 0.0) - (computedLiabilitiesTotal ?: 0.0)
            } else null

        val familyObj = obj.optJSONObject("family_profile")
        val spouseMonthly = optDouble(obj, "spouse_avg_monthly_income")
            ?: familyObj?.optJSONObject("spouse")?.let { optDouble(it, "monthly_income") }

        val resolvedFirstName = (row?.firstName ?: fallbackRow?.firstName)?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedLastName = (row?.lastName ?: fallbackRow?.lastName)?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedMiddleName = (row?.middleName ?: fallbackRow?.middleName)?.trim()?.takeIf { it.isNotEmpty() }

        val fullName = listOfNotNull(
            resolvedLastName,
            resolvedFirstName,
            resolvedMiddleName
        ).joinToString(" ")
            .ifBlank { optString(obj, "fio") ?: row?.displayName ?: fallbackRow?.displayName ?: "Клиент #$clientId" }

        return ClientDashboardData(
            clientId = clientId,
            displayName = fullName,
            firstName = resolvedFirstName,
            lastName = resolvedLastName,
            middleName = resolvedMiddleName,
            email = row?.email ?: fallbackRow?.email,
            phone = row?.phone ?: fallbackRow?.phone,
            birthDate = row?.birthDate ?: fallbackRow?.birthDate,
            gender = row?.gender ?: fallbackRow?.gender,
            maritalStatus = row?.maritalStatus ?: fallbackRow?.maritalStatus,
            avgMonthlyIncome = row?.avgMonthlyIncome ?: fallbackRow?.avgMonthlyIncome,
            spouseAvgMonthlyIncome = spouseMonthly,
            assetsTotal = computedAssetsTotal,
            liabilitiesTotal = computedLiabilitiesTotal,
            netWorth = computedNetWorth,
            lastRebalanceAt = row?.lastRebalanceAt ?: fallbackRow?.lastRebalanceAt ?: calculation?.generatedAt,
            hasPlan = row?.hasAnyPfp == true || fallbackRow?.hasAnyPfp == true || calculation != null,
            riskProfileResult = row?.riskProfileResult ?: fallbackRow?.riskProfileResult,
            calculation = calculation,
            assets = assets,
            liabilities = liabilities,
            expenses = expenses,
            rawGoals = rawGoals
        )
    }

    private fun extractLatestPlanFromArray(plansArray: JSONArray?): JSONObject? {
        if (plansArray == null || plansArray.length() == 0) return null
        val candidates = buildList {
            for (i in 0 until plansArray.length()) {
                val item = plansArray.optJSONObject(i) ?: continue
                val calcObj = item.optJSONObject("calculation")
                    ?: item.optJSONObject("goals_summary")
                    ?: item
                val hasContent = calcObj.optJSONArray("goals")?.let { it.length() > 0 } == true ||
                    calcObj.optJSONObject("summary") != null
                if (!hasContent) continue
                val ts = optString(calcObj, "generated_at")
                    ?: optString(item, "last_rebalance_at")
                    ?: optString(item, "lastRebalanceAt")
                    ?: optString(item, "updated_at")
                    ?: optString(item, "updatedAt")
                    ?: optString(item, "created_at")
                    ?: optString(item, "createdAt")
                    ?: ""
                val id = optInt(item, "id") ?: i
                add(Triple(ts, id, calcObj))
            }
        }
        if (candidates.isEmpty()) return null
        return candidates.maxWithOrNull(
            compareBy<Triple<String, Int, JSONObject>> { it.first }
                .thenBy { it.second }
        )?.third
    }

    fun parseFirstRunResponseJson(rawJson: String): FirstRunResponse? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null
        val root = JSONObject(trimmed)
        val clientObj = root.optJSONObject("client")
        val clientId = optInt(root, "client_id")
            ?: clientObj?.let { optInt(it, "id") }
        val calcCandidate = root.opt("calculation")
            ?: root.opt("plan")
            ?: if (root.has("goals") || root.has("summary")) root else null
        val calculation = parseCalculationResponseJson(calcCandidate)
        val riskObj = root.optJSONObject("risk_profile_result")
            ?: clientObj?.optJSONObject("risk_profile_result")
        val expObj = root.optJSONObject("risk_profile_explanation")
            ?: clientObj?.optJSONObject("risk_profile_explanation")
        val riskResult = parseRiskProfileResult(riskObj, expObj)
        val riskExp = riskResult?.explanation ?: expObj?.let { ex ->
            RiskProfileExplanationDto(
                version = optString(ex, "version"),
                title = optString(ex, "title"),
                summary = optString(ex, "summary"),
                keyFactors = parseStringList(ex.optJSONArray("key_factors")),
                recommendations = parseStringList(ex.optJSONArray("recommendations")),
                caution = optString(ex, "caution"),
                agentNote = optString(ex, "agent_note")
            )
        }
        return FirstRunResponse(
            clientId = clientId,
            calculation = calculation,
            riskProfileResult = riskResult,
            riskProfileExplanation = riskExp
        )
    }

    fun parseCalculationResponseJson(raw: Any?): CalculationResponse? {
        if (raw == null || raw == JSONObject.NULL) return null
        return when (raw) {
            is String -> {
                val t = raw.trim()
                when {
                    t.startsWith("{") -> parseCalculationObject(JSONObject(t))
                    t.startsWith("[") -> parseCalculationArray(JSONArray(t))
                    else -> null
                }
            }
            is JSONObject -> parseCalculationObject(raw)
            is JSONArray -> parseCalculationArray(raw)
            is Map<*, *> -> parseCalculationObject(JSONObject(raw))
            else -> null
        }
    }

    private fun parseCalculationArray(arr: JSONArray): CalculationResponse? {
        val goals = parseCalculatedGoals(arr)
        if (goals.isEmpty()) return null
        val totalCap = goals.sumOf {
            it.summary?.projectedCapitalAtEnd?.takeIf { v -> v > 0.0 }
                ?: it.summary?.totalCapitalAtEnd?.takeIf { v -> v > 0.0 }
                ?: it.summary?.requiredCapitalAtEnd?.takeIf { v -> v > 0.0 }
                ?: it.passiveIncomeCalculation?.requiredCapital?.takeIf { v -> v > 0.0 }
                ?: it.details?.targetCapitalRequired?.takeIf { v -> v > 0.0 }
                ?: it.details?.monthlySchedule?.lastOrNull()?.totalCapital?.takeIf { v -> v > 0.0 }
                ?: it.financials?.costWithInflation?.takeIf { v -> v > 0.0 }
                ?: it.summary?.initialCapital?.takeIf { v -> v > 0.0 }
                ?: 0.0
        }
        val totalTax = goals.sumOf { (it.summary?.totalTaxBenefit ?: 0.0) + (it.summary?.totalCofinancing ?: 0.0) }
        return CalculationResponse(
            summary = CalculationSummary(
                goalsCount = goals.size,
                totalCapital = totalCap,
                totalStateBenefit = totalTax.takeIf { it > 0.0 }
            ),
            goals = goals
        )
    }

    private fun parseCalculationObject(obj: JSONObject): CalculationResponse? {
        if (obj.length() == 0) return null
        val unwrapped = when {
            obj.has("goals") || obj.has("summary") -> obj
            obj.optJSONObject("calculation") != null -> obj.optJSONObject("calculation")!!
            obj.optJSONObject("plan") != null -> obj.optJSONObject("plan")!!
            obj.optJSONObject("goals_summary") != null -> obj.optJSONObject("goals_summary")!!
            else -> obj
        }

        val goals = parseCalculatedGoals(unwrapped.optJSONArray("goals"))
        val summaryObj = unwrapped.optJSONObject("summary")
        val cpObj = summaryObj?.optJSONObject("consolidated_portfolio")
            ?: unwrapped.optJSONObject("consolidated_portfolio")
        val consolidated = cpObj?.let { cp ->
            ConsolidatedPortfolioDto(
                totalInitialCapital = optDouble(cp, "total_initial_capital"),
                totalMonthlyReplenishment = optDouble(cp, "total_monthly_replenishment"),
                assetsAllocation = parseInstruments(cp.optJSONArray("assets_allocation")),
                cashFlowAllocation = parseInstruments(cp.optJSONArray("cash_flow_allocation"))
            )
        }
        val fallbackCap = goals.sumOf {
            it.summary?.projectedCapitalAtEnd?.takeIf { v -> v > 0.0 }
                ?: it.summary?.totalCapitalAtEnd?.takeIf { v -> v > 0.0 }
                ?: it.summary?.requiredCapitalAtEnd?.takeIf { v -> v > 0.0 }
                ?: it.passiveIncomeCalculation?.requiredCapital?.takeIf { v -> v > 0.0 }
                ?: it.details?.targetCapitalRequired?.takeIf { v -> v > 0.0 }
                ?: it.details?.monthlySchedule?.lastOrNull()?.totalCapital?.takeIf { v -> v > 0.0 }
                ?: it.financials?.costWithInflation?.takeIf { v -> v > 0.0 }
                ?: it.summary?.targetCoverage?.takeIf { v -> v > 0.0 }
                ?: it.nsjCalculation?.totalLimit?.takeIf { v -> v > 0.0 }
                ?: it.summary?.initialCapital?.takeIf { v -> v > 0.0 }
                ?: it.financials?.initialCapital?.takeIf { v -> v > 0.0 }
                ?: 0.0
        }
        val summary = summaryObj?.let { s ->
            val taxSummary = s.optJSONObject("tax_benefits_summary")?.let(::parseTaxBenefitsSummary)
            CalculationSummary(
                goalsCount = optInt(s, "goals_count") ?: goals.size.takeIf { it > 0 },
                totalCapital = optDouble(s, "total_capital") ?: fallbackCap.takeIf { it > 0.0 },
                totalStateBenefit = optDouble(s, "total_state_benefit")
                    ?: taxSummary?.totals?.totalStateBenefits,
                totalTargetAmountInitial = optDouble(s, "total_target_amount_initial"),
                totalTargetAmountFuture = optDouble(s, "total_target_amount_future"),
                investmentExpenseGrowthAnnualPercent = optDouble(s, "investment_expense_growth_annual_percent"),
                consolidatedPortfolio = consolidated,
                taxBenefitsSummary = taxSummary
            )
        } ?: if (goals.isNotEmpty() || consolidated != null) {
            CalculationSummary(
                goalsCount = goals.size.takeIf { it > 0 },
                totalCapital = fallbackCap.takeIf { it > 0.0 },
                consolidatedPortfolio = consolidated
            )
        } else null

        if (summary == null && goals.isEmpty()) return null
        return CalculationResponse(
            summary = summary,
            goals = goals,
            generatedAt = optString(unwrapped, "generated_at") ?: optString(obj, "generated_at")
        )
    }

    private fun parseTaxBenefitsSummary(tb: JSONObject): TaxBenefitsSummary {
        val pds = tb.optJSONObject("pds_benefits")?.let {
            PdsBenefitDto(
                deduction2026 = optDouble(it, "deduction_2026"),
                cofinancing2026 = optDouble(it, "cofinancing_2026"),
                totalDeductions = optDouble(it, "total_deductions"),
                totalCofinancing = optDouble(it, "total_cofinancing")
            )
        }
        val iis = tb.optJSONObject("iis_benefits")?.let {
            SimpleTaxBenefitDto(
                deduction2026 = optDouble(it, "deduction_2026"),
                totalDeductions = optDouble(it, "total_deductions")
            )
        }
        val children = tb.optJSONObject("children_benefits")?.let {
            SimpleTaxBenefitDto(
                deduction2026 = optDouble(it, "deduction_2026"),
                totalDeductions = optDouble(it, "total_deductions")
            )
        }
        val nsj = tb.optJSONObject("nsj_benefits")?.let {
            NsjTaxBenefitDto(
                annualPremium = optDouble(it, "annual_premium"),
                deduction2026 = optDouble(it, "deduction_2026"),
                totalDeductions = optDouble(it, "total_deductions")
            )
        }
        val totals = tb.optJSONObject("totals")?.let {
            TaxBenefitTotals(
                deduction2026 = optDouble(it, "deduction_2026"),
                cofinancing2026 = optDouble(it, "cofinancing_2026"),
                totalDeductions = optDouble(it, "total_deductions"),
                totalCofinancing = optDouble(it, "total_cofinancing"),
                totalStateBenefits = optDouble(it, "total_state_benefits")
            )
        }
        return TaxBenefitsSummary(
            pdsBenefits = pds,
            iisBenefits = iis,
            childrenBenefits = children,
            nsjBenefits = nsj,
            totals = totals
        )
    }

    private fun parseCalculatedGoals(arr: JSONArray?): List<CalculatedGoalResultDto> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                val sumObj = g.optJSONObject("summary")
                val detObj = g.optJSONObject("details")
                val passiveObj = g.optJSONObject("passive_income_calculation")
                val nsjObj = g.optJSONObject("nsj_calculation")
                val financialsObj = g.optJSONObject("financials")
                val pdsObj = g.optJSONObject("pds_cofinancing")

                val pensionObj = g.optJSONObject("pension_calculation")
                    ?: g.optJSONObject("state_pension")
                    ?: detObj?.optJSONObject("pension_calculation")
                    ?: detObj?.optJSONObject("state_pension")

                val goalSummary = sumObj?.let { s ->
                    GoalCalculationSummary(
                        status = optString(s, "status"),
                        initialCapital = optDouble(s, "initial_capital"),
                        monthlyReplenishment = optDouble(s, "monthly_replenishment"),
                        targetMonths = optInt(s, "target_months"),
                        targetAmountInitial = optDouble(s, "target_amount_initial"),
                        targetAmountFuture = optDouble(s, "target_amount_future"),
                        projectedCapitalAtEnd = optDouble(s, "projected_capital_at_end")
                            ?: optDouble(s, "projected_capital")
                            ?: optDouble(s, "capital_at_end")
                            ?: detObj?.let { optDouble(it, "projected_capital_at_end") ?: optDouble(it, "projected_capital") ?: optDouble(it, "total_capital_at_end") }
                            ?: pensionObj?.let { optDouble(it, "projected_capital_at_end") ?: optDouble(it, "projected_capital") ?: optDouble(it, "total_capital_at_end") },
                        requiredCapitalAtEnd = optDouble(s, "required_capital_at_end")
                            ?: optDouble(s, "required_capital")
                            ?: optDouble(s, "target_capital_required")
                            ?: optDouble(s, "target_capital")
                            ?: detObj?.let { optDouble(it, "required_capital_at_end") ?: optDouble(it, "required_capital") ?: optDouble(it, "target_capital_required") ?: optDouble(it, "target_capital") }
                            ?: pensionObj?.let { optDouble(it, "required_capital_at_end") ?: optDouble(it, "required_capital") ?: optDouble(it, "target_capital_required") ?: optDouble(it, "target_capital") }
                            ?: passiveObj?.let { optDouble(it, "required_capital") },
                        totalCapitalAtEnd = optDouble(s, "total_capital_at_end"),
                        desiredMonthlyIncome = optDouble(s, "desired_monthly_income")
                            ?: optDouble(g, "desired_monthly_income")
                            ?: pensionObj?.let { optDouble(it, "desired_monthly_income_initial") ?: optDouble(it, "desired_monthly_income") },
                        projectedMonthlyIncome = optDouble(s, "projected_monthly_income")
                            ?: optDouble(g, "projected_monthly_income")
                            ?: pensionObj?.let { optDouble(it, "desired_monthly_income_with_inflation") ?: optDouble(it, "projected_monthly_income") },
                        inflationRate = optDouble(s, "inflation_rate"),
                        totalTaxBenefit = optDouble(s, "total_tax_benefit"),
                        totalCofinancing = optDouble(s, "total_cofinancing"),
                        stateBenefit = optDouble(s, "state_benefit"),
                        accumulationYieldPercent = optDouble(s, "accumulation_yield_percent"),
                        payoutYieldPercent = optDouble(s, "payout_yield_percent")
                            ?: detObj?.let { optDouble(it, "payout_yield_percent") }
                            ?: pensionObj?.let { optDouble(it, "payout_yield_percent") ?: optDouble(it, "yield_percent") }
                            ?: passiveObj?.let { optDouble(it, "yield_percent") },
                        payoutAgeAtGoal = optInt(s, "payout_age_at_goal"),
                        portfolioYieldAnnual = optDouble(s, "portfolio_yield_annual"),
                        annualPremium = optDouble(s, "annual_premium"),
                        premiumFrequency = optString(s, "premium_frequency"),
                        targetCoverage = optDouble(s, "target_coverage"),
                        expectedCashValue = optDouble(s, "expected_cash_value"),
                        investmentYieldPercent = optDouble(s, "investment_yield_percent"),
                        statePensionMonthlyToday = optDouble(s, "state_pension_monthly_today")
                            ?: optDouble(s, "state_pension_today")
                            ?: optDouble(s, "state_pension_monthly")
                            ?: detObj?.let { optDouble(it, "state_pension_monthly_today") ?: optDouble(it, "state_pension_monthly") }
                            ?: pensionObj?.let { optDouble(it, "state_pension_monthly_today") ?: optDouble(it, "state_pension_today") ?: optDouble(it, "state_pension_monthly") },
                        statePensionMonthlyFuture = optDouble(s, "state_pension_monthly_future")
                            ?: optDouble(s, "state_pension_future")
                            ?: detObj?.let { optDouble(it, "state_pension_monthly_future") ?: optDouble(it, "state_pension_future") }
                            ?: pensionObj?.let { optDouble(it, "state_pension_monthly_future") ?: optDouble(it, "state_pension_future") },
                        pensionGapToday = optDouble(s, "pension_gap_today")
                            ?: optDouble(s, "pension_shortfall_today")
                            ?: detObj?.let { optDouble(it, "pension_gap_today") }
                            ?: pensionObj?.let { optDouble(it, "pension_gap_today") ?: optDouble(it, "gap_today") },
                        pensionGapFuture = optDouble(s, "pension_gap_future")
                            ?: optDouble(s, "pension_shortfall_future")
                            ?: detObj?.let { optDouble(it, "pension_gap_future") }
                            ?: pensionObj?.let { optDouble(it, "pension_gap_future") ?: optDouble(it, "gap_future") }
                    )
                }

                val rootPortfolioObj = g.optJSONObject("portfolio")
                val hasRootDetailFields = rootPortfolioObj != null ||
                    g.optJSONArray("initial_instruments") != null ||
                    g.optJSONArray("monthly_instruments") != null ||
                    g.optJSONArray("instruments") != null ||
                    optInt(g, "portfolio_id") != null ||
                    !optString(g, "portfolio_name").isNullOrBlank()
                val goalDetails = (detObj ?: if (hasRootDetailFields) JSONObject() else null)?.let { d ->
                    val nestedPortfolioObj = d.optJSONObject("portfolio") ?: rootPortfolioObj
                    val nestedPortfolio = nestedPortfolioObj?.let { p ->
                        com.example.data.model.NestedPortfolioDto(
                            id = optInt(p, "id"),
                            name = optString(p, "name"),
                            instruments = parseInstruments(p.optJSONArray("instruments"))
                        )
                    }
                    val parsedInstruments = parseInstruments(
                        d.optJSONArray("instruments") ?: g.optJSONArray("instruments")
                    ).ifEmpty { nestedPortfolio?.instruments.orEmpty() }
                    val parsedInitialInstruments = parseInstruments(
                        d.optJSONArray("initial_instruments")
                            ?: g.optJSONArray("initial_instruments")
                            ?: nestedPortfolioObj?.optJSONArray("initial_instruments")
                    )
                    val parsedMonthlyInstruments = parseInstruments(
                        d.optJSONArray("monthly_instruments")
                            ?: g.optJSONArray("monthly_instruments")
                            ?: nestedPortfolioObj?.optJSONArray("monthly_instruments")
                    )
                    GoalCalculationDetails(
                        portfolioId = optInt(d, "portfolio_id") ?: optInt(g, "portfolio_id") ?: nestedPortfolio?.id,
                        portfolioName = optString(d, "portfolio_name") ?: optString(g, "portfolio_name") ?: nestedPortfolio?.name,
                        portfolio = nestedPortfolio,
                        programName = optString(d, "program_name"),
                        companyName = optString(d, "company_name"),
                        insurerName = optString(d, "insurer_name"),
                        targetAmountInitial = optDouble(d, "target_amount_initial"),
                        targetCapitalRequired = optDouble(d, "target_capital_required")
                            ?: optDouble(d, "required_capital")
                            ?: optDouble(d, "required_capital_at_end")
                            ?: optDouble(d, "target_capital"),
                        taxDeduction2026 = optDouble(d, "tax_deduction_2026"),
                        totalTaxDeductions = optDouble(d, "total_tax_deductions"),
                        initialInstruments = parsedInitialInstruments,
                        monthlyInstruments = parsedMonthlyInstruments,
                        instruments = parsedInstruments,
                        risks = parseInsuranceRisks(d.optJSONArray("risks")),
                        insuranceRisks = parseMatrixRisks(d.optJSONArray("insurance_risks")),
                        yearlyBreakdown = parseYearlyBreakdown(d.optJSONArray("yearly_breakdown")),
                        monthlySchedule = parseMonthlySchedule(d.optJSONArray("monthly_schedule")),
                        annualPremium = optDouble(d, "annual_premium")
                    )
                }

                val goalFinancials = financialsObj?.let { f ->
                    GoalFinancialsDto(
                        costInitial = optDouble(f, "cost_initial"),
                        costWithInflation = optDouble(f, "cost_with_inflation"),
                        inflationAnnualPercent = optDouble(f, "inflation_annual_percent"),
                        initialCapital = optDouble(f, "initial_capital"),
                        capitalGap = optDouble(f, "capital_gap"),
                        recommendedReplenishment = optDouble(f, "recommended_replenishment"),
                        monthlyReplenishmentWithoutPds = optDouble(f, "monthly_replenishment_without_pds"),
                        portfolioYieldAnnualPercent = optDouble(f, "portfolio_yield_annual_percent")
                    )
                }

                val pdsCofinancing = pdsObj?.let { p ->
                    PdsCofinancingDto(
                        cofinancingNextYear = optDouble(p, "cofinancing_next_year"),
                        totalCofinancingNominal = optDouble(p, "total_cofinancing_nominal"),
                        totalCofinancingWithInvestment = optDouble(p, "total_cofinancing_with_investment"),
                        pdsYieldAnnualPercent = optDouble(p, "pds_yield_annual_percent"),
                        newCapitalGap = optDouble(p, "new_capital_gap")
                    )
                }

                val passiveCalc = passiveObj?.let { p ->
                    PassiveIncomeDetails(
                        desiredMonthlyIncomeInitial = optDouble(p, "desired_monthly_income_initial"),
                        desiredMonthlyIncomeWithInflation = optDouble(p, "desired_monthly_income_with_inflation"),
                        requiredCapital = optDouble(p, "required_capital"),
                        yieldPercent = optDouble(p, "yield_percent")
                    )
                }

                val nsjCalc = nsjObj?.let { n ->
                    NsjCalculationDetails(
                        success = optBoolean(n, "success"),
                        totalPremium = optDouble(n, "total_premium"),
                        totalLimit = optDouble(n, "total_limit"),
                        termYears = optInt(n, "term_years")
                    )
                }

                add(
                    CalculatedGoalResultDto(
                        goalId = optInt(g, "goal_id") ?: optInt(g, "id"),
                        goalName = optString(g, "goal_name") ?: optString(g, "name"),
                        goalType = optString(g, "goal_type"),
                        goalTypeId = optInt(g, "goal_type_id"),
                        termMonths = optInt(g, "term_months") ?: goalSummary?.targetMonths,
                        riskProfile = optString(g, "risk_profile"),
                        riskProfileExtended = optString(g, "risk_profile_extended"),
                        summary = goalSummary,
                        details = goalDetails,
                        financials = goalFinancials,
                        pdsCofinancing = pdsCofinancing,
                        passiveIncomeCalculation = passiveCalc,
                        nsjCalculation = nsjCalc,
                        error = optString(g, "error")
                    )
                )
            }
        }
    }

    private fun parseInstruments(arr: JSONArray?): List<PortfolioInstrumentLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    PortfolioInstrumentLine(
                        name = optString(item, "name")
                            ?: optString(item, "product_name")
                            ?: optString(item, "instrument_name")
                            ?: optString(item, "title"),
                        share = optDouble(item, "share")
                            ?: optDouble(item, "share_percent")
                            ?: optDouble(item, "weight")
                            ?: optDouble(item, "allocation"),
                        yield = optDouble(item, "yield")
                            ?: optDouble(item, "yield_percent")
                            ?: optDouble(item, "annual_yield")
                            ?: optDouble(item, "expected_yield"),
                        shortTermYield = optDouble(item, "short_term_yield"),
                        amount = optDouble(item, "amount")
                            ?: optDouble(item, "initial_amount")
                            ?: optDouble(item, "monthly_amount")
                            ?: optDouble(item, "sum"),
                        productType = optString(item, "product_type")
                            ?: optString(item, "type")
                            ?: optString(item, "category"),
                        productId = optInt(item, "product_id") ?: optInt(item, "id"),
                        resolutPfpCode = optString(item, "resolut_pfp_code"),
                        paymentFrequency = optString(item, "payment_frequency")
                    )
                )
            }
        }
    }

    private fun parseInsuranceRisks(arr: JSONArray?): List<InsuranceRiskLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    InsuranceRiskLine(
                        riskName = optString(item, "risk_name"),
                        limitAmount = optDouble(item, "limit_amount")
                    )
                )
            }
        }
    }

    private fun parseMatrixRisks(arr: JSONArray?): List<InsuranceMatrixRiskLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    InsuranceMatrixRiskLine(
                        productName = optString(item, "product_name"),
                        riskName = optString(item, "risk_name"),
                        ageFrom = optInt(item, "age_from"),
                        ageTo = optInt(item, "age_to"),
                        paymentRatio = optDouble(item, "payment_ratio"),
                        yieldPercent = optDouble(item, "yield_percent")
                    )
                )
            }
        }
    }

    private fun parseYearlyBreakdown(arr: JSONArray?): List<YearlyBreakdownLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val breakdown = item.optJSONObject("tax_refund_breakdown")
                add(
                    YearlyBreakdownLine(
                        year = optInt(item, "year"),
                        month = optInt(item, "month"),
                        taxRefundProjected = optDouble(item, "tax_refund_projected"),
                        cofinancingForYear = optDouble(item, "cofinancing_for_year"),
                        pdsRefund = breakdown?.let { optDouble(it, "pds") },
                        iisRefund = breakdown?.let { optDouble(it, "iis") },
                        childrenRefund = breakdown?.let { optDouble(it, "children") }
                    )
                )
            }
        }
    }

    private fun parseMonthlySchedule(arr: JSONArray?): List<MonthlySchedulePoint> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    MonthlySchedulePoint(
                        date = optString(item, "date"),
                        replenishment = optDouble(item, "replenishment"),
                        totalCapital = optDouble(item, "total_capital"),
                        taxDeduction = optDouble(item, "tax_deduction"),
                        cofinancing = optDouble(item, "cofinancing"),
                        scheduleRowKind = optString(item, "schedule_row_kind")
                    )
                )
            }
        }
    }

    private fun parseRiskProfileResult(
        riskObj: JSONObject?,
        fallbackExplanationObj: JSONObject? = null
    ): RiskProfileResultDto? {
        if (riskObj == null) return null
        val explObj = fallbackExplanationObj ?: riskObj.optJSONObject("explanation")
        val explanation = explObj?.let { ex ->
            RiskProfileExplanationDto(
                version = optString(ex, "version"),
                title = optString(ex, "title"),
                summary = optString(ex, "summary"),
                keyFactors = parseStringList(ex.optJSONArray("key_factors")),
                recommendations = parseStringList(ex.optJSONArray("recommendations")),
                caution = optString(ex, "caution"),
                agentNote = optString(ex, "agent_note")
            )
        }
        return RiskProfileResultDto(
            riskProfile = optString(riskObj, "risk_profile"),
            riskProfileExtended = optString(riskObj, "risk_profile_extended"),
            questionnaireVersionId = optInt(riskObj, "questionnaire_version_id"),
            questionnaireVersionCode = optString(riskObj, "questionnaire_version_code"),
            baseScore = optDouble(riskObj, "base_score"),
            behaviorScore = optDouble(riskObj, "behavior_score"),
            behaviorCoefficient = optDouble(riskObj, "behavior_coefficient"),
            finalScore = optDouble(riskObj, "final_score"),
            maxFinalScoreByCapacity = optDouble(riskObj, "max_final_score_by_capacity"),
            explanation = explanation
        )
    }

    private fun parseAssets(arr: JSONArray?): List<ClientBalanceItemDto> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val value = optDouble(o, "current_value") ?: optDouble(o, "amount") ?: continue
                add(
                    ClientBalanceItemDto(
                        name = optString(o, "name") ?: optString(o, "type") ?: "Актив",
                        type = optString(o, "type") ?: "OTHER",
                        currentValue = value,
                        yieldPercent = optDouble(o, "yield_percent")
                    )
                )
            }
        }
    }

    private fun parseCredits(arr: JSONArray?): List<ClientCreditItemDto> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val balance = optDouble(o, "balance") ?: optDouble(o, "current_value") ?: 0.0
                val monthly = optDouble(o, "monthlyPayment") ?: optDouble(o, "monthly_payment") ?: 0.0
                val rate = optDouble(o, "rate") ?: 0.0
                add(
                    ClientCreditItemDto(
                        name = optString(o, "name") ?: optString(o, "type") ?: "Кредит",
                        type = optString(o, "type") ?: "CREDIT",
                        balance = balance,
                        monthlyPayment = monthly,
                        rate = rate
                    )
                )
            }
        }
    }

    private fun parseExpenses(arr: JSONArray?): List<ClientExpenseItemDto> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val amount = optDouble(o, "amount") ?: continue
                add(
                    ClientExpenseItemDto(
                        name = optString(o, "name") ?: optString(o, "category") ?: "Расход",
                        category = optString(o, "category") ?: "OTHER",
                        amount = amount
                    )
                )
            }
        }
    }

    private fun parseRawGoals(arr: JSONArray?): List<ClientRawGoalDto> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ClientRawGoalDto(
                        id = optInt(o, "id"),
                        goalTypeId = optInt(o, "goal_type_id"),
                        name = optString(o, "name") ?: "Финансовая цель",
                        targetAmount = optDouble(o, "target_amount") ?: 0.0,
                        initialCapital = optDouble(o, "initial_capital") ?: 0.0,
                        monthlyReplenishment = optDouble(o, "monthly_replenishment"),
                        termMonths = optInt(o, "term_months"),
                        riskProfile = optString(o, "risk_profile_extended") ?: optString(o, "risk_profile")
                    )
                )
            }
        }
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) add(s)
            }
        }
    }

    private fun isNonEmptyJsonValue(value: Any?): Boolean {
        return when (value) {
            null, JSONObject.NULL -> false
            is JSONObject -> value.length() > 0
            is JSONArray -> value.length() > 0
            is String -> {
                val t = value.trim()
                t.isNotEmpty() && t != "null" && t != "{}" && t != "[]"
            }
            else -> true
        }
    }

    private fun optString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val v = obj.optString(key, "").trim()
        return if (v.isEmpty() || v.equals("null", ignoreCase = true)) null else v
    }

    private fun optInt(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
    }

    private fun optDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toDouble().takeIf { !it.isNaN() && !it.isInfinite() }
            is String -> raw.trim().replace(" ", "").replace(",", ".").toDoubleOrNull()
            else -> null
        }
    }

    private fun optBoolean(obj: JSONObject, key: String): Boolean? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        return when (raw) {
            is Boolean -> raw
            is Number -> raw.toInt() != 0
            is String -> when (raw.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> null
            }
            else -> null
        }
    }
}
