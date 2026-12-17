package com.advancegaming.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.ui.graphics.luminance

data class AgNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/**
 * প্রিমিয়াম আইওএস-স্টাইল ফ্লোটিং ফ্রস্টেড গ্লাস নেভিগেশন বার (iOS Floating Glassmorphic Nav Bar)
 */
@Composable
fun AgGlassNavigationBar(
    items: List<AgNavItem>,
    currentRoute: String?,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.95f) else Color(0xFFFFFFFF).copy(alpha = 0.98f)
    val glassBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(30.dp),
                    spotColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF2563EB).copy(alpha = 0.20f),
                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.3f) else Color(0xFF1E3A8A).copy(alpha = 0.10f),
                ),
            shape = RoundedCornerShape(30.dp),
            color = glassBg,
            border = BorderStroke(1.5.dp, glassBorder),
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    AgGlassNavItem(
                        item = item,
                        selected = isSelected,
                        isDark = isDark,
                        onClick = { onItemSelected(item.route) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AgGlassNavItem(
    item: AgNavItem,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "nav_scale",
    )

    val activeColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val inactiveColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textColor = if (selected) activeColor else (if (isDark) Color(0xFFE2E8F0) else Color(0xFF475569))

    val pillBg by animateColorAsState(
        targetValue = if (selected) {
            if (isDark) Color(0xFF2563EB).copy(alpha = 0.25f) else Color(0xFFEFF6FF)
        } else Color.Transparent,
        label = "nav_pill_bg",
    )

    val iconColor = if (selected) activeColor else inactiveColor

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .scale(scale)
                .clip(RoundedCornerShape(20.dp))
                .background(pillBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.title,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.title,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
