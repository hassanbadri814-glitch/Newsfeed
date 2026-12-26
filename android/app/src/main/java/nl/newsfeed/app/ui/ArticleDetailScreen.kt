package nl.newsfeed.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import nl.newsfeed.app.data.NewsArticle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(
    article: NewsArticle,
    clusterMembers: List<NewsArticle> = emptyList(),
    onBack: () -> Unit,
    onToggleOriginal: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val context = LocalContext.current
    val title = if (article.showingOriginal) article.originalTitle else article.title
    val summary = if (article.showingOriginal) article.originalSummary else article.summary

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(article.source) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Terug")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            if (article.bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bewaren",
                        )
                    }
                    IconButton(onClick = { shareArticle(context, article, title) }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Delen")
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
                Box(Modifier.fillMaxWidth().height(240.dp)) {
                    AsyncImage(
                        model = article.imageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                                ),
                            ),
                    )
                }
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceBadge(article.source)
                    Text(
                        RelativeTime.formatDutch(article.publishedAtMillis),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (article.translated) TranslatedPill()
                    CorroborationBadge(article.corroborationCount)
                }
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    article.category.labelNl,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (summary.isNotBlank()) {
                    Text(summary, style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        "Open het volledige artikel bij de bron voor de hele tekst.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (article.translated) {
                    OutlinedButton(onClick = onToggleOriginal) {
                        Icon(Icons.Outlined.Translate, contentDescription = null)
                        Spacer(Modifier.padding(4.dp))
                        Text(if (article.showingOriginal) "Toon Nederlandse vertaling" else "Toon origineel")
                    }
                    if (!article.showingOriginal) {
                        Text(
                            "Origineel: ${article.originalTitle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (clusterMembers.size > 1) {
                    nl.newsfeed.app.ui.theme.GlassCard(modifier = Modifier.fillMaxWidth(), radius = 18.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bronvergelijking", style = MaterialTheme.typography.titleMedium)
                            clusterMembers.forEach { member ->
                                Text("${member.source}: ${member.title}")
                                Text(
                                    "Origineel: ${member.originalTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                nl.newsfeed.app.ui.theme.GlassPillButton(
                    label = "Lees bij de bron",
                    selected = true,
                    modifier = Modifier.fillMaxWidth(),
                ) { openArticle(context, article.link) }
            }
        }
    }
}

fun openArticle(context: android.content.Context, url: String) {
    val uri = Uri.parse(url)
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
