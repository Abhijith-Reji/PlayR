package com.playr.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playr.com.data.LibraryTitle
import com.playr.com.data.PreferenceStore

@Composable
internal fun SearchScreen(
    query: String,
    titles: List<LibraryTitle>,
    preferenceStore: PreferenceStore,
    progressVersion: Int,
    metadataVersion: Int,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenTitle: (LibraryTitle) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg)
            .swipeTabNavigation(
                active = BottomTab.SEARCH,
                onLibrary = onOpenLibrary,
                onSearch = {},
                onSettings = onOpenSettings
            )
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 32.dp, vertical = 30.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(PlayrPanelAlt)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PlayrText)
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PlayrMuted) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = PlayrText)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PlayrAccent,
                        unfocusedBorderColor = PlayrLine,
                        focusedTextColor = PlayrText,
                        unfocusedTextColor = PlayrText,
                        cursorColor = PlayrAccent,
                        focusedContainerColor = PlayrPanelAlt,
                        unfocusedContainerColor = PlayrPanelAlt
                    ),
                    shape = RoundedCornerShape(28.dp),
                    placeholder = { Text("Search", color = PlayrMuted) }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (query.isBlank()) {
                    item {
                        Text("Search your local library", color = PlayrMuted)
                    }
                } else if (titles.isEmpty()) {
                    item {
                        Text("No titles found", color = PlayrMuted)
                    }
                }

                items(titles, key = { it.id }) { title ->
                    SearchResultRow(
                        title = title,
                        progressVersion = progressVersion,
                        metadataVersion = metadataVersion,
                        preferenceStore = preferenceStore,
                        onClick = { onOpenTitle(title) }
                    )
                }
            }
        }

        BottomNavigationBar(
            active = BottomTab.SEARCH,
            onLibrary = onOpenLibrary,
            onSearch = {},
            onSettings = onOpenSettings
        )
    }
}

@Composable
private fun SearchResultRow(
    title: LibraryTitle,
    progressVersion: Int,
    metadataVersion: Int,
    preferenceStore: PreferenceStore,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PosterArt(
            title = title,
            progress = title.bestProgress(preferenceStore),
            metadata = preferenceStore.getMetadata(title.id),
            modifier = Modifier
                .width(58.dp)
                .aspectRatio(0.68f),
            showTitle = false,
            showMeta = false,
            showProgress = false,
            showProgressBar = false
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title.displayTitle,
                color = PlayrText,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${title.mediaType.label} - ${title.subline}",
                color = PlayrMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(modifier = Modifier.size(((progressVersion + metadataVersion) % 1).dp))
    }
}
