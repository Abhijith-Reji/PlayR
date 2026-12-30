package io.github.abhijithreji.playr.playback

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import io.github.abhijithreji.playr.data.ExternalVideoApp
import java.io.File

object ExternalPlayerSupport {
    fun findVideoApps(context: Context): List<ExternalVideoApp> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.EMPTY, "video/*")
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        val flags = PackageManager.MATCH_DEFAULT_ONLY
        return context.packageManager
            .queryIntentActivities(intent, flags)
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                ExternalVideoApp(
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    label = info.loadLabel(context.packageManager).toString(),
                    icon = info.loadIcon(context.packageManager)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun buildViewIntent(context: Context, videoUri: Uri, packageName: String? = null): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(videoUri.asShareableUri(context), "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            packageName?.let(::setPackage)
        }

    fun launchSpecific(context: Context, videoUri: Uri, packageName: String): Boolean =
        launch(context, buildViewIntent(context, videoUri, packageName))

    fun launchChooser(context: Context, videoUri: Uri): Boolean {
        val intent = buildViewIntent(context, videoUri)
        val chooser = Intent.createChooser(intent, "Open with")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return launch(context, chooser)
    }

    private fun Uri.asShareableUri(context: Context): Uri =
        if (scheme == "file") {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(requireNotNull(path)))
        } else {
            this
        }

    private fun launch(context: Context, intent: Intent): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
}
