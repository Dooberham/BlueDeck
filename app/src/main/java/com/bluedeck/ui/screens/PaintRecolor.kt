package com.bluedeck.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.bluedeck.R
import com.bluedeck.data.models.Vehicle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Recolors the Ioniq 5 render that ships in the app. No new artwork and no Hyundai images:
 * the blue body pixels are found by hue and saturation, then repainted in the target color
 * while keeping their light and dark shading. Glass, tires, wheels and the silver cladding
 * are untouched. Pearl, metallic and matte finishes come out as plain gloss.
 */
data class PaintSwatch(val name: String, val argb: Int)

val IONIQ5_SWATCHES: List<PaintSwatch> = listOf(
    PaintSwatch("Lucid Blue", 0xFF254A9E.toInt()),
    PaintSwatch("Abyss Black", 0xFF1C1F24.toInt()),
    PaintSwatch("Atlas White", 0xFFE9EBEC.toInt()),
    PaintSwatch("Cyber Gray", 0xFF6C737B.toInt()),
    PaintSwatch("Digital Teal", 0xFF1E6F6A.toInt()),
    PaintSwatch("Gravity Gold", 0xFFB58B4C.toInt()),
    PaintSwatch("Ultimate Red", 0xFFB3202A.toInt())
)

/** Per-vehicle manual choice. Missing = match the car automatically; "stock" = the unmodified render. */
object PaintPrefs {
    private const val FILE = "paint_prefs"
    const val STOCK = "stock"

    fun get(context: Context, vin: String?): String? =
        if (vin.isNullOrBlank()) null
        else context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(vin, null)

    fun set(context: Context, vin: String?, value: String?) {
        if (vin.isNullOrBlank()) return
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().apply {
            if (value == null) remove(vin) else putString(vin, value)
        }.apply()
    }
}

/**
 * Real factory renders, one per 2026 Ioniq 5 color, at the same camera angle. Used in place of the
 * recolor whenever the car's color (or the user's pick) has one. `argb` is a hand-picked swatch for
 * places that draw the paint themselves, such as the top-down status car.
 */
data class PhotoPaint(val key: String, val name: String, val argb: Int, val res: Int)

val IONIQ5_PHOTOS: List<PhotoPaint> = listOf(
    PhotoPaint("cyber_gray", "Cyber Gray", 0xFFB9BCBF.toInt(), R.drawable.ioniq5_photo_cyber_gray),
    PhotoPaint("ecotronic_gray_matte", "Ecotronic Gray Matte", 0xFF5A5B5E.toInt(), R.drawable.ioniq5_photo_ecotronic_gray_matte),
    PhotoPaint("abyss_black", "Abyss Black", 0xFF1E2024.toInt(), R.drawable.ioniq5_photo_abyss_black),
    PhotoPaint("atlas_white", "Atlas White", 0xFFE8E9EA.toInt(), R.drawable.ioniq5_photo_atlas_white),
    PhotoPaint("atlas_white_matte", "Atlas White Matte", 0xFFDEDFDD.toInt(), R.drawable.ioniq5_photo_atlas_white_matte),
    PhotoPaint("sage_silver_matte", "Sage Silver Matte", 0xFFB4C2BB.toInt(), R.drawable.ioniq5_photo_sage_silver_matte),
    PhotoPaint("gravity_gold_matte", "Gravity Gold Matte", 0xFFB3AA98.toInt(), R.drawable.ioniq5_photo_gravity_gold_matte),
    PhotoPaint("lucid_blue", "Lucid Blue", 0xFF4E6E8E.toInt(), R.drawable.ioniq5_photo_lucid_blue),
    PhotoPaint("cosmic_blue", "Cosmic Blue", 0xFF2B4FA8.toInt(), R.drawable.ioniq5_photo_cosmic_blue),
    PhotoPaint("digital_teal", "Digital Teal", 0xFF3F6466.toInt(), R.drawable.ioniq5_photo_digital_teal),
    PhotoPaint("ultimate_red", "Ultimate Red", 0xFF9E1A1E.toInt(), R.drawable.ioniq5_photo_ultimate_red)
)

/** Photo renders are 898 x 468; the charge port sits here in those coordinates. */
const val PHOTO_W = 898f
const val PHOTO_H = 468f
const val PHOTO_PORT_X = 50f
const val PHOTO_PORT_Y = 174f

const val PHOTO_PREFIX = "photo:"

/** Which factory render to show: the user's pick, else a match on the color name the car reports. */
fun photoPaintFor(vehicle: Vehicle?, override: String?): PhotoPaint? {
    if (!isIoniq5Render(vehicle)) return null
    if (override == PaintPrefs.STOCK) return null
    if (override != null) {
        return if (override.startsWith(PHOTO_PREFIX)) IONIQ5_PHOTOS.find { it.key == override.removePrefix(PHOTO_PREFIX) } else null
    }
    val text = listOf(vehicle?.colorName, vehicle?.sapColorCode).joinToString(" ") { it.orEmpty() }.lowercase()
    if (text.isBlank()) return null
    fun has(vararg w: String) = w.any { text.contains(it) }
    val matte = has("matte")
    val key = when {
        has("ecotronic") -> "ecotronic_gray_matte"
        has("cyber") -> "cyber_gray"
        has("sage") || has("silver") -> "sage_silver_matte"
        has("abyss", "black") -> "abyss_black"
        has("atlas", "white") -> if (matte) "atlas_white_matte" else "atlas_white"
        has("gold") -> "gravity_gold_matte"
        has("cosmic") -> "cosmic_blue"
        has("lucid") -> "lucid_blue"
        has("teal", "green") -> "digital_teal"
        has("red") -> "ultimate_red"
        has("gray", "grey") -> if (matte) "ecotronic_gray_matte" else "cyber_gray"
        has("blue") -> "lucid_blue"
        else -> null
    }
    return IONIQ5_PHOTOS.find { it.key == key }
}

/** The color the car reports, as a target paint, or null when it is already blue / unknown. */
fun autoPaintFor(vehicle: Vehicle?): Int? {
    val text = listOf(vehicle?.colorName, vehicle?.sapColorCode).joinToString(" ") { it.orEmpty() }.lowercase()
    if (text.isBlank()) return null
    fun has(vararg words: String) = words.any { text.contains(it) }
    return when {
        has("gold") -> 0xFFB58B4C.toInt()
        has("teal") -> 0xFF1E6F6A.toInt()
        has("white", "atlas") -> 0xFFE9EBEC.toInt()
        has("black", "abyss") -> 0xFF1C1F24.toInt()
        has("gray", "grey", "graphite", "charcoal", "cyber") -> 0xFF6C737B.toInt()
        has("red") -> 0xFFB3202A.toInt()
        has("silver") -> 0xFFB8BCC2.toInt()
        has("orange") -> 0xFFC8591F.toInt()
        has("brown", "bronze") -> 0xFF6B4A33.toInt()
        has("olive", "green") -> 0xFF59614A.toInt()
        else -> null // blue, or a name we do not know: keep the render as shipped
    }
}

/** Resolves the manual choice (or automatic match) to a target color, null meaning the stock render. */
fun resolvePaint(vehicle: Vehicle?, override: String?): Int? = when {
    override == PaintPrefs.STOCK -> null
    photoPaintFor(vehicle, override) != null -> photoPaintFor(vehicle, override)!!.argb
    override?.startsWith(PHOTO_PREFIX) == true -> null
    override != null -> runCatching { android.graphics.Color.parseColor(override) }.getOrNull()
    else -> autoPaintFor(vehicle)
}

fun isIoniq5Render(vehicle: Vehicle?): Boolean =
    vehicle != null && vehicleImageResource(vehicle) == R.drawable.vehicle_ioniq_5_blue

/** The cropped render is 898 x 459 and the charge cable is drawn in these coordinates. */
const val RENDER_W = 898f
const val RENDER_H = 459f

private val cache = object : LruCache<Int, ImageBitmap>(4) {}

private val renderLock = kotlinx.coroutines.sync.Mutex()

suspend fun ioniq5Render(context: Context, target: Int?): ImageBitmap = withContext(Dispatchers.Default) {
    val key = target ?: 0
    cache.get(key)?.let { return@withContext it }
    // Several cabins can ask for the same render at once (Presets shows many); decode it once.
    renderLock.withLock { cache.get(key) ?: ioniq5RenderUncached(context, target, key) }
}

private fun ioniq5RenderUncached(context: Context, target: Int?, key: Int): ImageBitmap {
    val opts = BitmapFactory.Options().apply {
        inScaled = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val src = BitmapFactory.decodeResource(context.resources, R.drawable.vehicle_ioniq_5_blue, opts)
    val canCrop = src.width >= 249 + 898 && src.height >= 80 + 459
    val cropped = if (canCrop) Bitmap.createBitmap(src, 249, 80, 898, 459) else src
    val work = cropped.copy(Bitmap.Config.ARGB_8888, true)
    if (target != null) recolor(work, target, if (canCrop) 249 else 0, if (canCrop) 80 else 0)
    val out = work.asImageBitmap()
    cache.put(key, out)
    return out
}

/**
 * Body panels that carry glare (roof, rear pillar, hood, door, fender, bumper corner, beltline).
 * Colour alone cannot tell glare on paint from the silver cladding, so these are hand-placed.
 * First group is in the 2x zoomed view of the 1290 x 614 source (origin 240,80); second is in source pixels.
 */
private val ZOOM_ZONES = listOf(
    listOf(98 to 308, 135 to 225, 195 to 140, 260 to 105, 325 to 80, 335 to 100, 250 to 180, 205 to 248, 180 to 252, 165 to 310),
    listOf(625 to 35, 900 to 30, 1050 to 45, 1140 to 80, 1100 to 85, 980 to 60, 820 to 70, 640 to 80),
    listOf(185 to 255, 380 to 300, 650 to 370, 690 to 385, 640 to 470, 610 to 560, 560 to 590, 440 to 575, 330 to 545, 225 to 560, 190 to 430),
    listOf(880 to 295, 960 to 265, 1250 to 255, 1500 to 275, 1680 to 330, 1745 to 395, 1500 to 405, 1200 to 395, 940 to 398)
)
private val SOURCE_ZONES = listOf(
    listOf(570 to 215, 690 to 212, 760 to 222, 700 to 285, 690 to 300, 640 to 262, 590 to 258),
    listOf(690 to 295, 780 to 310, 760 to 345, 700 to 345),
    listOf(322 to 208, 440 to 214, 545 to 238, 545 to 260, 430 to 245, 322 to 240)
)

private fun smoothstep(x: Float, e0: Float, e1: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Soft 0..1 mask of the glare zones, `originX/Y` being where this bitmap sits in the 1290 x 614 source. */
private fun zoneMask(w: Int, h: Int, originX: Int, originY: Int): FloatArray {
    val mbmp = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
    val canvas = android.graphics.Canvas(mbmp)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt() }
    fun draw(points: List<Pair<Float, Float>>) {
        val path = android.graphics.Path()
        points.forEachIndexed { idx, (x, y) -> if (idx == 0) path.moveTo(x - originX, y - originY) else path.lineTo(x - originX, y - originY) }
        path.close()
        canvas.drawPath(path, paint)
    }
    ZOOM_ZONES.forEach { z -> draw(z.map { (x, y) -> (240f + x / 2f) to (80f + y / 2f) }) }
    SOURCE_ZONES.forEach { z -> draw(z.map { (x, y) -> x.toFloat() to y.toFloat() }) }
    val bytes = java.nio.ByteBuffer.allocate(w * h)
    mbmp.copyPixelsToBuffer(bytes)
    mbmp.recycle()
    val raw = FloatArray(w * h) { (bytes.get(it).toInt() and 255) / 255f }
    // 5x5 box blur to feather the zone edges
    val out = FloatArray(w * h)
    for (y in 0 until h) for (x in 0 until w) {
        var sum = 0f; var n = 0
        for (dy in -2..2) { val yy = y + dy; if (yy < 0 || yy >= h) continue
            for (dx in -2..2) { val xx = x + dx; if (xx < 0 || xx >= w) continue; sum += raw[yy * w + xx]; n++ } }
        out[y * w + x] = sum / n
    }
    return out
}

private fun recolor(bmp: Bitmap, target: Int, originX: Int, originY: Int) {
    val w = bmp.width
    val h = bmp.height
    val px = IntArray(w * h)
    bmp.getPixels(px, 0, w, 0, 0, w, h)

    // 1. paint weight: how much bluer than any other channel, smooth so no hard edges or patches
    val weight = FloatArray(w * h)
    val lum = FloatArray(w * h)
    val hist = IntArray(256)
    for (i in px.indices) {
        val c = px[i]
        val r = ((c shr 16) and 255) / 255f
        val g = ((c shr 8) and 255) / 255f
        val b = (c and 255) / 255f
        lum[i] = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if ((c ushr 24) < 128) continue
        val chroma = b - max(r, g)
        val q = chroma / max(b, 0.05f)
        val wt = smoothstep(q, 0.10f, 0.35f) * smoothstep(chroma, 0.02f, 0.07f)
        weight[i] = wt
        if (wt > 0.8f) hist[(lum[i] * 255f).toInt().coerceIn(0, 255)]++
    }
    // median luminance of clear paint pixels is the shading reference
    val total = hist.sum()
    var acc = 0
    var refBin = 64
    for (bin in 0..255) { acc += hist[bin]; if (acc >= total / 2) { refBin = bin; break } }
    val ref = max(refBin / 255f, 0.08f)

    // 2. glare zones count as paint too
    val zones = zoneMask(w, h, originX, originY)
    for (i in px.indices) if ((px[i] ushr 24) >= 128) weight[i] = max(weight[i], zones[i])

    // 3. repaint. Blue excess is removed from non-paint pixels so glare stays neutral, shading is kept,
    //    and highlights are compressed so the clearcoat glare does not blow out the colour.
    val tr = ((target shr 16) and 255) / 255f
    val tg = ((target shr 8) and 255) / 255f
    val tb = (target and 255) / 255f
    val glare = 0.3f
    for (i in px.indices) {
        val c = px[i]
        val r = ((c shr 16) and 255) / 255f
        val g = ((c shr 8) and 255) / 255f
        val b = (c and 255) / 255f
        val chroma = b - max(r, g)
        val bn = if (chroma > 0f) b - chroma * 0.95f else b
        val wt = weight[i]
        val kk = (lum[i] / ref).coerceIn(0.05f, 4f)
        val k = if (kk > 1f) 1f + (kk - 1f) * glare * 0.5f else kk.pow(0.85f)
        val hi = ((k - 1f) / 1.2f).coerceIn(0f, 1f) * 0.35f * glare
        fun mix(orig: Float, t: Float): Int {
            val paint = ((t * k).coerceIn(0f, 1f)) * (1f - hi) + hi
            return ((orig * (1f - wt) + paint * wt).coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        }
        px[i] = (c and (0xFF shl 24)) or (mix(r, tr) shl 16) or (mix(g, tg) shl 8) or mix(bn, tb)
    }
    bmp.setPixels(px, 0, w, 0, 0, w, h)
}

// ─── Top-down (bird's-eye) photo, roof removed ─────────────────────────────────

/** Bird's-eye renders are 384 x 794, front of the car at the top, driver on the left. */
const val TOP_W = 384f
const val TOP_H = 794f

data class InteriorOption(val key: String, val name: String, val res: Int)

val IONIQ5_INTERIORS: List<InteriorOption> = listOf(
    InteriorOption("black", "Black", R.drawable.ioniq5_top_interior_black),
    InteriorOption("gray", "Light gray / dark gray", R.drawable.ioniq5_top_interior_gray),
    InteriorOption("green", "Dark green / light gray", R.drawable.ioniq5_top_interior_green)
)

object InteriorPrefs {
    private const val FILE = "paint_prefs"
    private fun key(vin: String) = "$vin#interior"
    fun get(context: Context, vin: String?): String? =
        if (vin.isNullOrBlank()) null
        else context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key(vin), null)
    fun set(context: Context, vin: String?, value: String?) {
        if (vin.isNullOrBlank()) return
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().apply {
            if (value == null) remove(key(vin)) else putString(key(vin), value)
        }.apply()
    }
}

/** The user's interior pick, else a match on the interior color the car reports, else black. */
fun interiorFor(vehicle: Vehicle?, override: String?): InteriorOption {
    IONIQ5_INTERIORS.find { it.key == override }?.let { return it }
    val text = vehicle?.interiorColor.orEmpty().lowercase()
    val key = when {
        text.contains("green") || text.contains("teal") -> "green"
        text.contains("gray") || text.contains("grey") -> if (text.contains("black")) "black" else "gray"
        else -> "black"
    }
    return IONIQ5_INTERIORS.first { it.key == key }
}

private val topCache = object : LruCache<String, ImageBitmap>(3) {}

/** Loads the bird's-eye photo for an interior and paints its (white) body in `paint`. */
suspend fun ioniq5TopRender(context: Context, interior: InteriorOption, paint: Int): ImageBitmap =
    withContext(Dispatchers.Default) {
        val key = "${interior.key}:$paint"
        topCache.get(key)?.let { return@withContext it }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val src = BitmapFactory.decodeResource(context.resources, interior.res, opts)
        val maskBmp = BitmapFactory.decodeResource(context.resources, R.drawable.ioniq5_top_mask, opts)
        val work = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = work.width
        val h = work.height
        val px = IntArray(w * h)
        work.getPixels(px, 0, w, 0, 0, w, h)
        val mpx = IntArray(w * h)
        val mask = if (maskBmp.width == w && maskBmp.height == h) maskBmp
            else Bitmap.createScaledBitmap(maskBmp, w, h, true)
        mask.getPixels(mpx, 0, w, 0, 0, w, h)
        val tr = ((paint shr 16) and 255) / 255f
        val tg = ((paint shr 8) and 255) / 255f
        val tb = (paint and 255) / 255f
        val ref = 0.918f // median luminance of the white body
        for (i in px.indices) {
            val c = px[i]
            val m = ((mpx[i] shr 16) and 255) / 255f
            if (m <= 0.003f || (c ushr 24) < 8) continue
            val r = ((c shr 16) and 255) / 255f
            val g = ((c shr 8) and 255) / 255f
            val b = (c and 255) / 255f
            val k = ((0.2126f * r + 0.7152f * g + 0.0722f * b) / ref).coerceIn(0f, 1.25f)
            val lift = (k - 1f).coerceIn(0f, 1f) * 0.6f
            fun mix(o: Float, t: Float): Int =
                ((o * (1f - m) + (t * k + lift).coerceIn(0f, 1f) * m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            px[i] = (c and (0xFF shl 24)) or (mix(r, tr) shl 16) or (mix(g, tg) shl 8) or mix(b, tb)
        }
        work.setPixels(px, 0, w, 0, 0, w, h)
        val out = work.asImageBitmap()
        topCache.put(key, out)
        out
    }

/** A rectangle in bird's-eye photo pixels (384 x 794). */
/** `matte` swaps the body matte for a panel-specific one (e.g. the tailgate). */
data class TopRegion(val left: Float, val top: Float, val right: Float, val bottom: Float, val matte: Int? = null)

private val matteCache = HashMap<Int, Pair<Int, FloatArray>>()

private fun topMask(context: Context, res: Int = R.drawable.ioniq5_top_mask): Pair<Int, FloatArray> {
    matteCache[res]?.let { return it }
    val opts = BitmapFactory.Options().apply {
        inScaled = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bmp = BitmapFactory.decodeResource(context.resources, res, opts)
    val w = bmp.width
    val px = IntArray(w * bmp.height)
    bmp.getPixels(px, 0, w, 0, 0, w, bmp.height)
    val out = FloatArray(px.size) { ((px[it] shr 16) and 255) / 255f }
    return (w to out).also { matteCache[res] = it }
}

/**
 * Tints the painted body inside `regions`, clipped by the body matte so the highlight follows the
 * real panel edges instead of a drawn shape. Returns a transparent layer the size of the photo.
 */
suspend fun ioniq5TopHighlight(context: Context, regions: List<TopRegion>, color: Int, strength: Float = 0.6f): ImageBitmap? =
    withContext(Dispatchers.Default) {
        if (regions.isEmpty()) return@withContext null
        val (w, mask) = topMask(context)
        val h = mask.size / w
        val px = IntArray(w * h)
        val rgb = color and 0xFFFFFF
        for (rg in regions) {
            val mask = if (rg.matte != null) topMask(context, rg.matte).second else mask
            val x0 = rg.left.toInt().coerceIn(0, w); val x1 = rg.right.toInt().coerceIn(0, w)
            val y0 = rg.top.toInt().coerceIn(0, h); val y1 = rg.bottom.toInt().coerceIn(0, h)
            for (y in y0 until y1) for (x in x0 until x1) {
                val a = (mask[y * w + x] * strength * 255f).toInt()
                if (a > (px[y * w + x] ushr 24)) px[y * w + x] = (a shl 24) or rgb
            }
        }
        Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
