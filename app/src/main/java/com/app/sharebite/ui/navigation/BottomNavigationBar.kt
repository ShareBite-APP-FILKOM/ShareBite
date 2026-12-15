package com.app.sharebite.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.sharebite.R
import com.app.sharebite.ui.theme.Manrope

private data class BottomNavItem(val label: String, val route: String, val icon: Int)
private val bottomNavItems = listOf(
    BottomNavItem("Beranda", Screen.HOME, R.drawable.sb_nav_home),
    BottomNavItem("Aktivitas", Screen.ACTIVITY, R.drawable.sb_nav_activity),
    BottomNavItem("Bagikan", Screen.UPLOAD, R.drawable.sb_nav_add),
    BottomNavItem("Riwayat", Screen.HISTORY, R.drawable.sb_nav_history),
    BottomNavItem("Profil", Screen.PROFILE, R.drawable.sb_nav_profile)
)
private val NavBg = Color(0xFFFEF7FF)
private val NavPurple = Color(0xFF59317E)
private val NavMuted = Color(0xFF4B444F)

@Composable
fun BottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    BottomNavigationBar(currentRoute, onNavigate, activityBadgeCount = 0)
}

@Composable
fun BottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    activityBadgeCount: Int
) {
    Column(Modifier.fillMaxWidth().shadow(4.dp).background(NavBg).navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(80.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            bottomNavItems.forEach { item ->
                val active = currentRoute == item.route ||
                        (item.route == Screen.ACTIVITY && currentRoute == Screen.INCOMING_REQUESTS)
                val upload = item.route == Screen.UPLOAD
                val color = if (active) NavPurple else NavMuted
                Column(Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Tab) { onNavigate(item.route) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (upload) {
                        Box(Modifier.size(44.dp).shadow(5.dp, CircleShape).clip(CircleShape).background(NavPurple), contentAlignment = Alignment.Center) {
                            Image(painterResource(item.icon), contentDescription = null, modifier = Modifier.size(24.dp), colorFilter = ColorFilter.tint(Color.White))
                        }
                    } else {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            Image(painterResource(item.icon), contentDescription = null, modifier = Modifier.size(24.dp), colorFilter = ColorFilter.tint(color))
                            if (item.route == Screen.ACTIVITY && activityBadgeCount > 0) {
                                Box(Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-4).dp).size(16.dp).background(Color(0xFFCFA62B), CircleShape), contentAlignment = Alignment.Center) {
                                    Text(if (activityBadgeCount > 99) "99+" else activityBadgeCount.toString(), color = Color.White, fontSize = 8.sp, fontFamily = Manrope, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(item.label, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 10.sp,
                        lineHeight = 14.sp, letterSpacing = 0.4.sp, color = if (upload) NavMuted else color,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)), maxLines = 1)
                }
            }
        }
    }
}
