package com.deng.music

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

object Player {
    val mp = MediaPlayer()
    var cur: Song? = null
    var queue = listOf<Song>()
    fun started(c: Context, s: Song, q: List<Song>) {
        cur = s; queue = q; mp.setWakeMode(c, PowerManager.PARTIAL_WAKE_LOCK); send(c, "refresh")
    }
    fun bg(c: Context) { mp.setOnCompletionListener { next(c, 1) } }   // ئەپ داخراوە: گۆرانی دواتر
    fun next(c: Context, d: Int) {
        val s = cur ?: return; if (queue.isEmpty()) return
        val n = queue[(queue.indexOfFirst { it.id == s.id } + d + queue.size) % queue.size]
        cur = n; runCatching { mp.reset(); mp.setDataSource(c, n.uri); mp.prepare(); mp.start() }
    }
    fun stop() { runCatching { mp.stop() }; mp.reset(); cur = null }
    fun send(c: Context, a: String) { c.startService(Intent(c, PlayerService::class.java).setAction(a)) }
}

class PlayerService : Service() {
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val mp = Player.mp
        when (i?.action) {
            "tog" -> if (mp.isPlaying) mp.pause() else mp.start()
            "next" -> { Player.next(this, 1) }
            "prev" -> { Player.next(this, -1) }
            "stop" -> { Player.stop(); stopForeground(true); stopSelf(); return START_NOT_STICKY }
        }
        val s = Player.cur ?: run { stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("deng", "دەنگ", NotificationManager.IMPORTANCE_LOW))
        fun pi(a: String) = PendingIntent.getService(this, a.hashCode(), Intent(this, PlayerService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        fun act(ic: Int, t: String, a: String) = Notification.Action.Builder(Icon.createWithResource(this, ic), t, pi(a)).build()
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "deng") else Notification.Builder(this)
        val n = b.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(s.title).setContentText(s.artist)
            .setContentIntent(open).setDeleteIntent(pi("stop")).setOngoing(mp.isPlaying)
            .addAction(act(android.R.drawable.ic_media_previous, "⏮", "prev"))
            .addAction(act(if (mp.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play, "⏯", "tog"))
            .addAction(act(android.R.drawable.ic_media_next, "⏭", "next"))
            .addAction(act(android.R.drawable.ic_menu_close_clear_cancel, "✕", "stop"))
            .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1, 2)).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(1, n)
        if (!mp.isPlaying) stopForeground(false)   // وەستاو: دەتوانرێت ئاگادارکردنەوەکە لابدرێت
        return START_NOT_STICKY
    }

    // ئەپ لە دواین ئەپەکان لابرا -> گۆرانی دەوەستێت
    override fun onTaskRemoved(r: Intent?) { Player.stop(); stopForeground(true); stopSelf() }
    override fun onDestroy() { Player.stop() }
}
