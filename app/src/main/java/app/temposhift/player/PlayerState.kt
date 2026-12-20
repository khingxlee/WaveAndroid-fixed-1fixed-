package app.temposhift.player

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.temposhift.R
import app.temposhift.data.AppDb
import app.temposhift.data.LYR_ERROR
import app.temposhift.data.LYR_IDLE
import app.temposhift.data.LYR_LOADING
import app.temposhift.data.LYR_NONE
import app.temposhift.data.LYR_PLAIN
import app.temposhift.data.LYR_SYNCED
import app.temposhift.data.LyricLine
import app.temposhift.data.Lyrics
import app.temposhift.data.LyricsData
import app.temposhift.data.parseLrc
import app.temposhift.data.Waveform
import app.temposhift.data.Library
import app.temposhift.data.Playlist
import app.temposhift.data.Prefs
import app.temposhift.data.Song
import app.temposhift.data.TagOverride
import app.temposhift.service.PlayerService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive

data class QueueEntry(val key: String, val songId: Long, val title: String, val artist: String)

private fun Song.toItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(uri)
    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).build())
    .build()

/** Everything the screens show, plus the actions they trigger. Survives screen rotation. */
class PlayerState(private val app: Application) : AndroidViewModel(app) {
    val db = AppDb(app)
    val prefs = Prefs(app)


    var songs by mutableStateOf<List<Song>>(emptyList())
    var playlists by mutableStateOf<List<Playlist>>(emptyList())
    var current by mutableStateOf<Song?>(null)
    var currentId by mutableStateOf<Long?>(null)
    var isPlaying by mutableStateOf(false)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var sortMode by mutableIntStateOf(prefs.sortMode)
    var loopA by mutableLongStateOf(-1L)
    var loopB by mutableLongStateOf(-1L)
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
    var shuffle by mutableStateOf(false)
    var nextTitle by mutableStateOf("")
    var songsLoaded by mutableStateOf(false)
    var lyricsError by mutableStateOf("")
    var openPlayerRequest by mutableIntStateOf(0)
    var queue by mutableStateOf<List<QueueEntry>>(emptyList())
    var queueOpen by mutableStateOf(false)
    var fastTick by mutableStateOf(false)
    var lyricsLevel by mutableIntStateOf(prefs.lyricsLevel)

    /** Lyrics size relative to the original: small 26 sp, medium +30%, large +30% again. */
    val lyricsScale: Float get() = when (lyricsLevel) { 0 -> 1.0f; 1 -> 1.3f; else -> 1.69f }
    var lyricsStyle by mutableIntStateOf(prefs.lyricsStyle)
    var effects by mutableIntStateOf(prefs.effects)
    var minDurationSec by mutableIntStateOf(prefs.minDurationSec)
    var themeMode by mutableIntStateOf(prefs.themeMode)
    var darkGreen by mutableStateOf(prefs.darkGreen)
    var keepScreenOn by mutableStateOf(prefs.keepScreenOn)
    var accentDarkIdx by mutableIntStateOf(prefs.accentDarkIdx)
    var accentLightIdx by mutableIntStateOf(prefs.accentLightIdx)
    var seekSeconds by mutableIntStateOf(prefs.seekSeconds)
    var waveAnimated by mutableStateOf(prefs.waveAnimated)
    var amoled by mutableStateOf(prefs.amoled)

    var waveform by mutableStateOf<ByteArray?>(null)
    var lyricsStatus by mutableIntStateOf(LYR_IDLE)
    var lyricLines by mutableStateOf<List<LyricLine>>(emptyList())
    var lyricsPlain by mutableStateOf("")
    /** True when the lyrics shown are ones the user imported from a file. */
    var lyricsCustom by mutableStateOf(false)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val main = Handler(Looper.getMainLooper())
    private var waveJob: Job? = null
    private var lyricsJob: Job? = null
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var lastId: Long? = null
    private var external: Song? = null
    private var pendingOpen: Uri? = null
    private var waveFor: Long? = null

    init {
        // show the last known library right away; the fresh scan replaces it a moment later
        scope.launch(Dispatchers.IO) {
            val cached = Library.loadCache(app)
            if (cached.isNotEmpty()) main.post { if (songs.isEmpty()) { songs = cached; songsLoaded = true; sync() } }
        }
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) { sync() }
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(app, ComponentName(app, PlayerService::class.java))
        val f = MediaController.Builder(app, token).buildAsync()
        future = f
        f.addListener({
            try {
                val c = f.get()
                controller = c
                c.addListener(listener)
                sync()
                pendingOpen?.let { openUri(it) }
                pendingOpen = null
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(app))
    }

    override fun onCleared() {
        scope.cancel()
        future?.let { MediaController.releaseFuture(it) }
        controller = null
        future = null
        super.onCleared()
    }

    fun sync() {
        val c = controller ?: return
        isPlaying = c.isPlaying
        val id = c.currentMediaItem?.mediaId?.toLongOrNull()
        currentId = id
        current = songs.firstOrNull { it.id == id } ?: external?.takeIf { it.id == id }
        if (current?.id != waveFor) {
            waveFor = current?.id
            loadWaveform(current)
        }
        durationMs = if (c.duration == C.TIME_UNSET) 0L else c.duration
        positionMs = c.currentPosition
        repeatMode = c.repeatMode
        shuffle = c.shuffleModeEnabled
        if (queueOpen) refreshQueue()
        nextTitle = if (c.hasNextMediaItem()) c.getMediaItemAt(c.nextMediaItemIndex).mediaMetadata.title?.toString().orEmpty() else ""
        if (id != lastId) {
            lastId = id
            if (id != null) onSongChanged(id)
        }
    }

    private fun onSongChanged(id: Long) {
        clearLoop()
        if (lyricsStatus != LYR_IDLE) loadLyrics(current)
        if (id < 0) return
        db.recordPlay(id)
    }

    /** Called a few times a second: moves the seek bar, enforces the A-B loop. */
    fun tick() {
        val c = controller ?: return
        positionMs = c.currentPosition
        val d = c.duration
        if (d != C.TIME_UNSET) durationMs = d
        if (loopA >= 0 && loopB > loopA && positionMs >= loopB) c.seekTo(loopA)
    }

    fun playList(list: List<Song>, index: Int) {
        val c = controller ?: return
        clearLoop()
        c.setMediaItems(list.map { it.toItem() }, index, 0L)
        c.prepare()
        c.play()
    }

    /** Opens an audio file chosen in another app ("Open with Wave"). */
    fun openUri(uri: Uri) {
        if (controller == null) { pendingOpen = uri; return }
        val last = uri.lastPathSegment?.substringAfterLast('/')?.toLongOrNull()
        val known = songs.firstOrNull { it.id == last }
        val song = known ?: Song(-1L, uri.lastPathSegment ?: "Audio", "", "", 0L, 0L, uri).also { external = it }
        playList(listOf(song), 0)
    }

    fun toggle() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun prev() { controller?.seekToPrevious() }
    fun seek(ms: Long) {
        val target = ms.coerceAtLeast(0L)
        positionMs = target                 // the timeline jumps at once instead of waiting for the next update
        controller?.seekTo(target)
    }
    fun skip(deltaMs: Long) {
        val c = controller ?: return
        val end = if (durationMs > 0) durationMs else Long.MAX_VALUE
        c.seekTo((c.currentPosition + deltaMs).coerceIn(0L, end))
    }

    fun setSort(mode: Int) { sortMode = mode; prefs.sortMode = mode }

    fun shuffleAll() {
        if (songs.isNotEmpty()) playList(songs.shuffled(), 0)
    }

    fun playNext(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) playList(listOf(song), 0) else c.addMediaItem(c.currentMediaItemIndex + 1, song.toItem())
    }

    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) playList(listOf(song), 0) else c.addMediaItem(song.toItem())
    }

    /** Forget a deleted song everywhere. */
    fun removeSong(song: Song) {
        songs = songs.filter { it.id != song.id }
        val c = controller ?: return
        for (i in c.mediaItemCount - 1 downTo 0) {
            if (c.getMediaItemAt(i).mediaId == song.id.toString()) c.removeMediaItem(i)
        }
    }

    fun markA() { loopA = positionMs; if (loopB <= loopA) loopB = -1L }
    fun markB() { if (loopA >= 0 && positionMs > loopA) loopB = positionMs }
    fun clearLoop() { loopA = -1L; loopB = -1L }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }


    fun refreshPlaylists() { playlists = db.playlists() }
    fun createPlaylist(name: String) { if (name.isNotBlank()) { db.createPlaylist(name.trim()); refreshPlaylists() } }
    fun deletePlaylist(p: Playlist) { db.deletePlaylist(p.id); refreshPlaylists() }
    fun addToPlaylist(p: Playlist, s: Song) { db.addToPlaylist(p.id, s.id); refreshPlaylists() }
    fun playPlaylist(p: Playlist) {
        val byId = songs.associateBy { it.id }
        val list = db.playlistSongIds(p.id).mapNotNull { byId[it] }
        if (list.isNotEmpty()) playList(list, 0)
    }

    fun setMinDuration(seconds: Int) { minDurationSec = seconds; prefs.minDurationSec = seconds }
    fun updateThemeMode(mode: Int) { themeMode = mode; prefs.themeMode = mode }
    fun updateDarkGreen(on: Boolean) { darkGreen = on; prefs.darkGreen = on }
    fun updateKeepScreenOn(on: Boolean) { keepScreenOn = on; prefs.keepScreenOn = on }
    fun updateAccentDark(i: Int) { accentDarkIdx = i; prefs.accentDarkIdx = i }
    fun updateAccentLight(i: Int) { accentLightIdx = i; prefs.accentLightIdx = i }
    fun updateSeek(seconds: Int) { seekSeconds = seconds; prefs.seekSeconds = seconds }
    fun updateWaveAnimated(on: Boolean) { waveAnimated = on; prefs.waveAnimated = on }
    fun updateEffects(mode: Int) { effects = mode; prefs.effects = mode }
    fun updateLyricsStyle(style: Int) { lyricsStyle = style; prefs.lyricsStyle = style }

    fun updateLyricsLevel(level: Int) {
        lyricsLevel = level.coerceIn(0, 2)
        prefs.lyricsLevel = lyricsLevel
    }

    // ---- play queue (up next) ----
    fun refreshQueue() {
        val c = controller
        if (c == null) { queue = emptyList(); return }
        val count = c.mediaItemCount
        val seen = HashMap<String, Int>()
        val out = ArrayList<QueueEntry>()
        var i = c.currentMediaItemIndex
        while (i < count && out.size < 500) {
            val item = c.getMediaItemAt(i)
            val n = seen[item.mediaId] ?: 0
            seen[item.mediaId] = n + 1
            out.add(
                QueueEntry(
                    key = item.mediaId + "#" + n,
                    songId = item.mediaId.toLongOrNull() ?: -1L,
                    title = item.mediaMetadata.title?.toString().orEmpty(),
                    artist = item.mediaMetadata.artist?.toString().orEmpty()
                )
            )
            i++
        }
        queue = out
    }

    /** [from] and [to] are positions in the visible list; 0 is the song that is playing now. */
    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from == to || from < 1 || to < 1) return
        val base = c.currentMediaItemIndex
        if (base + from < c.mediaItemCount && base + to < c.mediaItemCount) c.moveMediaItem(base + from, base + to)
        refreshQueue()
    }

    fun playQueueItem(position: Int) {
        val c = controller ?: return
        val target = c.currentMediaItemIndex + position
        if (target < c.mediaItemCount) { c.seekToDefaultPosition(target); c.play() }
    }
    fun updateAmoled(on: Boolean) { amoled = on; prefs.amoled = on }

    /** Playlists as a JSON backup. */
    fun exportJson(): String {
        val root = JSONObject()
        val pls = JSONArray()
        for (p in db.playlists()) {
            val o = JSONObject()
            o.put("name", p.name)
            val ids = JSONArray()
            db.playlistSongIds(p.id).forEach { ids.put(it) }
            o.put("songs", ids)
            pls.put(o)
        }
        root.put("playlists", pls)
        return root.toString(2)
    }

    /** Restores a backup made by exportJson. Throws if the text is not a valid backup. */
    fun importJson(text: String) {
        val root = JSONObject(text)
        val pls = root.optJSONArray("playlists")
        if (pls != null) {
            for (i in 0 until pls.length()) {
                val o = pls.getJSONObject(i)
                val name = o.getString("name")
                val pid = db.playlistIdByName(name) ?: db.createPlaylist(name)
                val ids = o.getJSONArray("songs")
                for (j in 0 until ids.length()) db.addToPlaylist(pid, ids.getLong(j))
            }
        }
        refreshPlaylists()
    }

    /** Loudness bars for the strip above the seek bar: cached after the first decode of each song. */
    private fun loadWaveform(song: Song?) {
        waveJob?.cancel()
        waveform = null
        if (song == null) return
        waveJob = scope.launch {
            val cached = if (song.id >= 0) db.loadWaveform(song.id) else null
            val bars = cached ?: Waveform.compute(app, song.uri, song.durationMs) { !isActive }?.also {
                if (song.id >= 0) db.saveWaveform(song.id, it)
            }
            main.post { if (currentId == song.id) waveform = bars }
        }
    }

    /** Loads lyrics from the local cache, or from the internet the first time. */
    fun loadLyrics(song: Song?, force: Boolean = false) {
        lyricsJob?.cancel()
        lyricLines = emptyList()
        lyricsPlain = ""
        if (song == null) { lyricsStatus = LYR_NONE; return }
        lyricsStatus = LYR_LOADING
        lyricsJob = scope.launch(Dispatchers.IO) {
            if (force && song.id >= 0) db.deleteLyrics(song.id)
            // lyrics imported by the user always win over the online ones
            val custom: LyricsData? = if (song.id >= 0) db.loadCustomLyrics(song.id) else null
            var data: LyricsData? = custom ?: if (song.id >= 0) db.loadLyrics(song.id) else null
            var failed = false
            var errorText = ""
            if (data == null) {
                val unknown = app.getString(R.string.unknown_artist)
                val artist = if (song.artist == unknown) "" else song.artist
                data = Lyrics.fetch(song.title, artist, song.album, (song.durationMs / 1000L).toInt())
                if (data == null) { failed = true; errorText = Lyrics.lastError }
                else if (song.id >= 0) db.saveLyrics(song.id, data)
            }
            val d = data
            main.post {
                if (currentId == song.id) {
                    lyricsCustom = custom != null
                    if (failed || d == null) {
                        lyricsError = errorText
                        lyricsStatus = LYR_ERROR
                    } else if (d.synced.isNotEmpty()) {
                        lyricLines = d.synced
                        lyricsStatus = LYR_SYNCED
                    } else if (d.plain.isNotBlank()) {
                        lyricsPlain = d.plain
                        lyricsStatus = LYR_PLAIN
                    } else {
                        lyricsStatus = LYR_NONE
                    }
                }
            }
        }
    }

    /**
     * Lets the user give the current song their own lyrics from a file: a .lrc (timed) or a plain .txt.
     * [done] gets true when the lyrics were saved, false when the file was empty, too big or unreadable.
     */
    fun importLyricsFile(uri: Uri, done: (Boolean) -> Unit) {
        val song = current
        if (song == null || song.id < 0) { done(false); return }
        scope.launch(Dispatchers.IO) {
            var ok = false
            try {
                val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.size <= 3_000_000) {
                    val text = decodeText(bytes)
                    val synced = parseLrc(text).isNotEmpty()
                    val data = if (synced) LyricsData(text, "") else LyricsData("", text.trim())
                    if (synced || data.plain.isNotEmpty()) {
                        db.saveCustomLyrics(song.id, data)
                        ok = true
                    }
                }
            } catch (_: Exception) { }
            main.post {
                done(ok)
                if (ok && currentId == song.id) loadLyrics(song)
            }
        }
    }

    /** Throws the imported lyrics away and goes back to the online ones. */
    fun removeCustomLyrics() {
        val song = current ?: return
        if (song.id < 0) return
        scope.launch(Dispatchers.IO) {
            db.deleteCustomLyrics(song.id)
            main.post { if (currentId == song.id) loadLyrics(song, true) }
        }
    }

    /** UTF-8 (with or without a BOM) or UTF-16 with a BOM, like the desktop app reads them. */
    private fun decodeText(b: ByteArray): String {
        if (b.size >= 2 && ((b[0] == 0xFF.toByte() && b[1] == 0xFE.toByte()) || (b[0] == 0xFE.toByte() && b[1] == 0xFF.toByte()))) {
            val cs = if (b[0] == 0xFF.toByte()) Charsets.UTF_16LE else Charsets.UTF_16BE
            return String(b, 2, b.size - 2, cs)
        }
        val skip = if (b.size >= 3 && b[0] == 0xEF.toByte() && b[1] == 0xBB.toByte() && b[2] == 0xBF.toByte()) 3 else 0
        return String(b, skip, b.size - skip, Charsets.UTF_8)
    }

    /** Shows the edited title / artist / album everywhere in the app right away and remembers them. */
    fun applyTags(song: Song, tags: TagOverride) {
        if (song.id < 0) return
        db.saveTagOverride(song.id, tags)
        val updated = song.copy(
            title = tags.title.ifBlank { song.title },
            artist = tags.artist.ifBlank { song.artist },
            album = tags.album.ifBlank { song.album },
            genre = tags.genre,
            year = tags.year,
            track = tags.track
        )
        songs = songs.map { if (it.id == song.id) updated else it }
        if (currentId == song.id) current = updated
    }
}
