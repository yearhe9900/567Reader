package com.qreader.reader.ui.main.stats

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qreader.reader.data.appDb
import com.qreader.reader.data.entities.ReadRecord
import com.qreader.reader.help.config.ReadBookConfig
import com.qreader.reader.lib.theme.backgroundColor
import com.qreader.reader.ui.compose.glass.GlassConfig
import com.qreader.reader.utils.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * 阅读统计页面（主界面 tab）。
 *
 * 结构对齐 [com.qreader.reader.ui.main.my.MySettingsScreen]：
 *  - 背景层：固定垂直渐变（pageBg → mid → pageBg），供 MainScreen layerBackdrop 采样；
 *    纯色 blur 后仍是纯色，标题栏/导航栏玻璃会隐形，渐变提供视觉变化让 blur/lens 可见。
 *  - 内容层：可滚动列表叠在渐变之上，不设背景，滚动时文字滑入标题栏下方强化毛玻璃观感。
 */
@Composable
fun StatsScreen() {
    val context = LocalContext.current
    val isLight = ColorUtils.isColorLight(ReadBookConfig.bgMeanColor)
    val contentColor = GlassConfig.contentColor(isLight)
    val accent = GlassConfig.toggleAccentColor(isLight)
    val pageBg = Color(context.backgroundColor)

    data class Stats(
        val totalMs: Long = 0L,
        val todayMs: Long = 0L,
        val weekMs: Long = 0L,
        val monthMs: Long = 0L,
        val bookRank: List<Pair<String, Long>> = emptyList(),
        val recent: List<ReadRecord> = emptyList(),
    )

    val stats by produceState(Stats()) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val weekStart = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = cal.timeInMillis

        val records = withContext(Dispatchers.IO) { appDb.readRecordDao.all }
        val total = records.sumOf { it.readTime }
        val today = records.filter { it.lastRead >= todayStart }.sumOf { it.readTime }
        val week = records.filter { it.lastRead >= weekStart }.sumOf { it.readTime }
        val month = records.filter { it.lastRead >= monthStart }.sumOf { it.readTime }
        val rank = records.groupBy { it.bookName }
            .mapValues { it.value.sumOf { r -> r.readTime } }
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key to it.value }
        val recent = records.sortedByDescending { it.lastRead }.take(20)
        value = Stats(total, today, week, month, rank, recent)
    }

    Box(Modifier.fillMaxSize()) {
        // ── 背景采样层：固定渐变，不随内容滚动（对齐 MySettingsScreen）──
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isLight) listOf(
                            pageBg,
                            GlassConfig.dialogBackdropLightMid,
                            pageBg,
                        ) else listOf(
                            pageBg,
                            GlassConfig.dialogBackdropDarkMid,
                            pageBg,
                        )
                    )
                )
        )

        // ── 内容层：可滚动统计项 ──
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 110.dp,
                        bottom = 88.dp,
                    )
                )
        ) {
            StatCardFull("总阅读时长", formatMs(stats.totalMs), contentColor, accent)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                StatCard("今日", stats.todayMs, contentColor, accent, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                StatCard("本周", stats.weekMs, contentColor, accent, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                StatCard("本月", stats.monthMs, contentColor, accent, Modifier.weight(1f))
            }
            if (stats.bookRank.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                BasicText("阅读排行", style = TextStyle(contentColor.copy(alpha = 0.6f), 13.sp), modifier = Modifier.padding(bottom = 8.dp))
                stats.bookRank.forEachIndexed { idx, item ->
                    val (name, ms) = item
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText("${idx + 1}", style = TextStyle(accent, 14.sp), modifier = Modifier.width(24.dp))
                        BasicText(name, style = TextStyle(contentColor, 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        BasicText(formatMs(ms), style = TextStyle(contentColor.copy(alpha = 0.6f), 12.sp))
                    }
                }
            }
            if (stats.recent.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                BasicText("最近阅读", style = TextStyle(contentColor.copy(alpha = 0.6f), 13.sp), modifier = Modifier.padding(bottom = 8.dp))
                stats.recent.forEach { r ->
                    val rel = DateUtils.getRelativeTimeSpanString(r.lastRead).toString()
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(r.bookName, style = TextStyle(contentColor, 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        BasicText("${formatMs(r.readTime)}  $rel", style = TextStyle(contentColor.copy(alpha = 0.5f), 12.sp))
                    }
                }
            }
            if (stats.totalMs == 0L) {
                Spacer(Modifier.height(80.dp))
                BasicText("暂无阅读记录，开始阅读后自动统计", style = TextStyle(contentColor.copy(alpha = 0.4f), 14.sp), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun StatCardFull(title: String, value: String, contentColor: Color, accent: Color) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(contentColor.copy(alpha = 0.06f))
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        BasicText(title, style = TextStyle(contentColor.copy(alpha = 0.6f), 13.sp))
        Spacer(Modifier.height(4.dp))
        BasicText(value, style = TextStyle(accent, 28.sp, FontWeight.Medium))
    }
}

@Composable
private fun StatCard(title: String, ms: Long, contentColor: Color, accent: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(contentColor.copy(alpha = 0.06f))
            .padding(14.dp),
    ) {
        BasicText(title, style = TextStyle(contentColor.copy(alpha = 0.5f), 12.sp))
        Spacer(Modifier.height(4.dp))
        BasicText(formatMs(ms), style = TextStyle(accent, 18.sp, FontWeight.Medium))
    }
}

private fun formatMs(ms: Long): String {
    if (ms <= 0) return "0分"
    val h = ms / 3_600_000
    val m = (ms % 3_600_000) / 60_000
    return when {
        h > 0 && m > 0 -> "${h}时${m}分"
        h > 0          -> "${h}时"
        m > 0          -> "${m}分"
        else           -> "不到1分"
    }
}
