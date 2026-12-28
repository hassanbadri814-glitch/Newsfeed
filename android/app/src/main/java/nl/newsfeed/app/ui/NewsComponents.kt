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
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald

private val HeroScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.38f to Color(0x28040A14),
    1f to Color(0xE8040914),
)

private val HeroFallbackBg = Brush.linearGradient(
    listOf(Color(0xFF0E294A), Color(0xFF0A1428)),
)

@Composable
fun SourceBadge(source: String, onDark: Boolean = false, modifier: Modifier = Modifier) {
    val bg = if (onDark) Color(0x5538BDF8) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val fg = if (onDark) Color(0xFFE0F2FE) else MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = source.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp),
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
    val bg = if (onDark) Color(0x4534D399) else SignalEmerald.copy(alpha = 0.15f)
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
fun TranslatedPill(onDark: Boolean = false, modifier: Modifier = Modifier) {
    val bg = if (onDark) Color(0x40F59E0B) else SignalAmber.copy(alpha = 0.16f)
    val fg = if (onDark) Color(0xFFFDE68A) else SignalAmber
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = "NL",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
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
    val title = if (article.showingOriginal) article.originalTitle else article.title
    val timeLabel = remember(article.publishedAtMillis) {
        RelativeTime.formatDutch(article.publishedAtMillis)
    }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(272.dp)
            .clip(shape)
            .border(1.dp, Color(0x38FFFFFF), shape)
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
            Box(Modifier.fillMaxSize().background(HeroFallbackBg))
        }
        Box(Modifier.fillMaxSize().background(HeroScrim))

        // Top bookmark action
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x99060B16))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleBookmark),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (article.bookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                contentDescription = "Bewaren",
                tint = if (article.bookmarked) SignalCyan else Color.White,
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
                SourceBadge(article.source, onDark = true)
                Text(
                    timeLabel,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                if (article.translated) TranslatedPill(onDark = true)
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
    val title = if (article.showingOriginal) article.originalTitle else article.title
    val summary = if (article.showingOriginal) article.originalSummary else article.summary
    val timeLabel = remember(article.publishedAtMillis) {
        RelativeTime.formatDutch(article.publishedAtMillis)
    }

    GlassCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        radius = 20.dp,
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
                    SourceBadge(article.source)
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
                                .background(SignalCyan),
                        )
                    }
                    if (article.translated) TranslatedPill()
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
                        .size(88.dp)
                        .clip(RoundedCornerShape(14.dp))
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
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val highlight = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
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
