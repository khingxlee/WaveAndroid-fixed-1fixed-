package app.temposhift.ui.screens

import android.widget.Toast
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import app.temposhift.ui.DockShape
import app.temposhift.ui.ON_ACCENT
import app.temposhift.ui.shareSong
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import app.temposhift.R
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import app.temposhift.ui.LITE_FX
import app.temposhift.ui.rememberCover
import app.temposhift.ui.BlurredBackdrop
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.draw.shadow
import app.temposhift.data.CoverSaver
import app.temposhift.player.PlayerState
import app.temposhift.ui.ACCENT
import app.temposhift.ui.BG
import app.temposhift.ui.Cover
import app.temposhift.ui.DIM
import app.temposhift.ui.Line
import app.temposhift.ui.PANEL
import app.temposhift.ui.PlayPauseIcon
import app.temposhift.ui.SongMenuHost
import app.temposhift.ui.TEXT
import app.temposhift.ui.Waveform
import app.temposhift.ui.blockTaps
import app.temposhift.ui.bounceClick
import app.temposhift.ui.fmt
import app.temposhift.ui.rememberHaptic
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    state: PlayerState,
    host: SongMenuHost,
    onClose: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    progress: Animatable<Float, AnimationVector1D>
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val s = state.current
    val art by rememberCover(s, 160)
    var showLyrics by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var showEq by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showFx by remember { mutableStateOf(false) }
    val dragRange = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() * 0.7f }

    fun toast(res: Int) { Toast.makeText(ctx, res, Toast.LENGTH_SHORT).show() }

    LaunchedEffect(showQueue) {
        state.queueOpen = showQueue
    }
    DisposableEffect(Unit) {
        state.fastTick = true
        onDispose { state.fastTick = false; state.queueOpen = false }
    }
    // while the Up Next sheet is open the player behind it just steps back a little (no live blur: it made the sheet open late)
    val queueDepth = animateFloatAsState(if (showQueue) 1f else 0f, tween(200), label = "queueDepth")
    val bottomInsetPx = WindowInsets.safeDrawing.getBottom(LocalDensity.current)

    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 200f),
        label = "coverScale"
    )

    // fully solid: the screen behind can never be tapped through this one
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                shape = DockShape(progress.value, bottomInsetPx.toFloat())
                clip = true
            }
            .drawBehind { drawRect(lerp(PANEL, BG, progress.value.coerceIn(0f, 1f))) }
            .blockTaps()
    ) {
      // the content fades and settles in while the window grows out of the mini player
      Box(
        Modifier.fillMaxSize().graphicsLayer {
            val p = progress.value
            alpha = ((p - 0.2f) / 0.5f).coerceIn(0f, 1f)
            val k = (0.94f + 0.06f * p.coerceIn(0f, 1f)) * (1f - 0.04f * queueDepth.value)
            scaleX = k
            scaleY = k
        }
      ) {
        BlurredBackdrop(art, Modifier.fillMaxSize(), 0.55f)
        Box(Modifier.fillMaxSize().background(BG.copy(alpha = 0.62f)))
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        // Three layouts from the same pieces: WIDE (a phone on its side, a tablet, a TV): the cover on the left and the title,
        // timeline and buttons on the right. TALL: the one-column player. SHORT: the same column, scrolling.
        val wide = maxWidth >= 600.dp && maxWidth > maxHeight * 1.15f
        val compact = !wide && maxHeight < 620.dp
        val header: @Composable () -> Unit = {
            // top bar: close on the left, lyrics / equalizer / effects as round buttons and the menu on the right.
            // Dragging the bar down closes the player, like a sheet.
            Row(
                Modifier
                    .fillMaxWidth()
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { d -> scope.launch { progress.snapTo((progress.value - d / dragRange).coerceIn(0f, 1f)) } },
                        onDragStopped = { velocity ->
                            if (progress.value < 0.72f || velocity > 1800f) onClose()
                            else scope.launch { progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)) }
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundButton(onClose) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.cd_collapse)) }
                Spacer(Modifier.weight(1f))
                RoundButton({ showLyrics = true }) {
                    Icon(painterResource(R.drawable.ic_lyrics), contentDescription = stringResource(R.string.cd_lyrics), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(8.dp))
                RoundButton({ showEq = true }) {
                    Icon(Icons.Filled.Equalizer, contentDescription = stringResource(R.string.menu_equalizer), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(8.dp))
                RoundButton({ showFx = true }) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = stringResource(R.string.menu_effects), modifier = Modifier.size(22.dp))
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.cd_more))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_tag_editor)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            enabled = s != null && s.id >= 0,
                            onClick = { menu = false; s?.let { host.openTagEditor(it) } }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_share)) },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                            enabled = s != null,
                            onClick = { menu = false; s?.let { shareSong(ctx, it) } }
                        )
                        Line()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.loop_set_a)) },
                            trailingIcon = { if (state.loopA >= 0) Text(fmt(state.loopA), color = ACCENT, fontSize = 13.sp) },
                            onClick = { menu = false; haptic(); state.markA() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.loop_set_b)) },
                            trailingIcon = { if (state.loopB >= 0) Text(fmt(state.loopB), color = ACCENT, fontSize = 13.sp) },
                            onClick = { menu = false; haptic(); state.markB() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.cd_clear_loop)) },
                            leadingIcon = { Icon(Icons.Filled.Close, contentDescription = null) },
                            enabled = state.loopA >= 0 || state.loopB >= 0,
                            onClick = { menu = false; state.clearLoop() }
                        )
                    }
                }
            }

        }
            // The cover, a clear gap, then the track title and the artist right under it. The three sit together in the free
            // space, so what is left over goes above the cover and between the artist and the waveform (not between cover and title).
            val coverArt: @Composable (Dp) -> Unit = { side ->
                val shape = RoundedCornerShape(side * 0.12f)
                Cover(
                    s,
                    Modifier
                        .size(side)
                        .graphicsLayer { scaleX = coverScale; scaleY = coverScale }
                        .shadow(24.dp, shape)
                        .clickable(enabled = s != null) { s?.let { onOpenAlbum(it.album) } },
                    px = 720,
                    shape = shape
                )
            }
            val titleBlock: @Composable (Dp) -> Unit = { pad ->
                Crossfade(
                    targetState = s,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = pad),
                    animationSpec = tween(250),
                    label = "title"
                ) { song ->
                    val artist = song?.artist.orEmpty()
                    Column {
                        Text(
                            song?.title ?: stringResource(R.string.nothing_playing),
                            fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        if (artist.isNotBlank()) {
                            Text(
                                artist,
                                fontSize = 17.sp, fontStyle = FontStyle.Italic, color = TEXT.copy(alpha = 0.8f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        val transport: @Composable () -> Unit = {
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TransportButton(
                    if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    stringResource(R.string.cd_repeat),
                    if (state.repeatMode == Player.REPEAT_MODE_OFF) TEXT else ACCENT
                ) { state.cycleRepeat() }
                TransportButton(Icons.Filled.SkipPrevious, stringResource(R.string.cd_previous), ACCENT) { state.prev() }
                TransportButton(Icons.Filled.FastRewind, stringResource(R.string.cd_seek_back, state.seekSeconds), ACCENT) { state.skip(-state.seekSeconds * 1000L) }
                Box(
                    Modifier
                        .size(68.dp)
                        .bounceClick { haptic(); state.toggle() }
                        .clip(CircleShape)
                        .background(ACCENT),
                    contentAlignment = Alignment.Center
                ) {
                    PlayPauseIcon(state.isPlaying, ON_ACCENT, 36.dp, stringResource(R.string.cd_play_pause))
                }
                TransportButton(Icons.Filled.FastForward, stringResource(R.string.cd_seek_forward, state.seekSeconds), ACCENT) { state.skip(state.seekSeconds * 1000L) }
                TransportButton(Icons.Filled.SkipNext, stringResource(R.string.cd_next), ACCENT) { state.next() }
                TransportButton(Icons.Filled.Shuffle, stringResource(R.string.cd_shuffle), if (state.shuffle) ACCENT else TEXT) { state.toggleShuffle() }
            }

        }
        val upNext: @Composable () -> Unit = {
            // Up next (same style as before): tap to open the queue
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp).clickable { state.refreshQueue(); showQueue = true }.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = ACCENT, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Crossfade(targetState = state.nextTitle, modifier = Modifier.weight(1f, fill = false), animationSpec = tween(250), label = "next") { next ->
                    Text(
                        if (next.isNotBlank()) stringResource(R.string.playing_next, next) else stringResource(R.string.queue_up_next),
                        color = ACCENT, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (wide) {
            Column(Modifier.widthIn(max = 1100.dp).fillMaxSize()) {
                header()
                Row(
                    Modifier.weight(1f).fillMaxWidth().padding(start = 32.dp, end = 32.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(40.dp)
                ) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        val side = (if (maxWidth < maxHeight) maxWidth else maxHeight).coerceAtLeast(120.dp)
                        coverArt(side)
                    }
                    Column(
                        if (screenHeight < 420.dp) Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                        else Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        titleBlock(20.dp)
                        Spacer(Modifier.height(20.dp))
                        TimelineRow(state)
                        transport()
                        upNext()
                    }
                }
            }
        } else {
        Column(
            if (compact) Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(rememberScrollState())
            else Modifier.widthIn(max = 640.dp).fillMaxSize()
        ) {
            header()
            if (compact) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    coverArt(minOf(screenWidth - 48.dp, 340.dp))
                    Spacer(Modifier.height(48.dp))
                    titleBlock(24.dp)
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    // keep room for the gap (52 dp) and a title of two lines plus the artist
                    val room = maxHeight - 52.dp - 100.dp - 16.dp
                    val side = (if (maxWidth - 48.dp < room) maxWidth - 48.dp else room).coerceAtLeast(120.dp)
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        coverArt(side)
                        Spacer(Modifier.height(52.dp))
                        titleBlock(24.dp)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            TimelineRow(state)
            transport()
            upNext()
            Spacer(Modifier.height(10.dp))
        }
        }
        }

        // the lyrics are a full page of their own, above everything here
        AnimatedVisibility(
            visible = showLyrics,
            enter = fadeIn(tween(340, easing = FastOutSlowInEasing)) + slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it / 6 },
            exit = fadeOut(tween(260, easing = FastOutSlowInEasing)) + slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { it / 8 }
        ) {
            LyricsPage(state) { showLyrics = false }
        }

        QueueSheet(state, visible = showQueue, onClose = { showQueue = false })
      }
    }

    if (showEq) EqualizerSheet { showEq = false }
    if (showFx) EffectsSheet { showFx = false }
}

@Composable
private fun TransportButton(icon: ImageVector, description: String, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).bounceClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = tint)
    }
}

/** A round, softly tinted button like the ones in the desktop player's top bar. */
@Composable
private fun RoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(TEXT.copy(alpha = 0.16f)).bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Time, waveform seek bar and total time. Reads the playing position itself, so the rest of the screen does not redraw every tick. */
@Composable
private fun TimelineRow(state: PlayerState) {
    val dur = state.durationMs
    val frac = if (dur > 0) (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(fmt(state.positionMs), color = DIM, fontSize = 13.sp, modifier = Modifier.widthIn(min = 38.dp))
        Waveform(
            bars = state.waveform,
            progress = frac,
            onSeek = { f -> if (dur > 0) state.seek((f * dur).toLong()) },
            modifier = Modifier.weight(1f).height(44.dp).padding(horizontal = 8.dp),
            animated = state.waveAnimated,
            playing = state.isPlaying,
            loopA = if (dur > 0 && state.loopA >= 0) state.loopA.toFloat() / dur.toFloat() else -1f,
            loopB = if (dur > 0 && state.loopB >= 0) state.loopB.toFloat() / dur.toFloat() else -1f
        )
        Text(fmt(dur), color = DIM, fontSize = 13.sp, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 38.dp))
    }
}
