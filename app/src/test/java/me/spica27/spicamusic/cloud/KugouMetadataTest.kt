package me.spica27.spicamusic.cloud

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class KugouMetadataTest {
    @Test fun cloudPlaylistReadsNameSingersAndNestedAlbum() {
        val song =
            parseKugouSongs(
                JSONArray(
                    """[{"hash":"0123456789abcdef0123456789abcdef","mixsongid":123,"name":"Artist A、Artist B - Example - Live.mp3","singerinfo":[{"name":"Artist A"},{"name":"Artist B"}],"albuminfo":{"name":"Example Album"},"timelen":234000,"cover":"https://example.com/{size}/cover.jpg"}]""",
                ),
            ).single()
        assertEquals("Example - Live", song.title)
        assertEquals("Artist A、Artist B", song.artist)
        assertEquals("Example Album", song.album)
        assertEquals(234000L, song.durationMs)
        assertEquals("https://example.com/400/cover.jpg", song.artworkUrl)
        assertEquals("0123456789abcdef0123456789abcdef_123", song.id)
    }

    @Test fun searchSchemaKeepsExplicitTitleAndArtist() {
        val song =
            parseKugouSongs(
                JSONArray(
                    """[{"FileHash":"ABCDEF0123456789ABCDEF0123456789","SongName":"<em>Example</em>","SingerName":"Singer","AlbumName":"Album","Duration":123,"AlbumAudioID":456}]""",
                ),
            ).single()
        assertEquals("Example", song.title)
        assertEquals("Singer", song.artist)
        assertEquals("Album", song.album)
        assertEquals(123000L, song.durationMs)
    }

    @Test fun emptyPrimaryFieldsDoNotHidePlaylistAliases() {
        val song =
            parseKugouSongs(
                JSONArray(
                    """[{"FileHash":"","hash":"0123456789abcdef0123456789abcdef","FileName":"","name":"Singer - Track.flac","SingerName":null,"SongName":"","singerinfo":[]}]""",
                ),
            ).single()
        assertEquals("Track", song.title)
        assertEquals("Singer", song.artist)
    }

    @Test fun titleOnlyFilenameDoesNotInventAnArtist() {
        val song = parseKugouSongs(JSONArray("""[{"hash":"0123456789abcdef0123456789abcdef","name":"Track.m4a"}]""")).single()
        assertEquals("Track", song.title)
        assertEquals("未知歌手", song.artist)
        assertEquals(0L, song.durationMs)
    }

    @Test fun malformedHashesAreIgnoredAndDuplicateSongsCollapse() {
        val rows =
            JSONArray(
                """[{"hash":"bad","name":"Invalid"},{"hash":"0123456789abcdef0123456789abcdef","name":"Singer - Track.mp3"},{"hash":"0123456789abcdef0123456789abcdef","name":"Singer - Track.mp3"}]""",
            )
        assertEquals(1, parseKugouSongs(rows).size)
    }
}
