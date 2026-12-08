package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {
    private const val MAX_DIMENSION = 480
    private const val MAX_DATA_URI_LENGTH = 58000

    suspend fun encodeUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            val sampleSize = if (maxSide > MAX_DIMENSION) maxSide / MAX_DIMENSION else 1
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = max(1, sampleSize) }
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@withContext null

            val scale = if (max(rawBitmap.width, rawBitmap.height) > MAX_DIMENSION) {
                MAX_DIMENSION.toFloat() / max(rawBitmap.width, rawBitmap.height).toFloat()
            } else 1f
            val targetW = max(1, (rawBitmap.width * scale).toInt())
            val targetH = max(1, (rawBitmap.height * scale).toInt())
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
            } else rawBitmap

            var quality = 72
            var encoded = ""
            while (quality >= 25) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val candidate = "data:image/jpeg;base64,$b64"
                if (candidate.length <= MAX_DATA_URI_LENGTH) {
                    encoded = candidate
                    break
                }
                quality -= 12
            }
            if (scaled !== rawBitmap) scaled.recycle()
            rawBitmap.recycle()
            encoded.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Bitmap(dataUri: String): Bitmap? {
        return try {
            val base64Part = dataUri.substringAfter("base64,", "")
            if (base64Part.isBlank()) return null
            val decoded = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun SmartImage(
    imageRef: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (imageRef.isNullOrBlank()) return
    when {
        imageRef.startsWith("drawable:") -> {
            val resId = when (imageRef.removePrefix("drawable:")) {
                "img_auth_hero" -> R.drawable.img_auth_hero
                "img_default_cover" -> R.drawable.img_default_cover
                "img_feed_showcase" -> R.drawable.img_feed_showcase
                "img_market_showcase" -> R.drawable.img_market_showcase
                else -> R.drawable.img_feed_showcase
            }
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        imageRef.startsWith("data:image/") -> {
            val bitmap = remember(imageRef) { ImageUtils.decodeBase64Bitmap(imageRef) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale
                )
            }
        }
        else -> {
            AsyncImage(
                model = imageRef,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
    }
}

@Composable
fun UserAvatar(
    name: String,
    avatarRef: String?,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "C" }

    val avatarPalette = remember(name) {
        val palettes = listOf(
            listOf(Color(0xFF1877F2), Color(0xFF4599FF)),
            listOf(Color(0xFFE1306C), Color(0xFFF77737)),
            listOf(Color(0xFF0F9D58), Color(0xFF34A853)),
            listOf(Color(0xFF7B1FA2), Color(0xFFAB47BC)),
            listOf(Color(0xFF00838F), Color(0xFF26C6DA))
        )
        palettes[(name.hashCode().let { if (it < 0) -it else it }) % palettes.size]
    }

    Box(
        modifier = modifier.background(Brush.linearGradient(avatarPalette)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (!avatarRef.isNullOrBlank()) {
            SmartImage(
                imageRef = avatarRef,
                contentDescription = "$name profile picture",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}
