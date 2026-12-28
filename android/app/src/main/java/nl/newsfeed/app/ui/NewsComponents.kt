package nl.newsfeed.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.ui.theme.GlassCard
import nl.newsfeed.app.ui.theme.LocalThemeMode
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald
import nl.newsfeed.app.ui.theme.ThemeMode
import nl.newsfeed.app.ui.theme.categoryAccent

private val HeroScrim = Brush.verticalGradient(
    0f to Color(0x18000000),
    0.35f to Color(0x45030712),
    1f to Color(0xF2020612),
)

@Composable
fun SourceBadge(
    source: String,
    accentColor: Color? = null,
    onDark: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isX = source.startsWith("X · ")
    val baseAccent = when {
        isX -> SignalAmber
        accentColor != null -> accentColor
        else -> MaterialTheme.colorScheme.primary
    }
    val bg = if (onDark) baseAccent.copy(alpha = 0.28f) else baseAccent.copy(alpha = 0.16f)
    val fg = if (onDark) Color.White else baseAccent
    val display = if (isX) "𝕏 ${source.removePrefix("X · ")}" else source
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(0.75.dp, baseAccent.copy(alpha = if (onDark) 0.6f else 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
    ) {
        Text(
            text = display.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.4.sp),
            color = fg,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CorroborationBadge(count: Int, onDark: Boolean = false, modifier: Modifier = Modifier) {
    if (count <= 1) return
    val bg = if (onDark) Color(0x4D10B981) else SignalEmerald.copy(alpha = 0.16f)
    val fg = if (onDark) Color(0xFFA7F3D0) else SignalEmerald
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = "✓ $count bronnen",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun TranslatedPill(onDark: Boolean = false, label: String = "NL", modifier: Modifier = Modifier) {
    val bg = if (onDark) Color(0x45F59E0B) else SignalAmber.copy(alpha = 0.16f)
    val fg = if (onDark) Color(0xFFFDE68A) else SignalAmber
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = fg,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun HeroStoryCard(
    article: NewsArticle,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = LocalThemeMode.current
    val accent = categoryAccent(article.category, mode)
    val title = if (article.showingOriginal) article.originalTitle else article.title
    val timeLabel = remember(article.publishedAtMillis) {
        RelativeTime.formatDutch(article.publishedAtMillis)
    }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(268.dp)
            .clip(shape)
            .border(1.dp, accent.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick),
    ) {
        if (!article.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = article.imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.34f), Color(0xFF0A1120)))),
            )
        }
        Box(Modifier.fillMaxSize().background(HeroScrim))

        // Category badge top-left
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xB8040812))
                .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                article.category.labelNl.uppercase(),
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
            )
        }

        // Top-right bookmark button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xA6040812))
                .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleBookmark),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (article.bookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                contentDescription = "Bewaren",
                tint = if (article.bookmarked) accent else Color.White,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SourceBadge(article.source, accentColor = accent, onDark = true)
                Text(
                    timeLabel,
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                if (article.translated) TranslatedPill(onDark = true)
                else if (article.sourceLanguage == "ar") TranslatedPill(onDark = true, label = "AR")
                CorroborationBadge(article.corroborationCount, onDark = true)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EditorialNewsCard(
    article: NewsArticle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = LocalThemeMode.current
    val accent = categoryAccent(article.category, mode)
    val title = if (article.showingOriginal) article.originalTitle else article.title
    val summary = if (article.showingOriginal) article.originalSummary else article.summary
    val timeLabel = remember(article.publishedAtMillis) {
        RelativeTime.formatDutch(article.publishedAtMillis)
    }

    GlassCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        radius = 20.dp,
        accentBorder = if (article.isNewSinceVisit) accent else null,
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SourceBadge(article.source, accentColor = accent)
                    Text(
                        timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (article.isNewSinceVisit) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent),
                        )
                    }
                    if (article.translated) TranslatedPill()
                    else if (article.sourceLanguage == "ar") TranslatedPill(label = "AR")
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = if (article.read) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (summary.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (article.corroborationCount > 1) {
                    Spacer(Modifier.height(7.dp))
                    CorroborationBadge(article.corroborationCount)
                }
            }
            if (!article.imageUrl.isNullOrBlank()) {
                Spacer(Modifier.width(12.dp))
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
    }
}

@Composable
fun ShimmerFeed(modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShimmerBlock(Modifier.fillMaxWidth().height(252.dp), RoundedCornerShape(24.dp))
        repeat(4) {
            ShimmerBlock(Modifier.fillMaxWidth().height(106.dp), RoundedCornerShape(20.dp))
        }
    }
}

@Composable
fun ShimmerBlock(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerShift",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
    val highlight = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.90f)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift - 300f, 0f),
                    end = Offset(shift, 300f),
                ),
            ),
    )
}
