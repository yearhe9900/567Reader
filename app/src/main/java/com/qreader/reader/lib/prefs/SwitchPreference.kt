package com.qreader.reader.lib.prefs

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceViewHolder
import androidx.preference.SwitchPreferenceCompat
import com.kyant.shapes.Capsule
import com.qreader.reader.R
import com.qreader.reader.ui.compose.glass.GlassConfig
import com.qreader.reader.ui.compose.glass.GlassToggleHost
import com.qreader.reader.ui.compose.liquid.LiquidToggle

/**
 * 玻璃态 Switch：有 [GlassToggleHost.backdrop] 时用真玻璃 [LiquidToggle]（与 Web 服务开关同款）；
 * 无采样源（普通 Preference 设置页）时回退为同尺寸静态开关，避免空白。
 */
class SwitchPreference(context: Context, attrs: AttributeSet) :
    SwitchPreferenceCompat(context, attrs) {

    private val isBottomBackground: Boolean
    private var onLongClick: ((preference: SwitchPreference) -> Boolean)? = null

    init {
        layoutResource = R.layout.view_preference
        widgetLayoutResource = R.layout.view_glass_toggle
        val typedArray = context.obtainStyledAttributes(attrs, R.styleable.Preference)
        isBottomBackground = typedArray.getBoolean(R.styleable.Preference_isBottomBackground, false)
        typedArray.recycle()
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        Preference.bindView<ComposeView>(
            context, holder, icon, title, summary,
            widgetLayoutResource,
            R.id.glass_toggle,
            isBottomBackground = isBottomBackground
        )
        val composeView = holder.findViewById(R.id.glass_toggle) as? ComposeView
        composeView?.apply {
            // 策略只设一次：重复 setViewCompositionStrategy 可能销毁在用组合，
            // 表现为滑动复用后点击无按压动画。
            if (getTag(R.id.glass_toggle) != true) {
                setTag(R.id.glass_toggle, true)
                // RecyclerView 复用：detach 销毁组合，attach 时由 ComposeView
                // 按已 setContent 的 content 自动重建；不要再挂 attach 监听二次 setContent。
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            }
            bindToggleContent(this)
        }
        super.onBindViewHolder(holder)
        onLongClick?.let { listener ->
            holder.itemView.setOnLongClickListener {
                listener.invoke(this)
            }
        }
    }

    private fun bindToggleContent(composeView: ComposeView) {
        composeView.setContent {
            // 用 Compose State 镜像 isChecked，保证点击后 snapshotFlow 能观察到变化
            val checkedState = remember { mutableStateOf(isChecked) }
            SideEffect { checkedState.value = isChecked }
            SwitchToggleContent(
                isChecked = { checkedState.value },
                onCheckedChange = { checked ->
                    checkedState.value = checked
                    if (isChecked != checked) {
                        isChecked = checked
                    }
                },
                backdrop = GlassToggleHost.backdrop,
                isLightTheme = GlassToggleHost.isLightTheme,
            )
        }
    }

    fun onLongClick(listener: (preference: SwitchPreference) -> Boolean) {
        onLongClick = listener
    }
}

@Composable
private fun SwitchToggleContent(
    isChecked: () -> Boolean,
    onCheckedChange: (Boolean) -> Unit,
    backdrop: com.kyant.backdrop.Backdrop?,
    isLightTheme: Boolean,
) {
    if (backdrop != null) {
        LiquidToggle(
            selected = isChecked,
            onSelect = onCheckedChange,
            backdrop = backdrop,
            isLightTheme = isLightTheme,
        )
    } else {
        FlatToggle(
            selected = isChecked,
            onSelect = onCheckedChange,
            isLightTheme = isLightTheme,
        )
    }
}

/** 无 backdrop 时的开关：尺寸/配色仍走 [GlassConfig]；补上滑块位移动画，避免「点击无动画」。 */
@Composable
private fun FlatToggle(
    selected: () -> Boolean,
    onSelect: (Boolean) -> Unit,
    isLightTheme: Boolean,
) {
    var checked by remember { mutableStateOf(selected()) }
    SideEffect { checked = selected() }
    val fraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "flatToggle",
    )
    val track = lerpColor(
        GlassConfig.toggleTrackColor(isLightTheme),
        GlassConfig.toggleAccentColor(isLightTheme),
        fraction,
    )
    val thumbTravel = GlassConfig.toggleWidth - GlassConfig.toggleHeight
    Box(
        modifier = Modifier
            .size(GlassConfig.toggleWidth, GlassConfig.toggleHeight)
            .clip(Capsule())
            .background(track)
            .semantics { role = Role.Switch }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                checked = !checked
                onSelect(checked)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    translationX = thumbTravel.toPx() * fraction
                }
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t,
    )
}
