package com.app.sharebite.ui.screens.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.sharebite.R
import com.app.sharebite.ui.theme.Epilogue
import com.app.sharebite.ui.theme.Manrope

private val WelcomeBg = Color(0xFFFEF7FF)
private val WelcomePurple = Color(0xFF59317E)
private val WelcomeDarkPurple = Color(0xFF411866)
private val WelcomeText = Color(0xFF1E1A23)
private val WelcomeMuted = Color(0xFF4B444F)
private val WelcomeLavender = Color(0xFFE9DFF1)
private val WelcomeGold = Color(0xFFFFDF93)

@Suppress("UNUSED_PARAMETER")
@Composable
fun WelcomeScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    // Keep the existing AppNavHost contract: first action = register, second = login.
    val register = actions.getOrNull(0)?.second
    val login = actions.getOrNull(1)?.second

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WelcomeBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WelcomeBrand()
        Spacer(Modifier.height(12.dp))
        WelcomeHero()
        Spacer(Modifier.height(12.dp))

        WelcomeTextLabel(
            "Berbagi Makanan,", 26, 34, WelcomeText,
            FontWeight.Bold, Epilogue, -0.65f, TextAlign.Center,
            Modifier.fillMaxWidth()
        )
        WelcomeTextLabel(
            "Berbagi Kebaikan.", 26, 34, WelcomePurple,
            FontWeight.Bold, Epilogue, -0.65f, TextAlign.Center,
            Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(7.dp))
        WelcomeTextLabel(
            "Makanan berlebihmu bisa berarti bagi orang lain.\n" +
                    "Selamatkan makanan layak konsumsi dan bantu\n" +
                    "sesama di sekitarmu.",
            14, 22.75f, WelcomeMuted, align = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WelcomeChip("100% Gratis", R.drawable.sb_welcome_free,
                WelcomeLavender, Color(0xFF686271))
            WelcomeChip("Komunitas Peduli", R.drawable.sb_welcome_heart,
                WelcomeGold, Color(0xFF241A00))
        }
        Spacer(Modifier.height(8.dp))
        WelcomeChip("Kurangi Food Waste", R.drawable.sb_welcome_recycle,
            Color(0xFFE8DFED), WelcomeMuted)
        Spacer(Modifier.height(28.dp))
        WelcomeAction("Mulai Sekarang", WelcomePurple, Color.White,
            showArrow = true, onClick = register)
        Spacer(Modifier.height(12.dp))
        WelcomeAction("Sudah Punya Akun? Masuk", WelcomeLavender, WelcomeDarkPurple,
            showArrow = false, onClick = login)
    }
}

@Composable
private fun WelcomeBrand() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().shadow(1.dp, CircleShape)
                .background(Color(0xFFF9F0FF), CircleShape),
                contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.sb_welcome_logo), "Logo ShareBite",
                    Modifier.size(56.dp), contentScale = ContentScale.Fit)
            }
            Box(Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp)
                .size(24.dp).shadow(1.dp, CircleShape)
                .background(WelcomeGold, CircleShape), contentAlignment = Alignment.Center) {
                WelcomeIcon(R.drawable.sb_welcome_brand_badge, 14)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WelcomeTextLabel("ShareBite", 22, 28, WelcomeDarkPurple,
                FontWeight.Bold, Epilogue, -0.55f)
            Spacer(Modifier.width(4.dp))
            Box(Modifier.size(8.dp).background(Color(0xFFCFA62B), CircleShape))
        }
        Spacer(Modifier.height(2.dp))
        WelcomeTextLabel("GERAKAN BERBAGI RASA", 12, 16, Color(0xFF625C6A),
            FontWeight.SemiBold, Manrope, 0.3f)
    }
}

@Composable
private fun WelcomeHero() {
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.fillMaxWidth().height(208.dp).shadow(1.dp, shape).clip(shape)
        .background(Color(0xFFF4EBF9))) {
        Image(painterResource(R.drawable.sb_welcome_hero), "Komunitas berbagi makanan",
            Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to WelcomePurple.copy(alpha = 0f),
            0.5f to WelcomePurple.copy(alpha = 0.30f),
            1f to WelcomePurple.copy(alpha = 0.90f)
        )))
        Row(Modifier.align(Alignment.TopStart).padding(12.dp)
            .shadow(1.dp, CircleShape).background(Color.White.copy(alpha = 0.90f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            WelcomeIcon(R.drawable.sb_welcome_leaf, 16)
            Spacer(Modifier.width(6.dp))
            WelcomeTextLabel("3.8k+ Porsi Diselamatkan", 10, 14, WelcomeText,
                FontWeight.Bold, Manrope, 0.4f)
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(8.dp))
            .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(WelcomeLavender, CircleShape),
                contentAlignment = Alignment.Center) {
                WelcomeIcon(R.drawable.sb_welcome_handshake, 22)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WelcomeTextLabel("Dapur Tetangga Aktif", 12, 16, WelcomeText,
                        FontWeight.Bold, Manrope, 0.24f)
                    Spacer(Modifier.width(4.dp))
                    WelcomeIcon(R.drawable.sb_welcome_verified, 14)
                }
                WelcomeTextLabel("Tersambung langsung di sekeliling wilayahmu",
                    12, 16, WelcomeMuted)
            }
        }
    }
}

@Composable
private fun WelcomeChip(text: String, icon: Int, bg: Color, fg: Color) {
    Row(Modifier.background(bg, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        WelcomeIcon(icon, 15)
        Spacer(Modifier.width(6.dp))
        WelcomeTextLabel(text, 10, 14, fg, FontWeight.SemiBold, Manrope, 0.4f)
    }
}

@Composable
private fun WelcomeAction(text: String, bg: Color, fg: Color,
                          showArrow: Boolean, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().height(52.dp)
            .then(if (showArrow) Modifier.shadow(4.dp, shape) else Modifier)
            .clip(shape).background(bg)
            .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        WelcomeTextLabel(text, 14, 20, fg, FontWeight.SemiBold, Manrope, 0.14f)
        if (showArrow) {
            Spacer(Modifier.width(8.dp))
            WelcomeIcon(R.drawable.sb_welcome_arrow, 20)
        }
    }
}

@Composable
private fun WelcomeIcon(res: Int, size: Int) {
    Image(painterResource(res), contentDescription = null,
        modifier = Modifier.size(size.dp), contentScale = ContentScale.Fit)
}

// Float line-height overload for the Figma 22.75 px paragraph.
@Composable
private fun WelcomeTextLabel(
    text: String, size: Int, line: Int, color: Color,
    weight: FontWeight = FontWeight.Normal, family: FontFamily = Manrope,
    tracking: Float = 0f, align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) = WelcomeTextLabel(text, size, line.toFloat(), color, weight, family, tracking, align, modifier)

@Composable
private fun WelcomeTextLabel(
    text: String, size: Int, line: Float, color: Color,
    weight: FontWeight = FontWeight.Normal, family: FontFamily = Manrope,
    tracking: Float = 0f, align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    Text(text = text, modifier = modifier, style = TextStyle(
        color = color, fontFamily = family, fontWeight = weight,
        fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp,
        textAlign = align, platformStyle = PlatformTextStyle(includeFontPadding = false)
    ))
}
