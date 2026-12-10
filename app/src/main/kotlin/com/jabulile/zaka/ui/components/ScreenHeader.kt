package com.jabulile.zaka.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.jabulile.zaka.ui.theme.GlassSurface

/**
 * The top of every tab, as the design draws it: a small line above (usually
 * the month) and the screen's name in heavy type, with room on the right for
 * the one action that screen has.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = title,
                style = ZakaType.screenTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/** The design's round glass button: 48dp, one line icon. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    GlassSurface(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        shape = CircleShape,
        elevation = 4.dp,
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * The few type styles the design uses that Material's scale has no slot for.
 *
 * The design sets its headline figures in 800 weight with tight tracking; the
 * nearest Material styles are 400 and loose, which is what made the numbers
 * look borrowed from a different app.
 */
object ZakaType {
    /** "Expenses", "Insights": 34, extra bold, pulled in a little. */
    val screenTitle = TextStyle(
        fontFamily = com.jabulile.zaka.ui.theme.Inter,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
    )

    /** "SPENT THIS MONTH": the small capitals above a figure. */
    val overline = TextStyle(
        fontFamily = com.jabulile.zaka.ui.theme.Inter,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
    )

    /** A section's name between panels: "By category", "Today". */
    val section = TextStyle(
        fontFamily = com.jabulile.zaka.ui.theme.Inter,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
    )

    /** A hero figure. Size varies by screen, so it is given at the call. */
    fun figure(size: Int, tracking: Float = -1f) = TextStyle(
        fontFamily = com.jabulile.zaka.ui.theme.Inter,
        fontSize = size.sp,
        lineHeight = (size + 6).sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = tracking.sp,
    )
}
