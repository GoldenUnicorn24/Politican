package de.politican.game.design

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private object Zwischenspeicher : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 1024 / 10).toInt()) { override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 / 1024 }

/** Lädt gebündelte Bilder nebenläufig und speicherschonend. Es gibt keine entfernten Quellen. */
@Composable
fun AssetBild(pfad: String, modifier: Modifier, skala: ContentScale = ContentScale.Crop, text: String? = null) = Geladen(pfad, modifier, skala, text) { c -> c.assets.open(pfad).use { BitmapFactory.decodeStream(it) } }
@Composable
fun DateiBild(pfad: String, modifier: Modifier, skala: ContentScale = ContentScale.Crop, text: String? = null) = Geladen("datei:$pfad", modifier, skala, text) { c -> BitmapFactory.decodeFile(File(File(c.filesDir, "bilder"), pfad).path) }
var synchronLaden = false
@Composable
private fun Geladen(key: String, modifier: Modifier, skala: ContentScale, text: String?, lade: (Context) -> Bitmap?) {
    val c = LocalContext.current; var b by remember(key) { mutableStateOf(Zwischenspeicher.get(key) ?: if (synchronLaden) runCatching { lade(c)?.asImageBitmap() }.getOrNull() else null) }
    if (b == null) LaunchedEffect(key) { b = withContext(Dispatchers.IO) { runCatching { lade(c)?.asImageBitmap() }.getOrNull() }?.also { Zwischenspeicher.put(key, it) } }
    b?.let { Image(it, text, modifier, contentScale = skala) }
}

/** Import eigener Bilder: quadratischer Zuschnitt, höchstens 640 px, nur im privaten App-Speicher. */
object BildImport {
    private const val MAX = 40L * 1024 * 1024
    fun importiere(c: Context, uri: Uri): Result<String> = runCatching {
        val gr = c.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L; require(gr <= MAX) { "Das Bild ist größer als 40 MB." }
        // ImageDecoder beachtet die Drehung der Kamera; ältere Systeme und Formate, die er ablehnt, liest BitmapFactory.
        val b = (if (Build.VERSION.SDK_INT >= 28) runCatching { ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, info, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE; val m = minOf(info.size.width, info.size.height); if (m > 640) d.setTargetSampleSize((m / 640).coerceAtLeast(1)) } }.getOrNull() else null) ?: einfach(c, uri)
        val s = minOf(b.width, b.height); val q = Bitmap.createBitmap(b, (b.width - s) / 2, ((b.height - s) * 0.35).toInt(), s, s); val z = if (s > 640) Bitmap.createScaledBitmap(q, 640, 640, true) else q
        val name = UUID.randomUUID().toString() + ".jpg"; val dir = File(c.filesDir, "bilder").apply { mkdirs() }; File(dir, name).outputStream().use { z.compress(Bitmap.CompressFormat.JPEG, 86, it) }; name
    }.recoverCatching { e -> throw IllegalStateException(if (e is IllegalArgumentException && e.message?.contains("MB") == true) e.message else "Das Bild konnte nicht gelesen werden.") }
    private fun einfach(c: Context, uri: Uri): Bitmap { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, o) }; o.inSampleSize = (minOf(o.outWidth, o.outHeight) / 640).coerceAtLeast(1); o.inJustDecodeBounds = false; return c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, o) } ?: error("Dieses Bildformat wird nicht unterstützt.") }
    fun loesche(c: Context, name: String) { File(File(c.filesDir, "bilder"), name).delete() }
    fun alle(c: Context): List<String> = File(c.filesDir, "bilder").list()?.toList().orEmpty()
}
