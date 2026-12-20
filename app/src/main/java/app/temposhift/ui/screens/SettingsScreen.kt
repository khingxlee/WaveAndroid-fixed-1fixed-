package app.temposhift.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.temposhift.R
import app.temposhift.data.CrashReport
import app.temposhift.player.PlayerState
import app.temposhift.ui.ACCENT
import app.temposhift.ui.BG
import app.temposhift.ui.DIM
import app.temposhift.ui.IS_DARK
import app.temposhift.ui.Line
import app.temposhift.ui.LocalMiniInset
import app.temposhift.ui.PAL_DARK
import app.temposhift.ui.PAL_LIGHT
import app.temposhift.ui.PANEL
import app.temposhift.ui.TEXT
import app.temposhift.ui.bounceClick

private fun labelOf(options: List<Pair<Int, String>>, value: Int): String =
    options.firstOrNull { it.first == value }?.second ?: ""

@Composable
fun SettingsScreen(state: PlayerState, modifier: Modifier, onScan: () -> Unit, onRefresh: () -> Unit, onHelp: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var dialog by remember { mutableStateOf("") }

    fun toast(res: Int) { Toast.makeText(ctx, res, Toast.LENGTH_SHORT).show() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(state.exportJson().toByteArray()) }
                toast(R.string.st_export_done)
            } catch (_: Exception) { toast(R.string.st_import_failed) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                state.importJson(text)
                toast(R.string.st_import_done)
            } catch (_: Exception) { toast(R.string.st_import_failed) }
        }
    }

    // ---- the lists behind each dialog ----
    val seeks = listOf(1 to R.string.sec_1, 2 to R.string.sec_2, 5 to R.string.sec_5, 10 to R.string.sec_10, 15 to R.string.sec_15, 30 to R.string.sec_30)
        .map { it.first to stringResource(it.second) }
    val lyricStyles = listOf(0 to R.string.ls_default, 1 to R.string.ls_sweep).map { it.first to stringResource(it.second) }
    val crash = remember { CrashReport.text(ctx) }
    val version = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (_: Exception) { "" } }
    val fxModes = listOf(0 to R.string.fx_auto, 1 to R.string.fx_full, 2 to R.string.fx_reduced).map { it.first to stringResource(it.second) }
    fun mail(subject: String, body: String) {
        try {
            val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_EMAIL, arrayOf(ctx.getString(R.string.contact_email)))
                .putExtra(Intent.EXTRA_SUBJECT, subject)
                .putExtra(Intent.EXTRA_TEXT, body)
            ctx.startActivity(i)
        } catch (_: Exception) { toast(R.string.no_mail_app) }
    }
    val waves = listOf(0 to R.string.wf_normal, 1 to R.string.wf_animated).map { it.first to stringResource(it.second) }
    val themes = listOf(0 to R.string.th_dark, 1 to R.string.th_light, 2 to R.string.th_system).map { it.first to stringResource(it.second) }
    val minLens = listOf(0 to R.string.opt_none, 15 to R.string.opt_15s, 30 to R.string.opt_30s, 60 to R.string.opt_60s)
        .map { it.first to stringResource(it.second) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                stringResource(R.string.settings),
                fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)
            )
        }
        Line()
        // same groups, in the same order, as the desktop app: Playback, Library, Appearance, Backup, About
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalMiniInset.current)) {
            SectionTitle(R.string.st_playback)
            NavRow(stringResource(R.string.st_seek), labelOf(seeks, state.seekSeconds)) { dialog = "seek" }
            CheckRow(stringResource(R.string.lyr_keep_on), stringResource(R.string.lyr_keep_on_sub), state.keepScreenOn) { state.updateKeepScreenOn(it) }
            NavRow(stringResource(R.string.st_waveform), labelOf(waves, if (state.waveAnimated) 1 else 0)) { dialog = "wave" }
            NavRow(stringResource(R.string.st_battery), stringResource(R.string.st_battery_sub), chevron = false) {
                try { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } catch (_: Exception) { }
            }
            ThinLine()

            SectionTitle(R.string.st_library)
            NavRow(stringResource(R.string.st_min_length), labelOf(minLens, state.minDurationSec)) { dialog = "minLen" }
            CardRow(stringResource(R.string.st_scan), stringResource(R.string.st_scan_sub), onScan)
            CardRow(stringResource(R.string.st_refresh), stringResource(R.string.st_refresh_sub), onRefresh)
            ThinLine()

            SectionTitle(R.string.st_appearance)
            NavRow(stringResource(R.string.st_theme), labelOf(themes, state.themeMode)) { dialog = "theme" }
            CheckRow(stringResource(R.string.st_dark_green), stringResource(R.string.st_dark_green_sub), state.darkGreen) { state.updateDarkGreen(it) }
            CheckRow(stringResource(R.string.st_amoled_black), stringResource(R.string.st_amoled_black_sub), state.amoled) { state.updateAmoled(it) }
            SwatchRow(stringResource(R.string.st_accent_dark), PAL_DARK[state.accentDarkIdx.coerceIn(0, PAL_DARK.lastIndex)]) { dialog = "accentDark" }
            SwatchRow(stringResource(R.string.st_accent_light), PAL_LIGHT[state.accentLightIdx.coerceIn(0, PAL_LIGHT.lastIndex)]) { dialog = "accentLight" }
            NavRow(stringResource(R.string.st_lyrics_style), labelOf(lyricStyles, state.lyricsStyle)) { dialog = "lyricStyle" }
            NavRow(stringResource(R.string.st_effects), labelOf(fxModes, state.effects)) { dialog = "effects" }
            if (Build.VERSION.SDK_INT >= 33) {
                NavRow(stringResource(R.string.st_language), stringResource(R.string.st_language_sub), chevron = false) {
                    try { ctx.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.parse("package:" + ctx.packageName))) } catch (_: Exception) { }
                }
            }
            ThinLine()

            SectionTitle(R.string.st_backup)
            NavRow(stringResource(R.string.st_export), stringResource(R.string.st_export_sub), chevron = false) { exportLauncher.launch("wave-backup.json") }
            NavRow(stringResource(R.string.st_import), stringResource(R.string.st_import_sub), chevron = false) { importLauncher.launch(arrayOf("application/json", "*/*")) }
            ThinLine()

            SectionTitle(R.string.st_about)
            InfoRow(stringResource(R.string.st_version, version), stringResource(R.string.about_text))
            NavRow(stringResource(R.string.st_contact), stringResource(R.string.contact_email), chevron = false) { mail("Wave", "") }
            NavRow(stringResource(R.string.drawer_help), "", chevron = false) { onHelp() }
            if (crash != null) {
                NavRow(stringResource(R.string.st_crash_send), stringResource(R.string.st_crash_send_sub), chevron = false) {
                    mail("Wave crash report", crash)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // ---- dialogs ----
    when (dialog) {
        "seek" -> ChoiceDialog(stringResource(R.string.st_seek), seeks, state.seekSeconds, { state.updateSeek(it) }) { dialog = "" }
        "lyricStyle" -> ChoiceDialog(stringResource(R.string.st_lyrics_style), lyricStyles, state.lyricsStyle, { state.updateLyricsStyle(it) }) { dialog = "" }
        "wave" -> ChoiceDialog(stringResource(R.string.st_waveform), waves, if (state.waveAnimated) 1 else 0, { state.updateWaveAnimated(it == 1) }) { dialog = "" }
        "theme" -> ChoiceDialog(stringResource(R.string.st_theme), themes, state.themeMode, { state.updateThemeMode(it) }) { dialog = "" }
        "effects" -> ChoiceDialog(stringResource(R.string.st_effects), fxModes, state.effects, { state.updateEffects(it) }) { dialog = "" }
        "minLen" -> ChoiceDialog(stringResource(R.string.st_min_length), minLens, state.minDurationSec, { state.setMinDuration(it) }) { dialog = "" }
        "accentLight" -> ColorDialog(stringResource(R.string.st_accent_light), PAL_LIGHT, state.accentLightIdx, { state.updateAccentLight(it) }) { dialog = "" }
        "accentDark" -> ColorDialog(stringResource(R.string.st_accent_dark), PAL_DARK, state.accentDarkIdx, { state.updateAccentDark(it) }) { dialog = "" }
        else -> { }
    }
}

@Composable
private fun SectionTitle(res: Int) {
    Text(
        stringResource(res).uppercase(),
        color = ACCENT, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 6.dp)
    )
}

@Composable
private fun ThinLine() {
    Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) { Line() }
}

/** A row that only shows information (no tap). */
@Composable
private fun InfoRow(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        if (subtitle.isNotBlank()) Text(subtitle, color = DIM, fontSize = 14.sp)
    }
}

@Composable
private fun NavRow(title: String, subtitle: String, chevron: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) Text(subtitle, color = DIM, fontSize = 14.sp)
        }
        if (chevron) Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = DIM)
    }
}

@Composable
private fun CheckRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) Text(subtitle, color = DIM, fontSize = 14.sp)
        }
        Spacer(Modifier.width(12.dp))
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = ACCENT, uncheckedColor = DIM, checkmarkColor = if (IS_DARK) BG else Color.White)
        )
    }
}

@Composable
private fun SwatchRow(title: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(color).border(2.dp, DIM.copy(alpha = 0.6f), RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(12.dp))
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = DIM)
    }
}

/** Rounded outlined card used for Scan and Refresh library. */
@Composable
private fun CardRow(title: String, subtitle: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .bounceClick(onClick = onClick)
            .clip(shape)
            .background(PANEL)
            .border(1.dp, DIM.copy(alpha = 0.3f), shape)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = DIM, fontSize = 15.sp)
    }
}
