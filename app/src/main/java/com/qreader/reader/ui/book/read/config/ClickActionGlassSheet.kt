package com.qreader.reader.ui.book.read.config

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.qreader.reader.R
import com.qreader.reader.constant.PreferKey
import com.qreader.reader.help.config.AppConfig
import com.qreader.reader.help.config.ReadBookConfig
import com.qreader.reader.lib.dialogs.selector
import com.qreader.reader.ui.compose.glass.GlassConfig
import com.qreader.reader.utils.ColorUtils
import com.qreader.reader.utils.putPrefInt

/**
 * 点击区域设置 —— 全屏 3×3 浮层（对齐原版 legado）。
 *
 * 九宫格铺满整屏，格子位置与阅读页实际点击热区一一对应，
 * 所见即所得：点哪格就配置哪一块的动作。
 * 关闭时回写 [AppConfig.detectClickArea]。
 */
@Composable
fun ClickActionGlassSheet(
    backdrop: Backdrop,
    onDismiss: () -> Unit,
) {
    val activity = LocalContext.current as? android.app.Activity ?: return
    val isLightPage = ColorUtils.isColorLight(ReadBookConfig.bgMeanColor)
    val contentColor = GlassConfig.contentColor(isLightPage)
    val accentColor = GlassConfig.toggleAccentColor(isLightPage)

    val actions = remember {
        linkedMapOf(
            -1 to activity.getString(R.string.non_action),
            0 to activity.getString(R.string.menu),
            1 to activity.getString(R.string.next_page),
            2 to activity.getString(R.string.prev_page),
            3 to activity.getString(R.string.next_chapter),
            4 to activity.getString(R.string.previous_chapter),
            5 to activity.getString(R.string.read_aloud_prev_paragraph),
            6 to activity.getString(R.string.read_aloud_next_paragraph),
            7 to activity.getString(R.string.bookmark_add),
            8 to activity.getString(R.string.edit_content),
            9 to activity.getString(R.string.replace_state_change),
            10 to activity.getString(R.string.chapter_list),
            11 to activity.getString(R.string.search_content),
            12 to activity.getString(R.string.sync_book_progress_t),
            13 to activity.getString(R.string.read_aloud_pause_resume),
        )
    }

    var tl by remember { mutableStateOf(actions[AppConfig.clickActionTL]) }
    var tc by remember { mutableStateOf(actions[AppConfig.clickActionTC]) }
    var tr by remember { mutableStateOf(actions[AppConfig.clickActionTR]) }
    var ml by remember { mutableStateOf(actions[AppConfig.clickActionML]) }
    var mc by remember { mutableStateOf(actions[AppConfig.clickActionMC]) }
    var mr by remember { mutableStateOf(actions[AppConfig.clickActionMR]) }
    var bl by remember { mutableStateOf(actions[AppConfig.clickActionBL]) }
    var bc by remember { mutableStateOf(actions[AppConfig.clickActionBC]) }
    var br by remember { mutableStateOf(actions[AppConfig.clickActionBR]) }

    fun pick(preferKey: String, onSet: (String?) -> Unit) {
        activity.selector(
            activity.getString(R.string.select_action),
            actions.values.toList(),
        ) { _, index ->
            val action = actions.keys.toList()[index]
            activity.putPrefInt(preferKey, action)
            onSet(actions[action])
        }
    }

    DisposableEffect(Unit) {
        onDispose { AppConfig.detectClickArea() }
    }

    BackHandler(onBack = onDismiss)

    // 全屏玻璃：模糊正文 + 压暗，格子文字才读得清（纯半透明黑会和正文糊在一起）
    Box(
        Modifier
            .fillMaxSize()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { RoundedCornerShape(0.dp) },
                effects = {
                    if (!AppConfig.isEInkMode) {
                        blur(20f.dp.toPx())
                        colorControls(
                            brightness = 0.78f,
                            saturation = 0.55f,
                        )
                    }
                },
                onDrawSurface = {
                    drawRect(Color.Black.copy(alpha = if (AppConfig.isEInkMode) 0.55f else 0.38f))
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        // 3×3 热区网格：铺满整屏（避开系统栏），与 ReadView 点击分区一致
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            val cells = listOf(
                Triple(tl, PreferKey.clickActionTL) { v: String? -> tl = v },
                Triple(tc, PreferKey.clickActionTC) { v: String? -> tc = v },
                Triple(tr, PreferKey.clickActionTR) { v: String? -> tr = v },
                Triple(ml, PreferKey.clickActionML) { v: String? -> ml = v },
                Triple(mc, PreferKey.clickActionMC) { v: String? -> mc = v },
                Triple(mr, PreferKey.clickActionMR) { v: String? -> mr = v },
                Triple(bl, PreferKey.clickActionBL) { v: String? -> bl = v },
                Triple(bc, PreferKey.clickActionBC) { v: String? -> bc = v },
                Triple(br, PreferKey.clickActionBR) { v: String? -> br = v },
            )
            cells.chunked(3).forEach { row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { (label, key, set) ->
                        ZoneCell(
                            label = label ?: "",
                            contentColor = contentColor,
                            accentColor = accentColor,
                            onClick = { pick(key, set) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        // 顶部提示 + 关闭
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = stringResource(R.string.click_regional_config),
                style = TextStyle(contentColor, 16.sp, fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f),
            )
            BasicText(
                text = "点击格子设置动作 · 点空白关闭",
                style = TextStyle(contentColor.copy(alpha = 0.7f), 12.sp),
            )
            Spacer(Modifier.width(12.dp))
            Icon(
                painter = painterResource(R.drawable.ic_close_with__shadow),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(36.dp)
                    .clip(Capsule())
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .padding(8.dp),
            )
        }
    }
}

/**
 * 全屏网格中的一格：半透明玻璃底 + 动作名。
 * 点击不冒泡到外层关闭逻辑（消费点击）。
 */
@Composable
private fun ZoneCell(
    label: String,
    contentColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, contentColor.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = if (label.isEmpty()) contentColor.copy(alpha = 0.4f)
                else if (label == "无" || label.equals("None", true)) contentColor.copy(alpha = 0.5f)
                else accentColor,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}
