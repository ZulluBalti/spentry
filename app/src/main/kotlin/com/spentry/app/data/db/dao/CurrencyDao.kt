package com.spentry.app.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.db.entity.FxRateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyDao {
    @Upsert
    suspend fun upsertAll(currencies: List<CurrencyEntity>)

    @Query("SELECT * FROM currencies WHERE code = :code")
    suspend fun getByCode(code: String): CurrencyEntity?

    @Query("SELECT * FROM currencies WHERE enabled = 1 ORDER BY code")
    fun observeEnabled(): Flow<List<CurrencyEntity>>

    @Query("SELECT * FROM currencies ORDER BY code")
    fun observeAll(): Flow<List<CurrencyEntity>>

    @Query("UPDATE currencies SET enabled = :enabled WHERE code = :code")
    suspend fun setEnabled(code: String, enabled: Boolean)

    @Query("SELECT COUNT(*) FROM currencies")
    suspend fun count(): Int
}

@Dao
interface FxRateDao {
    @Upsert
    suspend fun upsert(rate: FxRateEntity)

    @Upsert
    suspend fun upsertAll(rates: List<FxRateEntity>)

    @Query("SELECT * FROM fx_rates WHERE baseCode = :base AND quoteCode = :quote")
    suspend fun getRate(base: String, quote: String): FxRateEntity?

    @Query("SELECT * FROM fx_rates ORDER BY baseCode, quoteCode")
    fun observeAll(): Flow<List<FxRateEntity>>

    @Query("SELECT COUNT(*) FROM fx_rates")
    suspend fun count(): Int
}
