package io.github.abhijithreji.playr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class OpenSourceNotice(
    val name: String,
    val license: String,
    val details: String,
    val body: String? = null
)

@Composable
internal fun LicensesScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var bundledNativeNotices by remember { mutableStateOf<List<OpenSourceNotice>>(emptyList()) }
    var expandedName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        bundledNativeNotices = withContext(Dispatchers.IO) {
            runCatching {
                val files = context.assets.list("native-dependencies").orEmpty().sorted()
                files.mapNotNull { fileName ->
                    val text = runCatching {
                        context.assets.open("native-dependencies/$fileName").bufferedReader().use { it.readText() }
                    }.getOrNull() ?: return@mapNotNull null
                    OpenSourceNotice(
                        name = fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' '),
                        license = "Bundled native notice",
                        details = "assets/native-dependencies/$fileName",
                        body = text.take(4_000)
                    )
                }
            }.getOrDefault(emptyList())
        }
    }

    val coreNotices = remember {
        listOf(
            OpenSourceNotice(
                name = "PlayR",
                license = "GPL-3.0",
                details = "Offline-first local video player for Android (io.github.abhijithreji.playr)."
            ),
            OpenSourceNotice(
                name = "nextlib-media3ext (FFmpeg decoders)",
                license = "GPL-3.0",
                details = "Software audio/video decoders via FFmpeg (https://github.com/anilbeesetti/nextlib)."
            ),
            OpenSourceNotice(
                name = "AndroidX Media3",
                license = "Apache-2.0",
                details = "ExoPlayer, UI, DataSource, and MediaSession components (1.10.1)."
            ),
            OpenSourceNotice(
                name = "OkHttp & DNS-over-HTTPS",
                license = "Apache-2.0",
                details = "HTTP client and Cloudflare DNS-over-HTTPS support for optional TMDB metadata (4.12.0)."
            ),
            OpenSourceNotice(
                name = "AndroidX Jetpack (Compose, Room, Lifecycle)",
                license = "Apache-2.0",
                details = "UI toolkit, local SQLite persistence, and MVVM lifecycle components."
            ),
            OpenSourceNotice(
                name = "Kotlin Coroutines",
                license = "Apache-2.0",
                details = "Structured concurrency and reactive Flow streams."
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg)
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PlayrText
                )
            }
            Text(
                text = "Open Source Licenses",
                color = PlayrText,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PlayrPanel)
                        .border(1.dp, PlayrLine, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.",
                        color = PlayrMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            items(coreNotices, key = { "core_${it.name}" }) { notice ->
                NoticeCard(
                    notice = notice,
                    expanded = expandedName == notice.name,
                    onClick = {
                        if (notice.body != null) {
                            expandedName = if (expandedName == notice.name) null else notice.name
                        }
                    }
                )
            }

            if (bundledNativeNotices.isNotEmpty()) {
                item {
                    Text(
                        text = "BUNDLED NATIVE DEPENDENCIES",
                        color = PlayrMuted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                    )
                }
                items(bundledNativeNotices, key = { "native_${it.details}" }) { notice ->
                    NoticeCard(
                        notice = notice,
                        expanded = expandedName == notice.details,
                        onClick = {
                            expandedName = if (expandedName == notice.details) null else notice.details
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeCard(
    notice: OpenSourceNotice,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PlayrPanel)
            .border(1.dp, PlayrLine, RoundedCornerShape(14.dp))
            .clickable(enabled = notice.body != null, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = notice.name,
                color = PlayrText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(PlayrAccent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = notice.license,
                    color = PlayrAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = notice.details,
            color = PlayrMuted,
            style = MaterialTheme.typography.bodySmall
        )
        if (expanded && notice.body != null) {
            Text(
                text = notice.body,
                color = PlayrText.copy(alpha = 0.8f),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
