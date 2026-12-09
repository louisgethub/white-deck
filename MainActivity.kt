package com.whitedeck.player

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private var player: MediaPlayer? = null
    private var trackUri: Uri? = null
    private var trackName = "NO TRACK LOADED"
    private var cueMs = 0
    private val hotCues = IntArray(4) { -1 }
    private var looping = false
    private var dragging = false
    private var durationMs = 0
    private var speed = 1.0f

    private lateinit var title: TextView
    private lateinit var status: TextView
    private lateinit var time: TextView
    private lateinit var seek: SeekBar
    private lateinit var playButton: Button
    private lateinit var cueButton: Button
    private lateinit var loopButton: Button
    private lateinit var pitchLabel: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && !dragging) {
                val pos = runCatching { p.currentPosition }.getOrDefault(0)
                if (durationMs > 0) seek.progress = pos.coerceIn(0, durationMs)
                time.text = "${clock(pos)}  /  ${clock(durationMs)}"
                if (looping && durationMs > 0 && pos >= durationMs - 100) {
                    runCatching { p.seekTo(0) }
                }
                playButton.text = if (runCatching { p.isPlaying }.getOrDefault(false)) "Ⅱ  PAUSE" else "▶  PLAY"
            }
            handler.postDelayed(this, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(248, 248, 246)
        window.navigationBarColor = Color.rgb(248, 248, 246)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        buildInterface()
        handler.post(ticker)
    }

    private fun buildInterface() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            setBackgroundColor(Color.rgb(248, 248, 246))
        }

        val brand = TextView(this).apply {
            text = "WHITE DECK"
            textSize = 23f
            letterSpacing = .20f
            setTextColor(Color.rgb(24, 27, 29))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        page.addView(brand)
        page.addView(label("DIGITAL PLAYER  /  DECK 01", 10f, Color.GRAY).apply {
            letterSpacing = .13f
            setPadding(0, dp(4), 0, dp(22))
        })

        title = label(trackName, 17f, Color.rgb(28, 31, 33)).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        page.addView(title)
        status = label("READY  •  SELECT A TRACK", 10f, Color.rgb(90, 112, 124)).apply {
            letterSpacing = .12f
            setPadding(0, dp(5), 0, dp(18))
        }
        page.addView(status)

        val load = button("＋  LOAD AUDIO")
        load.setOnClickListener { openAudioPicker() }
        page.addView(load, fullWidth())

        val wheel = TextView(this).apply {
            text = "◉"
            textSize = 106f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(190, 195, 195))
            setPadding(0, dp(16), 0, dp(12))
        }
        page.addView(wheel, LinearLayout.LayoutParams(-1, dp(166)))

        time = label("00:00  /  00:00", 11f, Color.DKGRAY)
        time.gravity = Gravity.CENTER
        page.addView(time)

        seek = SeekBar(this).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(65, 139, 174))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.rgb(65, 139, 174))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(sb: SeekBar?) { dragging = true }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val p = player
                    if (p != null && durationMs > 0) p.seekTo((sb!!.progress.toLong() * durationMs / 1000).toInt())
                    dragging = false
                }
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && durationMs > 0) time.text = "${clock(progress.toLong() * durationMs / 1000)}  /  ${clock(durationMs)}"
                }
            })
        }
        page.addView(seek, fullWidth())

        val transport = row()
        playButton = button("▶  PLAY")
        playButton.setOnClickListener { togglePlayback() }
        cueButton = button("CUE")
        cueButton.setOnClickListener { cueAction() }
        transport.addView(playButton, weight())
        transport.addView(cueButton, weight())
        page.addView(transport)

        page.addView(label("HOT CUES", 10f, Color.GRAY).apply {
            letterSpacing = .15f
            setPadding(0, dp(20), 0, dp(7))
        })
        val cues = row()
        for (i in 0..3) {
            val b = button("CUE ${i + 1}")
            b.setOnClickListener { hotCueAction(i) }
            cues.addView(b, weight())
        }
        page.addView(cues)

        val loopRow = row().apply { setPadding(0, dp(14), 0, 0) }
        loopButton = button("LOOP  OFF")
        loopButton.setOnClickListener {
            looping = !looping
            loopButton.text = if (looping) "LOOP  ON" else "LOOP  OFF"
            player?.isLooping = looping
        }
        loopRow.addView(loopButton, weight())
        page.addView(loopRow)

        page.addView(label("PITCH / SPEED", 10f, Color.GRAY).apply {
            letterSpacing = .15f
            setPadding(0, dp(19), 0, dp(4))
        })
        pitchLabel = label("100.0%", 12f, Color.DKGRAY)
        page.addView(pitchLabel)
        val pitch = SeekBar(this).apply {
            max = 400
            progress = 200
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    speed = .8f + value / 1000f
                    pitchLabel.text = String.format(Locale.US, "%.1f%%", speed * 100)
                    applySpeed()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        page.addView(pitch, fullWidth())

        page.addView(label("AUDIO OUTPUT IS HANDLED BY ANDROID", 9f, Color.GRAY).apply {
            gravity = Gravity.CENTER
            letterSpacing = .08f
            setPadding(0, dp(22), 0, 0)
        })

        val scroll = android.widget.ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }

    private fun openAudioPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 41)
    }

    @Deprecated("Legacy result API retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 41 || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        loadTrack(uri)
    }

    private fun loadTrack(uri: Uri) {
        releasePlayer()
        trackUri = uri
        trackName = runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: uri.lastPathSegment ?: "AUDIO TRACK"
        }.getOrDefault("AUDIO TRACK")
        title.text = trackName
        status.text = "LOADING AUDIO…"
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build())
            mp.setDataSource(this, uri)
            mp.setOnPreparedListener {
                durationMs = it.duration
                cueMs = 0
                hotCues.fill(-1)
                seek.max = durationMs.coerceAtLeast(1)
                seek.progress = 0
                time.text = "00:00  /  ${clock(durationMs)}"
                status.text = "TRACK READY"
                playButton.text = "▶  PLAY"
                applySpeed()
            }
            mp.setOnCompletionListener {
                if (!looping) playButton.text = "▶  PLAY"
            }
            mp.setOnErrorListener { _, _, _ ->
                status.text = "UNABLE TO PLAY THIS FILE"
                Toast.makeText(this, "Audio format may not be supported by this device.", Toast.LENGTH_LONG).show()
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            status.text = "COULD NOT LOAD AUDIO"
            Toast.makeText(this, e.message ?: "Unable to open audio", Toast.LENGTH_LONG).show()
        }
    }

    private fun togglePlayback() {
        val p = player ?: run {
            Toast.makeText(this, "Load an audio track first.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            if (p.isPlaying) p.pause() else p.start()
            playButton.text = if (p.isPlaying) "Ⅱ  PAUSE" else "▶  PLAY"
        }.onFailure {
            Toast.makeText(this, "Track is still loading or unavailable.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun cueAction() {
        val p = player ?: return
        runCatching {
            if (p.isPlaying) {
                p.pause()
                p.seekTo(cueMs)
                playButton.text = "▶  PLAY"
            } else {
                cueMs = p.currentPosition
                Toast.makeText(this, "Cue point stored.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hotCueAction(index: Int) {
        val p = player ?: return
        runCatching {
            if (hotCues[index] < 0) {
                hotCues[index] = p.currentPosition
                Toast.makeText(this, "Hot cue ${index + 1} stored.", Toast.LENGTH_SHORT).show()
            } else {
                p.seekTo(hotCues[index])
            }
        }
    }

    private fun applySpeed() {
        runCatching {
            player?.let {
                if (android.os.Build.VERSION.SDK_INT >= 23) {
                    it.playbackParams = it.playbackParams.setSpeed(speed).setPitch(speed)
                }
            }
        }
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        durationMs = 0
        seek.progress = 0
    }

    private fun clock(ms: Int): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
    }

    private fun button(text: String) = Button(this).apply {
        this.text = text
        textSize = 11f
        isAllCaps = false
        setTextColor(Color.rgb(35, 39, 41))
        backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(235, 236, 233))
        minHeight = dp(48)
        stateListAnimator = null
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    private fun fullWidth() = LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) }
    private fun weight() = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        marginEnd = dp(5)
        marginStart = dp(5)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        releasePlayer()
        super.onDestroy()
    }
}
