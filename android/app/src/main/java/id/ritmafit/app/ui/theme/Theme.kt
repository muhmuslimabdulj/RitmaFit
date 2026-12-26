package id.ritmafit.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object RfColors {
    val BgRoot = Color(0xFF0B0C10)
    val CardDark = Color(0xFF14161E)
    val CardElevated = Color(0xFF191C26)
    val CardSoft = Color(0xFF1B1E29)
    val CardIndigoTop = Color(0xFF191B2C)
    val CardWarmTop = Color(0xFF1E1920)
    val BorderSubtle = Color(0x16FFFFFF)
    val BorderStrong = Color(0x28FFFFFF)

    val Orange = Color(0xFFFF6A1A)
    val OrangeBright = Color(0xFFFF8A3D)
    val OrangeDark = Color(0xFFD94E0F)
    val OrangeSoft = Color(0x24FF6A1A)

    val Purple = Color(0xFF7C5CFF)
    val Violet = Color(0xFFA855F7)
    val IndigoRing = Color(0xFF6E7BFF)
    val PurpleSoft = Color(0x267C5CFF)
    val VioletText = Color(0xFFDDD6FE)

    val TextPrimary = Color(0xFFF5F6FA)
    val TextSecondary = Color(0xFF9CA3B8)
    val TextMuted = Color(0xFF6C7388)

    val Good = Color(0xFF34D399)
    val GoodSoft = Color(0x2134D399)
    val Warn = Color(0xFFFBBF24)
    val WarnSoft = Color(0x24FBBF24)
    val WarnText = Color(0xFFFDE68A)
    val Danger = Color(0xFFF87171)
    val DangerSoft = Color(0x24F87171)
}

private val RitmaFitColorScheme = darkColorScheme(
    primary = RfColors.Orange,
    onPrimary = Color.White,
    secondary = RfColors.Purple,
    onSecondary = Color.White,
    tertiary = RfColors.Violet,
    background = RfColors.BgRoot,
    onBackground = RfColors.TextPrimary,
    surface = RfColors.CardDark,
    onSurface = RfColors.TextPrimary,
    surfaceVariant = RfColors.CardSoft,
    onSurfaceVariant = RfColors.TextSecondary,
    outline = RfColors.BorderSubtle
)

@Composable
fun RitmaFitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RitmaFitColorScheme,
        content = content
    )
}

fun tabularStyle(
    size: Float,
    weight: FontWeight = FontWeight.Normal,
    color: Color = RfColors.TextPrimary,
    letterSpacing: Float = -0.5f
): TextStyle = TextStyle(
    fontSize = size.sp,
    fontWeight = weight,
    color = color,
    letterSpacing = letterSpacing.sp,
    fontFeatureSettings = "tnum"
)

private val BentoCardShape = RoundedCornerShape(22.dp)
private val PillShape = RoundedCornerShape(999.dp)
private val PrimaryButtonShape = RoundedCornerShape(15.dp)
private val SecondaryButtonShape = RoundedCornerShape(13.dp)
private val FormulaBoxShape = RoundedCornerShape(12.dp)
private val NoticeBannerShape = RoundedCornerShape(14.dp)

private val DefaultCardBrush = Brush.verticalGradient(listOf(RfColors.CardElevated, RfColors.CardDark))
private val IndigoCardBrush = Brush.verticalGradient(listOf(RfColors.CardIndigoTop, RfColors.CardDark))
private val WarmCardBrush = Brush.verticalGradient(listOf(RfColors.CardWarmTop, RfColors.CardDark))
private val PrimaryOrangeBrush = Brush.horizontalGradient(listOf(RfColors.OrangeBright, RfColors.OrangeDark))
private val AvatarGradientBrush = Brush.linearGradient(listOf(RfColors.Purple, RfColors.Orange))

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    variant: String = "default", // "default" | "indigo" | "warm"
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgBrush = when (variant) {
        "indigo" -> IndigoCardBrush
        "warm" -> WarmCardBrush
        else -> DefaultCardBrush
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .background(bgBrush)
            .border(1.dp, RfColors.BorderSubtle, BentoCardShape)
            .padding(padding),
        content = content
    )
}

@Composable
fun EyebrowText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = TextStyle(
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.85.sp,
            color = RfColors.TextMuted
        ),
        modifier = modifier
    )
}

@Composable
fun MetricPill(
    text: String,
    bgColor: Color = Color(0x12FFFFFF),
    textColor: Color = RfColors.TextSecondary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = PillShape,
        color = bgColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RfChip(
    label: String,
    selected: Boolean,
    accentPurple: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        selected && accentPurple -> RfColors.PurpleSoft
        selected -> RfColors.OrangeSoft
        else -> Color(0x0DFFFFFF)
    }
    val stroke = when {
        selected && accentPurple -> Color(0x887C5CFF)
        selected -> Color(0x88FF6A1A)
        else -> Color(0x16FFFFFF)
    }
    val txt = when {
        selected && accentPurple -> RfColors.VioletText
        selected -> RfColors.OrangeBright
        else -> RfColors.TextSecondary
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(PillShape)
            .background(bg)
            .border(1.dp, stroke, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = txt,
            maxLines = 1
        )
    }
}

@Composable
fun PrimaryOrangeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .clip(PrimaryButtonShape)
            .background(PrimaryOrangeBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
fun SecondaryDarkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDanger: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = SecondaryButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isDanger) RfColors.DangerSoft else Color(0x12FFFFFF),
            contentColor = if (isDanger) RfColors.Danger else RfColors.TextPrimary
        ),
        border = BorderStroke(1.dp, if (isDanger) Color(0x44F87171) else RfColors.BorderSubtle),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AvatarCircle(initials: String, size: Dp = 30.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(AvatarGradientBrush)
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontSize = (size.value * 0.4).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FormulaBox(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(FormulaBoxShape)
            .background(Color(0x8806070B))
            .border(1.dp, RfColors.BorderSubtle, FormulaBoxShape)
            .padding(11.dp)
    ) {
        Text(
            text = text,
            color = Color(0xFFD0D6EA),
            fontSize = 11.5.sp,
            lineHeight = 16.5.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun NoticeBanner(
    title: String,
    subtitle: String? = null,
    isPurple: Boolean = false,
    icon: (@Composable () -> Unit)? = null
) {
    val bg = if (isPurple) Color(0x1E7C5CFF) else Color(0x17FBBF24)
    val border = if (isPurple) Color(0x4D7C5CFF) else Color(0x3DFBBF24)
    val fg = if (isPurple) RfColors.VioletText else RfColors.WarnText
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoticeBannerShape)
            .background(bg)
            .border(1.dp, border, NoticeBannerShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(8.dp))
        }
        Column {
            Text(text = title, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 17.sp)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, color = fg.copy(alpha = 0.85f), fontSize = 11.5.sp, lineHeight = 15.5.sp)
            }
        }
    }
}
