package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.ForecastScenarioEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Focused repository helper handling saved named Cashflow Forecast What-If scenarios (Room v13).
 */
class ForecastScenarioRepository(
    private val dao: HisaabDao
) {
    val scenarios: Flow<List<ForecastScenarioEntity>> = dao.getAllForecastScenariosFlow()

    suspend fun saveScenario(
        name: String,
        ledgerId: Long,
        delayKametiDays: Int,
        bonusIncomePaisa: Long,
        bonusDayOffset: Int,
        oneTimeExpensePaisa: Long,
        oneTimeExpenseDayOffset: Int
    ): Long = withContext(Dispatchers.IO) {
        val clean = name.trim().take(36)
        require(clean.isNotEmpty()) { "Scenario name cannot be empty" }
        dao.insertForecastScenario(
            ForecastScenarioEntity(
                name = clean,
                ledgerId = ledgerId.coerceAtLeast(1L),
                delayKametiDays = delayKametiDays.coerceIn(0, 90),
                bonusIncomePaisa = bonusIncomePaisa.coerceAtLeast(0L),
                bonusDayOffset = bonusDayOffset.coerceIn(0, 90),
                oneTimeExpensePaisa = oneTimeExpensePaisa.coerceAtLeast(0L),
                oneTimeExpenseDayOffset = oneTimeExpenseDayOffset.coerceIn(0, 90)
            )
        )
    }

    suspend fun deleteScenario(scenario: ForecastScenarioEntity) = withContext(Dispatchers.IO) {
        dao.deleteForecastScenario(scenario)
    }
}
