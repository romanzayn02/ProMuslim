package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProMuslimDao {

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumberInSurah ASC")
    fun observeAyahsForSurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumberInSurah ASC")
    suspend fun getAyahsForSurahSnapshot(surahNumber: Int): List<AyahEntity>

    @Query("SELECT surahNumber, ayahNumberInSurah FROM ayahs WHERE surahNumber = :surahNumber AND isBookmarked = 1")
    suspend fun getBookmarkedAyahNumbersInSurah(surahNumber: Int): List<BookmarkedKey>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahs(ayahs: List<AyahEntity>)

    @Query(
        "UPDATE ayahs SET isBookmarked = :bookmarked WHERE surahNumber = :surahNumber AND ayahNumberInSurah = :ayahNumber"
    )
    suspend fun setAyahBookmarked(surahNumber: Int, ayahNumber: Int, bookmarked: Boolean): Int

    @Query("SELECT * FROM ayahs WHERE isBookmarked = 1 ORDER BY surahNumber ASC, ayahNumberInSurah ASC")
    fun observeBookmarkedAyahs(): Flow<List<AyahEntity>>

    @Query("SELECT * FROM prayer_completions WHERE dateIso = :dateIso")
    fun observeCompletionsForDate(dateIso: String): Flow<List<PrayerCompletionEntity>>

    @Query("SELECT * FROM prayer_completions WHERE isCompleted = 1")
    fun observeAllCompletedPrayers(): Flow<List<PrayerCompletionEntity>>

    @Query("SELECT isCompleted FROM prayer_completions WHERE dateIso = :dateIso AND prayerId = :prayerId LIMIT 1")
    suspend fun getPrayerCompletionState(dateIso: String, prayerId: String): Boolean?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerCompletion(entity: PrayerCompletionEntity)

    @Transaction
    suspend fun flipPrayerCompletion(dateIso: String, prayerId: String): Boolean {
        val next = !(getPrayerCompletionState(dateIso, prayerId) ?: false)
        upsertPrayerCompletion(
            PrayerCompletionEntity(
                dateIso = dateIso,
                prayerId = prayerId,
                isCompleted = next
            )
        )
        return next
    }

    @Query("SELECT * FROM amal_completions WHERE isCompleted = 1")
    fun observeAllCompletedAmals(): Flow<List<DailyAmalCompletionEntity>>

    @Query("SELECT isCompleted FROM amal_completions WHERE dateIso = :dateIso AND amalId = :amalId LIMIT 1")
    suspend fun getAmalCompletionState(dateIso: String, amalId: String): Boolean?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAmalCompletion(entity: DailyAmalCompletionEntity)

    @Transaction
    suspend fun flipAmalCompletion(dateIso: String, amalId: String): Boolean {
        val next = !(getAmalCompletionState(dateIso, amalId) ?: false)
        upsertAmalCompletion(
            DailyAmalCompletionEntity(
                dateIso = dateIso,
                amalId = amalId,
                isCompleted = next
            )
        )
        return next
    }

    @Query("SELECT * FROM daily_excuse_days")
    fun observeAllExcuseDays(): Flow<List<DailyExcuseDayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExcuseDay(entity: DailyExcuseDayEntity)

    @Query("SELECT * FROM daily_excuse_days WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getExcuseDay(dateIso: String): DailyExcuseDayEntity?

    @Query("UPDATE prayer_completions SET isCompleted = 0 WHERE dateIso = :dateIso AND isCompleted = 1")
    suspend fun clearCompletedPrayersForDate(dateIso: String)

    @Query("UPDATE amal_completions SET isCompleted = 0 WHERE dateIso = :dateIso AND isCompleted = 1")
    suspend fun clearCompletedAmalsForDate(dateIso: String)

    @Transaction
    suspend fun mergeDailyLogUnionFromRemote(
        dateIso: String,
        completedPrayerIds: Set<String>,
        completedAmalIds: Set<String>,
        isExcused: Boolean,
        isRamadanDay: Boolean
    ) {
        for (prayerId in completedPrayerIds) {
            upsertPrayerCompletion(
                PrayerCompletionEntity(
                    dateIso = dateIso,
                    prayerId = prayerId,
                    isCompleted = true
                )
            )
        }
        for (amalId in completedAmalIds) {
            upsertAmalCompletion(
                DailyAmalCompletionEntity(
                    dateIso = dateIso,
                    amalId = amalId,
                    isCompleted = true
                )
            )
        }
        val existingExcuse = getExcuseDay(dateIso)
        upsertExcuseDay(
            DailyExcuseDayEntity(
                dateIso = dateIso,
                isExcused = isExcused || (existingExcuse?.isExcused == true),
                isRamadanDay = isRamadanDay || (existingExcuse?.isRamadanDay == true)
            )
        )
    }

    @Transaction
    suspend fun reconcileDailyLogFromRemote(
        dateIso: String,
        completedPrayerIds: Set<String>,
        completedAmalIds: Set<String>,
        isExcused: Boolean,
        isRamadanDay: Boolean
    ) {
        clearCompletedPrayersForDate(dateIso)
        for (prayerId in completedPrayerIds) {
            upsertPrayerCompletion(
                PrayerCompletionEntity(
                    dateIso = dateIso,
                    prayerId = prayerId,
                    isCompleted = true
                )
            )
        }
        clearCompletedAmalsForDate(dateIso)
        for (amalId in completedAmalIds) {
            upsertAmalCompletion(
                DailyAmalCompletionEntity(
                    dateIso = dateIso,
                    amalId = amalId,
                    isCompleted = true
                )
            )
        }
        upsertExcuseDay(
            DailyExcuseDayEntity(
                dateIso = dateIso,
                isExcused = isExcused,
                isRamadanDay = isRamadanDay
            )
        )
    }
}

data class BookmarkedKey(
    val surahNumber: Int,
    val ayahNumberInSurah: Int
)
