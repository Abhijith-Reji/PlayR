package io.github.abhijithreji.playr.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SafMediaScanner(
    private val contentResolver: ContentResolver
) {
    suspend fun scan(
        rootTreeUri: Uri,
        titleOverride: (String) -> String? = { null },
        categoryOverride: (String) -> LibraryCategory? = { null }
    ): List<LibraryTitle> = withContext(Dispatchers.IO) {
        val rootDocumentId = DocumentsContract.getTreeDocumentId(rootTreeUri)
        val rootChildren = listChildren(rootTreeUri, rootDocumentId)
        val titles = mutableListOf<LibraryTitle>()

        rootChildren
            .filter { it.isDirectory }
            .forEach { folder ->
                val videos = collectVideos(rootTreeUri, folder.documentId)
                if (videos.isNotEmpty()) {
                    titles += buildTitle(folder.displayName, folder.uri, videos, folder.lastModifiedMs, titleOverride, categoryOverride)
                }
            }

        rootChildren
            .filter { !it.isDirectory && it.displayName.isSupportedVideoFile() }
            .forEach { video ->
                val parsed = FilenameParser.parse(video.displayName.substringBeforeLast('.', video.displayName), video.displayName)
                val item = video.toVideoItem(parsed)
                val autoCategory = LibraryCategory.MOVIE
                val titleId = video.uri.toString()
                titles += LibraryTitle(
                    id = titleId,
                    displayTitle = titleOverride(titleId) ?: parsed.title,
                    mediaType = MediaType.MOVIE,
                    category = categoryOverride(titleId) ?: autoCategory,
                    videos = listOf(item),
                    addedAtMs = video.lastModifiedMs,
                    sourceUri = video.uri
                )
            }

        titles.sortedBy { it.displayTitle.lowercase() }
    }

    private fun collectVideos(treeUri: Uri, directoryDocumentId: String): List<ScannedDocument> {
        val result = mutableListOf<ScannedDocument>()
        listChildren(treeUri, directoryDocumentId).forEach { child ->
            when {
                child.isDirectory -> result += collectVideos(treeUri, child.documentId)
                child.displayName.isSupportedVideoFile() -> result += child
            }
        }
        return result
    }

    private fun buildTitle(
        folderName: String,
        folderUri: Uri,
        videoDocuments: List<ScannedDocument>,
        folderLastModifiedMs: Long?,
        titleOverride: (String) -> String?,
        categoryOverride: (String) -> LibraryCategory?
    ): LibraryTitle {
        val cleanedFolderName = FilenameParser.cleanTitle(folderName)
        val videos = videoDocuments
            .map { document -> document.toVideoItem(FilenameParser.parse(cleanedFolderName, document.displayName)) }
            .sortedWith(compareBy<VideoItem> { it.parsed.season ?: Int.MAX_VALUE }
                .thenBy { it.parsed.episode ?: Int.MAX_VALUE }
                .thenBy { it.displayName.lowercase() })

        val matchedEpisodes = videos.count { it.parsed.season != null || it.parsed.episode != null }
        val mediaType = if (matchedEpisodes >= 1 || videos.size >= 2) MediaType.SERIES else MediaType.MOVIE
        val autoCategory = if (mediaType == MediaType.SERIES) LibraryCategory.SERIES else LibraryCategory.MOVIE
        val titleId = folderUri.toString()

        return LibraryTitle(
            id = titleId,
            displayTitle = titleOverride(titleId) ?: cleanedFolderName,
            mediaType = mediaType,
            category = categoryOverride(titleId) ?: autoCategory,
            videos = videos,
            addedAtMs = videos.mapNotNull { it.lastModifiedMs }.maxOrNull() ?: folderLastModifiedMs,
            sourceUri = folderUri
        )
    }

    private fun listChildren(treeUri: Uri, parentDocumentId: String): List<ScannedDocument> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE
        )

        val children = mutableListOf<ScannedDocument>()
        contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modifiedIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val sizeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

            while (cursor.moveToNext()) {
                val documentId = cursor.getString(idIndex)
                val displayName = cursor.getString(nameIndex).orEmpty()
                val mimeType = cursor.getString(mimeIndex).orEmpty()
                children += ScannedDocument(
                    documentId = documentId,
                    uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId),
                    displayName = displayName,
                    mimeType = mimeType,
                    lastModifiedMs = cursor.getLongOrNull(modifiedIndex),
                    sizeBytes = cursor.getLongOrNull(sizeIndex)
                )
            }
        }
        return children
    }

    private fun ScannedDocument.toVideoItem(parsed: ParsedFilename): VideoItem =
        VideoItem(
            id = uri.toString(),
            uri = uri,
            displayName = displayName,
            parsed = parsed,
            sizeBytes = sizeBytes,
            lastModifiedMs = lastModifiedMs
        )

    private fun String.isSupportedVideoFile(): Boolean {
        val extension = substringAfterLast('.', "").lowercase()
        return extension in supportedVideoExtensions
    }

    private fun android.database.Cursor.getLongOrNull(index: Int): Long? =
        if (index < 0 || isNull(index)) null else getLong(index).takeIf { it > 0L }

    private data class ScannedDocument(
        val documentId: String,
        val uri: Uri,
        val displayName: String,
        val mimeType: String,
        val lastModifiedMs: Long?,
        val sizeBytes: Long?
    ) {
        val isDirectory: Boolean
            get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
    }

    private companion object {
        val supportedVideoExtensions = setOf("mkv", "mp4", "avi", "mov", "m4v", "ts", "webm")
    }
}
