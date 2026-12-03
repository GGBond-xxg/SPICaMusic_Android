package me.spica27.spicamusic.storage.impl.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Transaction
import me.spica27.spicamusic.storage.impl.entity.ListeningDailyStatEntity
import androidx.room.Query
import me.spica27.spicamusic.storage.impl.entity.PlayHistoryEntity

@Dao
interface PlayHistoryDao {
    @Transaction
    fun recordEvent(event: PlayHistoryEntity, day: Long, format: String) {
        insert(event)
        if (insertDailyStat(ListeningDailyStatEntity(day, event.mediaId, format, event.playedDuration, 1L)) == -1L) {
            incrementDailyStat(day, event.mediaId, format, event.playedDuration)
        }
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertDailyStat(stat: ListeningDailyStatEntity): Long

    @Query(
        """
        UPDATE ListeningDailyStat SET playedDuration = playedDuration + :played, playCount = playCount + 1
        WHERE day = :day AND mediaId = :mediaId AND format = :format
        """,
    )
    fun incrementDailyStat(day: Long, mediaId: Long, format: String, played: Long)

    @Query("DELETE FROM ListeningDailyStat WHERE mediaId = :mediaId")
    fun deleteDailyStatByMediaId(mediaId: Long)

    @Query("DELETE FROM ListeningDailyStat")
    fun deleteAllDailyStats()

    @Transaction
    fun deleteHistoryForSong(mediaId: Long) {
        deleteByMediaId(mediaId)
        deleteDailyStatByMediaId(mediaId)
    }

    @Transaction
    fun clearHistory() {
        deleteAll()
        deleteAllDailyStats()
    }

    data class DailyCoverage(val earliestDay: Long?, val playCount: Long)

    @Query("SELECT MIN(day) AS earliestDay, COALESCE(SUM(playCount), 0) AS playCount FROM ListeningDailyStat")
    fun getDailyCoverage(): DailyCoverage

    data class DailyTotals(val totalDuration: Long, val playCount: Long, val uniqueSongs: Long)

    @Query(
        """
        SELECT COALESCE(SUM(playedDuration), 0) AS totalDuration,
               COALESCE(SUM(playCount), 0) AS playCount, COUNT(DISTINCT mediaId) AS uniqueSongs
        FROM ListeningDailyStat WHERE day >= :from AND day < :until
        """,
    )
    fun getDailyTotals(from: Long, until: Long): DailyTotals

    data class DayDuration(val day: Long, val playedDuration: Long)

    @Query(
        """
        SELECT day, SUM(playedDuration) AS playedDuration FROM ListeningDailyStat
        WHERE day >= :from AND day < :until GROUP BY day ORDER BY day
        """,
    )
    fun getDayDurations(from: Long, until: Long): List<DayDuration>

    @Query(
        """
        SELECT mediaId, SUM(playedDuration) AS totalDuration, SUM(playCount) AS playCount
        FROM ListeningDailyStat WHERE day >= :from AND day < :until
        GROUP BY mediaId ORDER BY totalDuration DESC, playCount DESC, mediaId LIMIT :limit
        """,
    )
    fun getDailyTopSongs(from: Long, until: Long, limit: Int): List<TopSongEntity>

    data class FormatDuration(
        val format: String,
        val mimeType: String?,
        val sampleRate: Int?,
        val bitDepth: Int?,
        val channels: Int?,
        val bitRate: Int?,
        val playedDuration: Long,
    )

    @Query(
        """
        SELECT d.format, s.mimeType, s.sampleRate, s.digit AS bitDepth, s.channels, s.bitRate,
               SUM(d.playedDuration) AS playedDuration
        FROM ListeningDailyStat AS d LEFT JOIN Song AS s ON d.format = '' AND s.mediaStoreId = d.mediaId
        WHERE d.day >= :from AND d.day < :until AND d.playedDuration > 0
        GROUP BY d.format, s.mimeType, s.sampleRate, s.digit, s.channels, s.bitRate
        """,
    )
    fun getFormatDurations(from: Long, until: Long): List<FormatDuration>


    @Insert
    fun insert(playHistory: PlayHistoryEntity)

    @Delete
    fun delete(playHistory: PlayHistoryEntity)

    @Query("SELECT * FROM PlayHistory WHERE mediaId == :mediaId")
    fun getPlayHistory(mediaId: Long): List<PlayHistoryEntity>

    @Query("SELECT COUNT(*) FROM PlayHistory WHERE mediaId == :mediaId")
    fun getPlayCount(mediaId: Long): Long

    @Query("SELECT * FROM PlayHistory WHERE mediaId == :mediaId ORDER BY time DESC LIMIT 1,1")
    fun getLasePlayHistory(mediaId: Long): PlayHistoryEntity?

    @Query("DELETE FROM PlayHistory WHERE mediaId = :mediaId")
    fun deleteByMediaId(mediaId: Long)

    @Query("DELETE FROM PlayHistory")
    fun deleteAll()

    @Query("SELECT * FROM PlayHistory ORDER BY time DESC")
    fun getAll(): List<PlayHistoryEntity>

    @Query("SELECT * FROM PlayHistory ORDER BY time DESC LIMIT :limit")
    fun getRecent(limit: Int): List<PlayHistoryEntity>

    @Query("SELECT SUM(playedDuration) FROM PlayHistory WHERE time BETWEEN :from AND :to")
    fun sumPlayedDurationRange(from: Long, to: Long): Long?

    @Query("SELECT COUNT(*) FROM PlayHistory WHERE time BETWEEN :from AND :to")
    fun countPlayEventsRange(from: Long, to: Long): Long

    @Query("SELECT COUNT(DISTINCT mediaId) FROM PlayHistory WHERE time BETWEEN :from AND :to")
    fun countDistinctMediaRange(from: Long, to: Long): Long

    @Query("SELECT SUM(playedDuration) FROM PlayHistory")
    fun totalPlayedDuration(): Long?

    @Query("SELECT COUNT(*) FROM PlayHistory")
    fun totalPlayEvents(): Long

    @Query("SELECT COUNT(DISTINCT mediaId) FROM PlayHistory")
    fun totalDistinctMedia(): Long

    data class TopSongEntity(val mediaId: Long, val totalDuration: Long, val playCount: Long)

    @Query("SELECT mediaId as mediaId, SUM(playedDuration) as totalDuration, COUNT(*) as playCount FROM PlayHistory WHERE time BETWEEN :from AND :to GROUP BY mediaId ORDER BY totalDuration DESC LIMIT :limit")
    fun topSongsRange(from: Long, to: Long, limit: Int): List<TopSongEntity>

    @Query("SELECT mediaId as mediaId, SUM(playedDuration) as totalDuration, COUNT(*) as playCount FROM PlayHistory GROUP BY mediaId ORDER BY totalDuration DESC LIMIT :limit")
    fun topSongsAllTime(limit: Int): List<TopSongEntity>
}
