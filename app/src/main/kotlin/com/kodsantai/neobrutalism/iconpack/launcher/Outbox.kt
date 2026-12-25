package com.kodsantai.neobrutalism.iconpack.launcher

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.core.Component
import com.kodsantai.neobrutalism.iconpack.core.IconEntry
import com.kodsantai.neobrutalism.iconpack.core.MAX_REQUEST_APPS
import com.kodsantai.neobrutalism.iconpack.core.RequestedApp
import com.kodsantai.neobrutalism.iconpack.core.nameRequests
import com.kodsantai.neobrutalism.iconpack.core.requestAppFilter
import com.kodsantai.neobrutalism.iconpack.data.InstalledApp
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val SHARE_SIZE = 512
const val REQUEST_ICON_SIZE = 192

private fun Context.uriFor(file: File): Uri = FileProvider.getUriForFile(this, "$packageName.files", file)

private val KEEP_EXPORTS_MS = TimeUnit.DAYS.toMillis(1)

/** A new folder for one export. Another app may still be reading the last one, so only day-old exports go. */
private fun Context.newExportDir(name: String): File {
    val parent = File(cacheDir, name)
    parent.listFiles()?.forEach {
        if (System.currentTimeMillis() - it.lastModified() > KEEP_EXPORTS_MS) it.deleteRecursively()
    }
    Files.createDirectories(parent.toPath())
    return Files.createTempDirectory(parent.toPath(), "").toFile()
}

private fun Bitmap.writePng(out: OutputStream) {
    // compress() swallows write errors and only returns false.
    if (!compress(Bitmap.CompressFormat.PNG, 100, out)) throw IOException("Could not write PNG")
}

/** @throws IOException when the picture can't be saved, for example because the storage is full */
suspend fun Context.shareIntent(icon: IconEntry, bitmap: Bitmap): Intent {
    val file = withContext(Dispatchers.IO) {
        File(newExportDir("share"), "${icon.drawable}.png").apply { outputStream().use(bitmap::writePng) }
    }
    val uri = uriFor(file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // ClipData gives the share sheet its thumbnail and carries the read grant.
    send.clipData = ClipData.newRawUri(icon.name, uri)
    return Intent.createChooser(send, null)
}

private fun Context.deviceInfo(): String {
    val version = packageManager.getPackageInfo(packageName, 0).versionName
    return getString(R.string.mail_device, version, "${Build.MANUFACTURER} ${Build.MODEL}", Build.VERSION.RELEASE)
}

private fun mailIntent(email: String, subject: String, body: String) = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
    .putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
    .putExtra(Intent.EXTRA_SUBJECT, subject)
    .putExtra(Intent.EXTRA_TEXT, body)

fun Context.contactIntent(email: String): Intent =
    mailIntent(email, getString(R.string.mail_contact_subject), "\n\n---\n${deviceInfo()}")

fun Context.problemIntent(email: String, icon: IconEntry, installed: Component?): Intent = mailIntent(
    email,
    getString(R.string.mail_problem_subject, icon.name),
    getString(
        R.string.mail_problem_body,
        icon.drawable,
        installed?.toString() ?: getString(R.string.mail_not_installed),
    ) + "\n" + deviceInfo(),
)

/** Plain text version of a request, for when there is no mail app. */
fun requestText(apps: List<InstalledApp>) = apps.joinToString("\n") { "${it.label}\n${it.component}\n" }

/**
 * An email with a zip of an appfilter.xml and one PNG per app. Only mail apps can open it, because the
 * selector asks for `mailto:` while the intent itself carries the attachment.
 *
 * @throws IOException when the zip can't be saved, for example because the storage is full
 */
suspend fun Context.requestIntent(
    email: String,
    apps: List<InstalledApp>,
    icon: suspend (Component) -> Bitmap?,
): Intent {
    val chosen = apps.take(MAX_REQUEST_APPS)
    val named = nameRequests(chosen.map { RequestedApp(it.label, it.component) })
    val zip = withContext(Dispatchers.IO) {
        File(newExportDir("request"), "icon_request.zip").also { file ->
            ZipOutputStream(file.outputStream().buffered()).use { out ->
                out.putNextEntry(ZipEntry("appfilter.xml"))
                out.write(requestAppFilter(named).toByteArray())
                for ((app, name) in named) {
                    val bitmap = icon(app.component) ?: continue
                    out.putNextEntry(ZipEntry("$name.png"))
                    bitmap.writePng(out)
                }
            }
        }
    }
    val uri = uriFor(zip)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/zip")
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
        .putExtra(Intent.EXTRA_SUBJECT, resources.getQuantityString(R.plurals.request_subject, chosen.size, chosen.size))
        .putExtra(Intent.EXTRA_TEXT, requestText(chosen))
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    send.selector = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
    return send
}
