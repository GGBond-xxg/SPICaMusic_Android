package me.spica27.spicamusic.storage.impl

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.spica27.spicamusic.common.entity.AudioSourceFormat
import me.spica27.spicamusic.common.entity.PlayHistory
import me.spica27.spicamusic.storage.api.ListeningDateRange
import me.spica27.spicamusic.storage.impl.db.AppDatabase
import me.spica27.spicamusic.storage.impl.entity.AlbumEntity
import me.spica27.spicamusic.storage.impl.entity.PlayHistoryEntity
import me.spica27.spicamusic.storage.impl.entity.PlaylistEntity
import me.spica27.spicamusic.storage.impl.entity.PlaylistSongCrossRefEntity
import me.spica27.spicamusic.storage.impl.entity.SongEntity
import me.spica27.spicamusic.storage.impl.repository.PlayHistoryRepositoryImpl
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class UpstreamCompatibilityTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun migrationFrom15PreservesLibraryPlaylistsAndBackfillsHistory() = runBlocking {
        val name = "upstream-migration-${UUID.randomUUID()}.db"
        try {
            val original = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            original.songDao().insert(song(1))
            original.playlistDao().insertPlaylist(PlaylistEntity(playlistId = 7, playlistName = "Keep me"))
            original.playlistDao().insertListItem(PlaylistSongCrossRefEntity(7, 1, sortOrder = 42))
            val timestamp = System.currentTimeMillis()
            original.playHistoryDao().insert(PlayHistoryEntity(mediaId = 1, time = timestamp, playedDuration = 60000))
            original.playHistoryDao().insert(PlayHistoryEntity(mediaId = 1, time = timestamp, playedDuration = 30000))
            original.close()
            // v16 differs from v15 only by this additive table. Construct the old
            // schema with real Room tables, then require Room to validate migration.
            SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use {
                it.execSQL("DROP TABLE ListeningDailyStat")
                it.execSQL("UPDATE room_master_table SET identity_hash = 'v15-test-fixture' WHERE id = 42")
                it.version = 15
            }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(AppDatabase.MIGRATION_15_16).build()
            try {
                assertEquals(1, migrated.songDao().getStoredMediaIds().size)
                assertEquals("Keep me", migrated.playlistDao().getPlayListById(7).playlistName)
                assertEquals(1, migrated.playlistDao().getSongsByPlaylistId(7).size)
                assertEquals(2, migrated.playHistoryDao().getAll().size)
                val totals = migrated.playHistoryDao().getDailyTotals(Long.MIN_VALUE, Long.MAX_VALUE)
                assertEquals(90000L, totals.totalDuration)
                assertEquals(2L, totals.playCount)
                assertEquals(1L, totals.uniqueSongs)
                assertEquals(LocalDate.now().toEpochDay(), migrated.playHistoryDao().getDailyCoverage().earliestDay)
                assertEquals("", migrated.playHistoryDao().getFormatDurations(Long.MIN_VALUE, Long.MAX_VALUE).single().format)
                migrated.openHelper.readableDatabase.query("SELECT sortOrder FROM PlaylistSongCrossRef").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(42L, it.getLong(0))
                }
            } finally {
                migrated.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun largeLibraryBatchesRetainEverySelectedRowAndDoNotOverDelete() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.songDao()
            val ids = (1L..1205L).toList()
            dao.insert(ids.map(::song))
            assertEquals(1205, dao.getSongsByMediaStoreIds(ids + ids).size)
            assertEquals(1205, dao.getScanInfoByMediaStoreIds(ids).size)
            dao.likeSongsByMediaStoreIds(ids, true)
            assertTrue(dao.getScanInfoByMediaStoreIds(ids).all { it.like })
            val rowIds = dao.getScanInfoByMediaStoreIds(ids).map { it.songId }
            dao.likeSongs(rowIds, false)
            assertTrue(dao.getScanInfoByMediaStoreIds(ids).none { it.like })
            dao.ignoreSongs(rowIds, true)
            assertEquals(1205, dao.getIgnoreSongs().size)
            dao.ignoreSongsByMediaStoreIds(ids, false)
            val excluded = (1L..1100L).toList()
            val random = dao.getRandomSongsExcluding(excluded, 20)
            assertEquals(20, random.size)
            assertTrue(random.all { it.mediaStoreId > 1100 })
            assertEquals(20, random.distinctBy { it.mediaStoreId }.size)
            val retained = ids.filter { it % 3L != 0L }
            dao.deleteSongsNotInList(retained)
            assertEquals(retained.toSet(), dao.getStoredMediaIds().toSet())
            dao.deleteSongsNotInList(emptyList())
            assertTrue(dao.getStoredMediaIds().isEmpty())
            val albums = ids.map { AlbumEntity(it.toString(), "Album $it", "Artist") }
            db.albumDao().insertAll(albums)
            db.albumDao().replaceByIds(ids.map(Long::toString), listOf(albums.first()))
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM AlbumEntity").use {
                assertTrue(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun listeningSnapshotsAccumulateAndDeleteAtomically() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = PlayHistoryRepositoryImpl(db.playHistoryDao(), db)
            val format = AudioSourceFormat("FLAC", 96000, 24, 2)
            val event = PlayHistory(songId = 1, playedDuration = 60000, playTime = System.currentTimeMillis())
            repo.addPlayHistory(event, format)
            repo.addPlayHistory(event, format)
            repo.addPlayHistory(event.copy(songId = 2, playedDuration = 30000), AudioSourceFormat("MP3"))
            val range = ListeningDateRange(Long.MIN_VALUE, Long.MAX_VALUE)
            val stats = repo.observeListeningStats(range, allTime = true).first()
            assertEquals(150000L, stats.totals.totalPlayedDuration)
            assertEquals(3L, stats.totals.playEventCount)
            assertEquals(2L, stats.totals.uniqueSongCount)
            assertEquals(2, stats.formats.size)
            assertEquals(120000L, stats.formats.single { it.format == format }.playedDuration)
            assertFalse(stats.hasIncompleteHistory)
            repo.deletePlayHistory(1)
            assertEquals(30000L, repo.observeListeningStats(range).first().totals.totalPlayedDuration)
            repo.clearPlayHistory()
            assertEquals(0L, repo.observeListeningStats(range).first().totals.playEventCount)
            assertTrue(db.playHistoryDao().getAll().isEmpty())
        } finally {
            db.close()
        }
    }

    private fun song(id: Long) = SongEntity(
        mediaStoreId = id, path = "/test/$id.flac", displayName = "Song $id", artist = "Artist",
        size = 100, like = false, duration = 180000, sort = 0, sortName = "S", mimeType = "audio/flac",
        albumId = 1, album = "Album", sampleRate = 96000, bitRate = 1000000, channels = 2,
        digit = 24, isIgnore = false, codec = "flac",
    )
}
