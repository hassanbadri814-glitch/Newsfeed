package nl.newsfeed.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.ui.theme.GlassCard
import nl.newsfeed.app.ui.theme.GlassPillButton
import nl.newsfeed.app.ui.theme.LocalThemeMode
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.categoryAccent

private val DetailScrim = Brush.verticalGradient(listOf(Color.Transparent, Color(0xC0040812)))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(
    article: NewsArticle,
    clusterMembers: List<NewsArticle> = emptyList(),
    hasArabicModel: Boolean = false,
    isDownloadingModel: Boolean = false,
    onDownloadArabic: () -> Unit = {},
    onBack: () -> Unit,
    onToggleOriginal: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val context = LocalContext.current
    val mode = LocalThemeMode.current
    val accent = categoryAccent(article.category, mode)
    val title = if (article.showingOriginal) article.originalTitle else article.title
    val summary = if (article.showingOriginal) article.originalSummary else article.summary
    val timeLabel = remember(article.publishedAtMillis) {
        RelativeTime.formatDutch(article.publishedAtMillis)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = { Text(article.source, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = "Terug")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            if (article.bookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                            contentDescription = "Bewaren",
                            tint = if (article.bookmarked) accent else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(onClick = { shareArticle(context, article, title) }) {
                        Icon(AppIcons.Share, contentDescription = "Delen")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            if (!article.imageUrl.isNullOrBlank()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(238.dp)
                        .clip(RoundedCornerShape(22.dp)),
                ) {
                    AsyncImage(
                        model = article.imageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(Modifier.fillMaxSize().background(DetailScrim))
                }
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceBadge(article.source, accentColor = accent)
                    Text(
                        timeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (article.translated) TranslatedPill()
                    else if (article.sourceLanguage == "ar") TranslatedPill(label = "AR")
                    CorroborationBadge(article.corroborationCount)
                }
                Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    article.category.labelNl.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    summary.ifBlank { "Open het volledige artikel bij de bron voor de hele tekst." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (summary.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                )
                if (article.sourceLanguage == "ar" && !article.translated && !hasArabicModel) {
                    GlassPillButton(
                        label = if (isDownloadingModel) "Arabisch model downloaden…" else "Download Arabisch → NL vertaling",
                        selected = false,
                        accentColor = SignalAmber,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onDownloadArabic,
                    )
                }
                if (article.translated) {
                    OutlinedButton(onClick = onToggleOriginal) {
                        Icon(AppIcons.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (article.showingOriginal) "Toon Nederlandse vertaling" else "Toon origineel")
                    }
                    if (!article.showingOriginal) {
                        Text(
                            "Origineel: ${article.originalTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (clusterMembers.size > 1) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), radius = 18.dp, accentBorder = accent) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bronvergelijking (${clusterMembers.size} bronnen)", style = MaterialTheme.typography.titleMedium)
                            clusterMembers.forEach { member ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${member.source}: ${member.title}", style = MaterialTheme.typography.bodyMedium)
                                    if (member.originalTitle != member.title) {
                                        Text(
                                            member.originalTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                GlassPillButton(
                    label = "Lees bij de bron",
                    selected = true,
                    accentColor = accent,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { openArticle(context, article.link) },
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

fun openArticle(context: android.content.Context, url: String) {
    val trimmed = url.trim()
    val uri = Uri.parse(trimmed)
    val scheme = uri.scheme?.lowercase()
    if (scheme != "https" && scheme != "http") {
        Toast.makeText(context, "Ongeldige of onveilige link", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(context, "Geen browser gevonden om link te openen", Toast.LENGTH_SHORT).show()
        }
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(context, "Kan link niet openen", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun shareArticle(context: android.content.Context, article: NewsArticle, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n${article.link}")
    }
    context.startActivity(Intent.createChooser(intent, "Deel artikel"))
}
