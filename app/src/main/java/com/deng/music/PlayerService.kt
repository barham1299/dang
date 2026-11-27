package com.deng.music

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

val Red = Color(0xFFED1C24); val Green = Color(0xFF278E43); val Sun = Color(0xFFFEBD11); val Cream = Color(0xFFFFF8E7); val Ink = Color(0xFF2B1B14)

data class Song(val id: Long, val uri: Uri, val title: String, val artist: String, val album: String, val cover: String? = null)

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { App() } }
    }
}

fun scan(c: Context): List<Song> {
    val l = mutableListOf<Song>()
    c.contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        arrayOf("_id", "title", "artist", "album"), "is_music!=0", null, "date_added DESC")?.use {
        while (it.moveToNext()) { val id = it.getLong(0)
            l += Song(id, Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "$id"),
                it.getString(1) ?: "؟", it.getString(2)?.takeIf { a -> a != "<unknown>" } ?: "نەناسراو", it.getString(3) ?: "") }
    }
    return l
}

@Composable
fun Cover(s: Song?, size: Int, round: Int = 14) {
    val c = LocalContext.current
    val bmp = remember(s?.cover) { s?.cover?.let { runCatching {
        c.contentResolver.openInputStream(Uri.parse(it))?.use { i -> BitmapFactory.decodeStream(i, null, BitmapFactory.Options().apply { inSampleSize = 4 }) }?.asImageBitmap() }.getOrNull() } }
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(round.dp)).background(Green), Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Canvas(Modifier.fillMaxSize()) { // خۆری ئاڵای کوردستان، ٢١ تیشک
            val ctr = center; val r = this.size.minDimension
            drawCircle(Sun, r * .22f, ctr)
            for (k in 0 until 21) { val a = Math.PI * 2 * k / 21
                drawLine(Sun, ctr + Offset((cos(a) * r * .28f).toFloat(), (sin(a) * r * .28f).toFloat()),
                    ctr + Offset((cos(a) * r * .42f).toFloat(), (sin(a) * r * .42f).toFloat()), r * .03f) }
        }
    }
}

@Composable
fun Flag(mod: Modifier = Modifier) = Column(mod) { // پەڕۆی ئاڵا وەک ڕازاندنەوە
    Box(Modifier.fillMaxWidth().height(6.dp).background(Red)); Box(Modifier.fillMaxWidth().height(6.dp).background(Color.White)); Box(Modifier.fillMaxWidth().height(6.dp).background(Green))
}
