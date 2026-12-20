package app.temposhift.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import app.temposhift.ui.ON_ACCENT
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.temposhift.R
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import android.os.Build
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.derivedStateOf
import app.temposhift.ui.LITE_FX
import app.temposhift.data.LYR_IDLE
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.border
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import app.temposhift.data.LYR_ERROR
import app.temposhift.data.LYR_LOADING
import app.temposhift.data.LYR_PLAIN
import app.temposhift.data.LYR_SYNCED
import app.temposhift.data.LyricsTranslator
import app.temposhift.player.PlayerState
import app.temposhift.ui.ACCENT
import app.temposhift.ui.BlurredBackdrop
import app.temposhift.ui.Cover
import app.temposhift.ui.PlayPauseIcon
import app.temposhift.ui.blockTaps
import app.temposhift.ui.bounceClick
import app.temposhift.ui.fmt
import app.temposhift.ui.rememberCover
import app.temposhift.ui.rememberHaptic
import kotlin.math.abs

private val White = Color.White
private val WhiteDim = Color(0xB3FFFFFF)

/**
 * Full-screen lyrics, laid out like the desktop app: the cover softly blurred behind, a header with the collapse button,
 * the small cover and title / album / artist, the lyric lines (Creato Display ExtraBold, the current one big and bright,
 * the others smaller and blurred, fading out at the top and bottom), and a floating glass player card.
 * The round buttons on the side hold import, text size, translate and alignment.
 */
@Composable
fun LyricsPage(state: PlayerState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val s = state.current
    val bmp by rememberCover(s, 400)
    var center by remember { mutableStateOf(state.prefs.lyricsCenter) }
    var translateOn by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var translated by remember { mutableStateOf<List<String>?>(null) }
    var menu by remember { mutableStateOf(false) }
    var importMenu by remember { mutableStateOf(false) }
    var fontOpen by remember { mutableStateOf(false) }

    // pick a .lrc (timed lyrics) or .txt (plain lyrics) for this song
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            state.importLyricsFile(uri) { ok ->
                Toast.makeText(ctx, if (ok) R.string.lyr_import_done else R.string.lyr_import_empty, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val pickLyrics = { importPicker.launch(arrayOf("*/*")) }

    LaunchedEffect(state.currentId) { state.loadLyrics(state.current) }

    // keep the screen awake while the lyrics are open (only if the person turned it on)
    val view = LocalView.current
    DisposableEffect(state.keepScreenOn) {
        view.keepScreenOn = state.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val synced = state.lyricsStatus == LYR_SYNCED
    val hasText = synced || state.lyricsStatus == LYR_PLAIN
    val texts: List<String> = if (synced) state.lyricLines.map { it.text } else state.lyricsPlain.lines()

    LaunchedEffect(translateOn, state.currentId, state.lyricsStatus) {
        translated = null
        if (!translateOn || !hasText || texts.isEmpty()) return@LaunchedEffect
        working = true
        val result = LyricsTranslator.toEnglish(texts)
        working = false
        when (result.kind) {
            LyricsTranslator.OK -> translated = result.lines
            LyricsTranslator.ALREADY_ENGLISH -> {
                translateOn = false
                Toast.makeText(ctx, R.string.lyr_already_english, Toast.LENGTH_SHORT).show()
            }
            else -> {
                translateOn = false
                Toast.makeText(ctx, R.string.lyr_translate_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0E1620)).blockTaps()) {
        BlurredBackdrop(bmp, Modifier.fillMaxSize(), 1f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x80000000), Color(0x59000000), Color(0xB3000000)))
            )
        )

        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val short = maxHeight < 460.dp
        val toolButtons: @Composable () -> Unit = {
                        Box {
                            SideButton(Icons.Filled.UploadFile, stringResource(R.string.lyr_import_title), active = state.lyricsCustom, busy = false) {
                                if (state.lyricsCustom) importMenu = true else pickLyrics()
                            }
                            DropdownMenu(expanded = importMenu, onDismissRequest = { importMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.lyr_import_replace)) },
                                    leadingIcon = { Icon(Icons.Filled.UploadFile, contentDescription = null) },
                                    onClick = { importMenu = false; pickLyrics() }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.lyr_import_remove), color = Color(0xFFE5534B)) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFE5534B)) },
                                    onClick = { importMenu = false; state.removeCustomLyrics() }
                                )
                            }
                        }
                        LetterButton("A", stringResource(R.string.cd_text_size), active = fontOpen) { fontOpen = !fontOpen }
                        SideButton(Icons.Filled.Translate, stringResource(R.string.cd_translate), active = translateOn, busy = working) {
                            translateOn = !translateOn
                        }
                        SideButton(Icons.Filled.Visibility, stringResource(R.string.lyr_keep_on), active = state.keepScreenOn, busy = false) {
                            state.updateKeepScreenOn(!state.keepScreenOn)
                        }
                        Box {
                            SideButton(Icons.Filled.Tune, stringResource(R.string.cd_adjust), active = false, busy = false) { menu = true }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.lyr_align_left)) },
                                    leadingIcon = { Icon(Icons.Filled.FormatAlignLeft, contentDescription = null) },
                                    trailingIcon = { if (!center) Icon(Icons.Filled.Check, contentDescription = null, tint = ACCENT) },
                                    onClick = { center = false; state.prefs.lyricsCenter = false; menu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.lyr_align_center)) },
                                    leadingIcon = { Icon(Icons.Filled.FormatAlignCenter, contentDescription = null) },
                                    trailingIcon = { if (center) Icon(Icons.Filled.Check, contentDescription = null, tint = ACCENT) },
                                    onClick = { center = true; state.prefs.lyricsCenter = true; menu = false }
                                )
                            }
                        }
        }
        Column(Modifier.fillMaxSize()) {
            // header: collapse, small cover, then title / album / artist (artist in italics)
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassCircle(onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.cd_collapse), tint = White)
                }
                Spacer(Modifier.width(14.dp))
                val coverShape = RoundedCornerShape(13.dp)
                Cover(s, Modifier.size(42.dp).shadow(8.dp, coverShape), px = 128, shape = coverShape)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s?.title ?: "", color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!s?.artist.isNullOrBlank()) {
                        Text(s?.artist.orEmpty(), color = White.copy(alpha = 0.75f), fontStyle = FontStyle.Italic, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (short && hasText) {
                    Spacer(Modifier.width(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { toolButtons() }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (state.lyricsStatus) {
                    LYR_LOADING, LYR_IDLE -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = White) }
                    LYR_SYNCED -> LyricsList(state, texts, translated, center, state.lyricsStyle)
                    LYR_PLAIN -> PlainLyrics(state, translated, center, pickLyrics)
                    else -> LyricsMessage(
                        text = stringResource(if (state.lyricsStatus == LYR_ERROR) R.string.lyrics_error else R.string.lyrics_none),
                        small = if (state.lyricsStatus == LYR_ERROR) state.lyricsError else null,
                        onImport = pickLyrics,
                        onRetry = { state.loadLyrics(state.current, true) }
                    )
                }
            }

            // the player card sits a little higher, with the four round tools underneath it (easy to reach with a thumb)
            PlayerCard(state)
            if (hasText) {
                AnimatedVisibility(
                    visible = fontOpen,
                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                ) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
                        FontSizeBar(state.lyricsLevel) { state.updateLyricsLevel(it) }
                    }
                }
                if (!short) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.widthIn(max = 660.dp).fillMaxWidth().padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 18.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) { toolButtons() }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                }
            } else {
                Spacer(Modifier.height(10.dp))
            }
        }
        }
    }
}

/** The soft round button of the desktop lyrics screen: white at 16%. */
@Composable
private fun GlassCircle(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(42.dp).bounceClick(onClick = onClick).clip(CircleShape).background(Color(0x29FFFFFF)),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** A rounded pill button: filled with the accent colour, or soft white. */
@Composable
private fun Pill(label: String, icon: ImageVector?, accent: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.height(42.dp).bounceClick(onClick = onClick).clip(RoundedCornerShape(22.dp))
            .background(if (accent) ACCENT else Color(0x29FFFFFF)).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = if (accent) ON_ACCENT else White, modifier = Modifier.size(18.dp))
        Text(label, color = if (accent) ON_ACCENT else White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** "No lyrics" / "can't reach the service": the text, then pills to import your own file or try again. */
@Composable
private fun LyricsMessage(text: String, small: String?, onImport: () -> Unit, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(30.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text, color = White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
        if (!small.isNullOrBlank()) {
            Text(small, color = White.copy(alpha = 0.6f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
        Text(
            stringResource(R.string.lyr_import_hint),
            color = White.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp).widthIn(max = 360.dp)
        )
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(stringResource(R.string.lyr_import), Icons.Filled.UploadFile, true, onImport)
            Pill(stringResource(R.string.lyrics_retry), null, false, onRetry)
        }
    }
}

@Composable
private fun SideButton(icon: ImageVector, description: String, active: Boolean, busy: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (active) White else Color(0x29FFFFFF), tween(200), label = "sideBg")
    Box(
        Modifier.size(44.dp).bounceClick(onClick = onClick).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center
    ) {
        if (busy) {
            CircularProgressIndicator(color = if (active) Color.Black else White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Icon(icon, contentDescription = description, tint = if (active) Color.Black else White, modifier = Modifier.size(22.dp))
        }
    }
}

/** Plain (untimed) lyrics: one block of text that scrolls, with the translation under it. */
@Composable
private fun PlainLyrics(state: PlayerState, translated: List<String>?, center: Boolean, onImport: () -> Unit) {
    val size = 18f * state.lyricsScale
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val side = maxWidth * 0.10f
        Column(
            Modifier.widthIn(max = 720.dp).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = side, end = side, top = 24.dp, bottom = 40.dp)
        ) {
            val align = if (center) TextAlign.Center else TextAlign.Start
            Text(
                state.lyricsPlain.trim(),
                color = White, fontSize = size.sp, lineHeight = (size * 1.55f).sp, fontWeight = FontWeight.Bold,
                textAlign = align, modifier = Modifier.fillMaxWidth()
            )
            if (translated != null) {
                val ts = size * 0.8f
                Text(
                    translated.joinToString("\n"),
                    color = White.copy(alpha = 0.75f), fontSize = ts.sp, lineHeight = (ts * 1.55f).sp, fontWeight = FontWeight.Bold,
                    textAlign = align, modifier = Modifier.fillMaxWidth().padding(top = (ts * 1.4f).dp)
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.Center) {
                Pill(stringResource(R.string.lyr_import), Icons.Filled.UploadFile, true, onImport)
            }
        }
    }
}

/** Timed lyrics: the line being sung is big and bright, the others shrink, dim and blur with distance. */
@Composable
private fun LyricsList(state: PlayerState, texts: List<String>, translated: List<String>?, center: Boolean, style: Int) {
    val lines = state.lyricLines
    val listState = rememberLazyListState()
    // only changes when the sung line changes, so the list is not redrawn on every position tick
    val idx by remember(lines) { derivedStateOf { lines.indexOfLast { it.timeMs <= state.positionMs + 120L } } }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(idx) {
        if (idx >= 0) {
            if (placed) listState.animateScrollToItem(idx) else listState.scrollToItem(idx)
            placed = true
        }
    }
    val align = if (center) TextAlign.Center else TextAlign.Start
    val textScale = state.lyricsScale
    val dens = LocalDensity.current.density
    // Material's default text style has a fixed 24 sp line height, which made big lyrics overlap. Set the spacing from the size.
    val lyricSize = 26f * textScale
    val lyricLineHeight = (lyricSize * 1.3f).sp
    val transSize = lyricSize * 0.56f
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // the current line rests about a third of the way down, like on the desktop; the ends of the list fade out
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().then(
                if (LITE_FX) Modifier   // reduced effects: no fade mask (it needs an extra off-screen layer)
                else Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(0f to Color.Transparent, 0.10f to Color.Black, 0.86f to Color.Black, 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = maxWidth * 0.08f, end = maxWidth * 0.08f, top = maxHeight * 0.34f, bottom = maxHeight * 0.30f + 30.dp)
        ) {
            itemsIndexed(texts) { i, text ->
                val current = i == idx
                val distance = if (idx >= 0) abs(i - idx) else i + 1
                val blurTarget = when (distance) { 0 -> 0f; 1 -> 2f; 2 -> 4f; else -> 6f }
                // The animated values are read inside graphicsLayer (the draw phase), so while a line grows, fades or blurs
                // nothing is recomposed: that keeps the lyrics smooth even on a phone that is working hard.
                val scaleAnim = animateFloatAsState(if (current) 1f else 0.88f, spring(dampingRatio = 0.8f, stiffness = 260f), label = "lineScale")
                val alphaAnim = animateFloatAsState(if (current) 1f else 0.43f, tween(250), label = "lineAlpha")
                val blurAnim = animateFloatAsState(blurTarget, tween(300), label = "lineBlur")
                Column(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val sc = scaleAnim.value
                            scaleX = sc
                            scaleY = sc
                            this.alpha = alphaAnim.value
                            transformOrigin = TransformOrigin(if (center) 0.5f else if (rtl) 1f else 0f, 0.5f)
                            val b = blurAnim.value * dens
                            if (b > 1f && !LITE_FX && Build.VERSION.SDK_INT >= 31) {
                                renderEffect = BlurEffect(b, b, TileMode.Clamp)
                                clip = true
                            } else {
                                renderEffect = null
                                clip = false
                            }
                        }
                        .clickable { lines.getOrNull(i)?.let { state.seek(it.timeMs) } }
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (style == 1 && current && text.isNotBlank()) {
                        // colour sweep: white text, and the accent colour flows through it word by word as the line is sung
                        val startMs = lines.getOrNull(i)?.timeMs ?: 0L
                        val endMs = lines.getOrNull(i + 1)?.timeMs ?: (startMs + 4000L)
                        val raw = ((state.positionMs - startMs).toFloat() / (endMs - startMs).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                        val progress by animateFloatAsState(raw, tween(240, easing = LinearEasing), label = "sweep")
                        val words = text.split(" ")
                        val spot = progress * words.size
                        val sweepText = buildAnnotatedString {
                            words.forEachIndexed { w, word ->
                                val f = (spot - w).coerceIn(0f, 1f)
                                withStyle(SpanStyle(color = lerp(White, ACCENT, f))) { append(word) }
                                if (w < words.size - 1) append(" ")
                            }
                        }
                        Text(
                            sweepText, fontSize = lyricSize.sp, lineHeight = lyricLineHeight, fontWeight = FontWeight.ExtraBold, textAlign = align,
                            style = TextStyle(shadow = Shadow(color = ACCENT.copy(alpha = 0.35f * progress), blurRadius = 24f))
                        )
                    } else {
                        Text(
                            text.ifBlank { "\u266A" }, fontSize = lyricSize.sp, lineHeight = lyricLineHeight, letterSpacing = 0.sp,
                            fontWeight = FontWeight.ExtraBold, color = White, textAlign = align,
                            style = TextStyle(shadow = if (current) Shadow(color = ACCENT.copy(alpha = 0.35f), blurRadius = 24f) else null)
                        )
                    }
                    val t = translated?.getOrNull(i)
                    if (!t.isNullOrBlank()) {
                        Text(
                            t, fontSize = transSize.sp, lineHeight = (transSize * 1.25f).sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold,
                            color = White.copy(alpha = 0.8f), textAlign = align, modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * The floating glass card at the bottom: previous, play / pause, next and the timeline. Like the desktop it is one row
 * when there is room; on a narrow phone the timeline goes on top of the buttons.
 */
@Composable
private fun PlayerCard(state: PlayerState) {
    val haptic = rememberHaptic()
    var drag by remember { mutableStateOf<Float?>(null) }
    val dur = state.durationMs
    val frac = if (dur > 0) (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    val timeColor = Color(0xBFFFFFFF)

    val seekRow: @Composable (Modifier) -> Unit = { mod ->
        Row(mod, verticalAlignment = Alignment.CenterVertically) {
            Text(fmt(state.positionMs), color = timeColor, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 38.dp))
            Slider(
                value = drag ?: frac,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { state.seek((it * dur).toLong()) }
                    drag = null
                },
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                colors = SliderDefaults.colors(thumbColor = ACCENT, activeTrackColor = ACCENT, inactiveTrackColor = Color(0x40FFFFFF))
            )
            Text(fmt(dur), color = timeColor, fontSize = 12.sp, modifier = Modifier.widthIn(min = 38.dp))
        }
    }
    val buttons: @Composable () -> Unit = {
        CardButton(Icons.Filled.SkipPrevious) { state.prev() }
        Box(
            Modifier.padding(horizontal = 6.dp).size(52.dp).bounceClick { haptic(); state.toggle() }.clip(CircleShape).background(ACCENT),
            contentAlignment = Alignment.Center
        ) {
            PlayPauseIcon(state.isPlaying, ON_ACCENT, 28.dp, stringResource(R.string.cd_play_pause))
        }
        CardButton(Icons.Filled.SkipNext) { state.next() }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp), contentAlignment = Alignment.BottomCenter) {
        val wide = maxWidth >= 520.dp
        val shape = RoundedCornerShape(30.dp)
        Box(
            Modifier
                .widthIn(max = 660.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0x9E282834), Color(0x801E1E28))))
                .border(1.dp, Color(0x24FFFFFF), shape)
        ) {
            if (wide) {
                Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    buttons()
                    Spacer(Modifier.width(10.dp))
                    seekRow(Modifier.weight(1f))
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    seekRow(Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        buttons()
                    }
                }
            }
        }
    }
}

@Composable
private fun CardButton(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).bounceClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = White, modifier = Modifier.size(28.dp))
    }
}

/** Finger position on the horizontal track to a size level: left = Small (0), middle = Medium (1), right = Large (2). */
private fun levelFromX(x: Float, width: Float, pad: Float): Int {
    val left = pad
    val right = (width - pad).coerceAtLeast(left + 1f)
    val fraction = ((x - left) / (right - left)).coerceIn(0f, 1f)
    return Math.round(fraction * 2f)
}

/**
 * The text-size bar: a small "a" on the left, a big "A" on the right and a line with three notches between them
 * (Small, Medium, Large). Drag the knob or tap the line; it snaps from notch to notch, resizes the lyrics at once and
 * gives a small tick at each stop. It opens above the round tools when the "A" button is tapped.
 */
@Composable
private fun FontSizeBar(level: Int, onLevel: (Int) -> Unit) {
    val haptic = rememberHaptic()
    val levelNow by rememberUpdatedState(level)
    val knob by animateFloatAsState(level / 2f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "fontKnob")

    fun choose(newLevel: Int) {
        if (newLevel != levelNow) {
            haptic()
            onLevel(newLevel)
        }
    }

    Row(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0x29FFFFFF))
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("a", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        choose(levelFromX(change.position.x, size.width.toFloat(), 14.dp.toPx()))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { off -> choose(levelFromX(off.x, size.width.toFloat(), 14.dp.toPx())) }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val pad = 14.dp.toPx()
                val left = pad
                val right = (size.width - pad).coerceAtLeast(left + 1f)
                val cy = size.height / 2f
                drawLine(Color(0x66FFFFFF), Offset(left, cy), Offset(right, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                for (i in 0..2) drawCircle(Color(0xB3FFFFFF), 2.5.dp.toPx(), Offset(left + (right - left) * i / 2f, cy))
                drawCircle(ACCENT, 9.dp.toPx(), Offset(left + (right - left) * knob, cy))
            }
        }
        Text("A", color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    }
}

/** A round button with a letter in it (the text-size "A"), styled like the icon buttons. */
@Composable
private fun LetterButton(label: String, description: String, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (active) White else Color(0x29FFFFFF), tween(200), label = "letterBg")
    Box(
        Modifier.size(44.dp).bounceClick(onClick = onClick).clip(CircleShape).background(bg).semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) Color.Black else White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}
