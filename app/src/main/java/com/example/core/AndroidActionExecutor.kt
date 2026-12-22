package com.example.core

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "AndroidActionExecutor"

data class QueryableAppInfo(
    val label: String,
    val packageName: String,
    val category: String,
    val isInstalled: Boolean
)

data class ExecutionResult(
    val success: Boolean,
    val message: String,
    val artifactPath: String? = null
)

class AndroidActionExecutor(private val context: Context) {

    private val knownTargets = listOf(
        Triple("Chrome", "com.android.chrome", "Browser"),
        Triple("Samsung Internet", "com.sec.android.app.sbrowser", "Browser"),
        Triple("Google", "com.google.android.googlequicksearchbox", "Search"),
        Triple("YouTube", "com.google.android.youtube", "Media"),
        Triple("WhatsApp", "com.whatsapp", "Messaging"),
        Triple("Telegram", "org.telegram.messenger", "Messaging"),
        Triple("Facebook", "com.facebook.katana", "Social"),
        Triple("Instagram", "com.instagram.android", "Social"),
        Triple("Photos", "com.google.android.apps.photos", "Media"),
        Triple("Samsung Gallery", "com.sec.android.gallery3d", "Media"),
        Triple("Google Docs", "com.google.android.apps.docs", "Productivity"),
        Triple("Gmail", "com.google.android.gm", "Email"),
        Triple("Maps", "com.google.android.apps.maps", "Navigation"),
        Triple("Settings", "com.android.settings", "System")
    )

    fun getQueryableApps(): List<QueryableAppInfo> {
        val pm = context.packageManager
        return knownTargets.map { (label, pkg, cat) ->
            val installed = try {
                pm.getLaunchIntentForPackage(pkg) != null
            } catch (_: Exception) {
                false
            }
            QueryableAppInfo(label = label, packageName = pkg, category = cat, isInstalled = installed)
        }
    }

    fun launchAppByNameOrPackage(target: String): ExecutionResult {
        val normalized = target.trim().lowercase(Locale.ROOT)
        val match = knownTargets.firstOrNull { (label, pkg, _) ->
            label.lowercase(Locale.ROOT).contains(normalized) ||
                normalized.contains(label.lowercase(Locale.ROOT)) ||
                pkg.lowercase(Locale.ROOT) == normalized
        }

        val packageName = match?.second ?: target.trim()
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                ExecutionResult(true, "Opened ${match?.first ?: packageName}.")
            } else {
                // Fallback for common aliases
                when {
                    "setting" in normalized || "pengaturan" in normalized -> openSettings("main")
                    "browser" in normalized || "chrome" in normalized -> openUrl("https://www.google.com")
                    "youtube" in normalized -> openYouTubeSearch("")
                    else -> ExecutionResult(
                        false,
                        "App '${match?.first ?: target}' is not installed or not declared in package queries."
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "launchApp failed for $target", e)
            ExecutionResult(false, "Could not open $target: ${e.localizedMessage}")
        }
    }

    fun openWebSearch(query: String): ExecutionResult {
        val clean = query.trim()
        if (clean.isEmpty()) return openUrl("https://www.google.com")
        return try {
            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (searchIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(searchIntent)
            } else {
                val url = "https://www.google.com/search?q=${Uri.encode(clean)}"
                val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(viewIntent)
            }
            ExecutionResult(true, "Launched web search for \"$clean\".")
        } catch (e: Exception) {
            Log.e(TAG, "openWebSearch failed", e)
            ExecutionResult(false, "Web search failed: ${e.localizedMessage}")
        }
    }

    fun openUrl(rawUrl: String): ExecutionResult {
        val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutionResult(true, "Opened $url")
        } catch (e: Exception) {
            Log.e(TAG, "openUrl failed", e)
            ExecutionResult(false, "Could not open URL: ${e.localizedMessage}")
        }
    }

    fun openYouTubeSearch(query: String): ExecutionResult {
        val url = if (query.isBlank()) {
            "https://www.youtube.com"
        } else {
            "https://www.youtube.com/results?search_query=${Uri.encode(query.trim())}"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (context.packageManager.getLaunchIntentForPackage("com.google.android.youtube") != null) {
                intent.`package` = "com.google.android.youtube"
            }
            context.startActivity(intent)
            ExecutionResult(true, if (query.isBlank()) "Opened YouTube." else "Searched YouTube for \"$query\".")
        } catch (_: Exception) {
            openUrl(url)
        }
    }

    fun openSettings(category: String): ExecutionResult {
        val norm = category.lowercase(Locale.ROOT)
        val action = when {
            "bluetooth" in norm || "bt" == norm -> Settings.ACTION_BLUETOOTH_SETTINGS
            "wifi" in norm || "wi-fi" in norm || "internet" in norm -> Settings.ACTION_WIFI_SETTINGS
            "display" in norm || "layar" in norm || "screen" in norm -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" in norm || "suara" in norm || "audio" in norm -> Settings.ACTION_SOUND_SETTINGS
            "battery" in norm || "baterai" in norm -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "app" in norm || "aplikasi" in norm -> Settings.ACTION_APPLICATION_SETTINGS
            "notif" in norm -> Settings.ACTION_NOTIFICATION_ASSISTANT_SETTINGS
            "storage" in norm || "penyimpanan" in norm -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            "location" in norm || "lokasi" in norm -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "airplane" in norm || "pesawat" in norm -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return try {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            ExecutionResult(true, "Opened Android Settings ($category).")
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(fallback)
                ExecutionResult(true, "Opened main Android Settings.")
            } catch (e: Exception) {
                ExecutionResult(false, "Could not open Settings: ${e.localizedMessage}")
            }
        }
    }

    fun composeWhatsAppMessage(phoneDigits: String, message: String): ExecutionResult {
        val digits = phoneDigits.filter { it.isDigit() }
        val url = if (digits.isNotEmpty()) {
            "https://wa.me/$digits?text=${Uri.encode(message)}"
        } else {
            "https://api.whatsapp.com/send?text=${Uri.encode(message)}"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutionResult(true, "Opened WhatsApp draft for your manual review and send.")
        } catch (e: Exception) {
            Log.e(TAG, "composeWhatsAppMessage failed", e)
            composeSmsMessage(digits, message)
        }
    }

    fun composeSmsMessage(phone: String, message: String): ExecutionResult {
        return try {
            val uri = Uri.parse("smsto:${Uri.encode(phone.filter { it.isDigit() || it == '+' })}")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutionResult(true, "Opened Messages composer for manual confirmation.")
        } catch (e: Exception) {
            ExecutionResult(false, "Could not open messaging app: ${e.localizedMessage}")
        }
    }

    fun openDialer(phone: String): ExecutionResult {
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutionResult(true, "Opened Phone dialer with $phone.")
        } catch (e: Exception) {
            ExecutionResult(false, "Could not open dialer: ${e.localizedMessage}")
        }
    }

    fun copyToClipboard(label: String, text: String): ExecutionResult {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            val readBack = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            if (readBack == text) {
                ExecutionResult(true, "Copied & verified ${text.length} chars on clipboard.")
            } else {
                ExecutionResult(true, "Clipboard clip submitted (${text.length} chars).")
            }
        } catch (e: Exception) {
            ExecutionResult(false, "Clipboard write failed: ${e.localizedMessage}")
        }
    }

    fun readClipboard(): String {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun saveDocumentLocally(title: String, content: String): ExecutionResult {
        return try {
            val dir = File(context.filesDir, "operator_docs").apply { mkdirs() }
            val safeName = title.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "nova_report" }
                .take(40)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "${safeName}_$stamp.txt")
            file.writeText(content)
            if (!file.exists() || file.length() == 0L) {
                return ExecutionResult(false, "Document write failed: output file is empty.")
            }
            ExecutionResult(
                success = true,
                message = "Saved & verified document: ${file.name} (${file.length()} bytes)",
                artifactPath = file.absolutePath
            )
        } catch (e: Exception) {
            Log.e(TAG, "saveDocumentLocally failed", e)
            ExecutionResult(false, "Failed to save document: ${e.localizedMessage}")
        }
    }

    fun listSavedDocuments(): List<File> {
        val dir = File(context.filesDir, "operator_docs")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
    }

    fun listEditedPhotos(): List<File> {
        val dir = File(context.filesDir, "edited_photos")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
    }

    fun deleteLocalArtifact(path: String): ExecutionResult {
        return try {
            val target = File(path).canonicalFile
            val allowedDocs = File(context.filesDir, "operator_docs").canonicalFile
            val allowedPhotos = File(context.filesDir, "edited_photos").canonicalFile
            if (!target.path.startsWith(allowedDocs.path) && !target.path.startsWith(allowedPhotos.path)) {
                return ExecutionResult(false, "Blocked: path outside operator workspace.")
            }
            if (target.delete()) {
                ExecutionResult(true, "Deleted ${target.name}.")
            } else {
                ExecutionResult(false, "File could not be deleted.")
            }
        } catch (e: Exception) {
            ExecutionResult(false, "Delete failed: ${e.localizedMessage}")
        }
    }

    fun shareFile(file: File, mimeType: String): ExecutionResult {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Share ${file.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            ExecutionResult(true, "Opened share sheet for ${file.name}.")
        } catch (e: Exception) {
            ExecutionResult(false, "Share failed: ${e.localizedMessage}")
        }
    }

    fun editImageWithExternalApp(file: File): ExecutionResult {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(uri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Open in Photo Editor").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            ExecutionResult(true, "Opened ${file.name} in external editor.")
        } catch (e: Exception) {
            ExecutionResult(false, "Could not open image editor: ${e.localizedMessage}")
        }
    }

    /**
     * Real bitmap editor for Task C: renders a styled caption overlay onto a photo and saves PNG.
     */
    fun renderTextOverlayOnPhoto(source: Bitmap, overlayText: String): ExecutionResult {
        return try {
            val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(mutable)
            val width = mutable.width.toFloat()
            val height = mutable.height.toFloat()

            val textSize = (width * 0.055f).coerceIn(28f, 96f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                this.textSize = textSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val marginH = width * 0.06f
            val bannerHeight = textSize * 2.2f
            val bottomPadding = height * 0.05f
            val rect = RectF(
                marginH,
                height - bottomPadding - bannerHeight,
                width - marginH,
                height - bottomPadding
            )

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(195, 7, 9, 15)
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (width * 0.004f).coerceAtLeast(3f)
                color = Color.rgb(51, 224, 198)
            }
            canvas.drawRoundRect(rect, 28f, 28f, bgPaint)
            canvas.drawRoundRect(rect, 28f, 28f, strokePaint)

            val textY = rect.centerY() - ((paint.descent() + paint.ascent()) / 2f)
            val cleanText = overlayText.trim().take(60)
            canvas.drawText(cleanText, rect.centerX(), textY, paint)

            val dir = File(context.filesDir, "edited_photos").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(dir, "nova_edit_$stamp.png")
            FileOutputStream(outFile).use { fos ->
                mutable.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            if (!outFile.exists() || outFile.length() == 0L) {
                return ExecutionResult(false, "Edited photo save failed: file is empty.")
            }
            ExecutionResult(
                success = true,
                message = "Saved & verified edited photo: ${outFile.name} (${outFile.length() / 1024} KB)",
                artifactPath = outFile.absolutePath
            )
        } catch (e: Exception) {
            Log.e(TAG, "renderTextOverlayOnPhoto failed", e)
            ExecutionResult(false, "Image editing failed: ${e.localizedMessage}")
        }
    }
}
