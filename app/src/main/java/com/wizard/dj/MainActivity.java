package com.example.djpro
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    val players = arrayOf(MediaPlayer(), MediaPlayer())
    val eqs = arrayOfNulls<Equalizer>(2)
    val titles = arrayOfNulls<TextView>(2)
    val hotCues = Array(2) { IntArray(4) { -1 } }
    var loadingDeck = 0
    var masterVol = 0.8f
    val chVol = floatArrayOf(0.8f, 0.8f)

    fun applyVol() {
        for (i in 0..1) {
            val v = masterVol * chVol[i]
            try { players[i].setVolume(v, v) } catch (e: Exception) {}
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        fun row() = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
        }
        fun col() = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        }
        fun txt(s: String, c: Int) = TextView(this).apply {
            text = s; setTextColor(c); gravity = Gravity.CENTER; textSize = 11f
        }
        fun btn(s: String, c: Int) = Button(this).apply {
            text = s; setTextColor(Color.WHITE); setBackgroundColor(c); textSize = 11f
        }
        fun slim(def: Int = 50) = SeekBar(this).apply {
            max = 100; progress = def; rotation = 270f
            layoutParams = LinearLayout.LayoutParams(50, 140)
        }

        fun deck(i: Int, c: Int): LinearLayout {
            val d = col()
            titles[i] = txt(if (i == 0) "DECK A - tap LOAD" else "DECK B - tap LOAD", c)
            d.addView(titles[i])
            d.addView(btn("LOAD", c).apply {
                setOnClickListener {
                    loadingDeck = i
                    startActivityForResult(
                        Intent(Intent.ACTION_GET_CONTENT).apply { type = "audio/*" }, 1
                    )
                }
            })
            val top = row()
            top.addView(TextView(this).apply {
                text = "◉\nJOG"; setTextColor(c); textSize = 30f; gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(240, 240)
                setOnClickListener {
                    try {
                        if (players[i].isPlaying) players[i].pause() else players[i].start()
                    } catch (e: Exception) {}
                }
            })
            val pitchCol = col()
            pitchCol.addView(slim().apply {
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                        try {
                            val speed = 0.92f + (p / 100f) * 0.16f
                            players[i].playbackParams =
                                players[i].playbackParams.setSpeed(speed)
                        } catch (e: Exception) {}
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            })
            pitchCol.addView(txt("PITCH", c))
            top.addView(pitchCol)
            d.addView(top)

            val hot = row()
            for (n in 0..3) {
                hot.addView(btn("CUE ${n + 1}", c).apply {
                    setOnClickListener {
                        try {
                            if (hotCues[i][n] < 0) hotCues[i][n] = players[i].currentPosition
                            else players[i].seekTo(hotCues[i][n])
                        } catch (e: Exception) {}
                    }
                    setOnLongClickListener { hotCues[i][n] = -1; true }
                })
            }
            d.addView(hot)
            return d
        }

        val root = col()
        root.setBackgroundColor(Color.parseColor("#111111"))
        root.addView(txt("━━━━━━ WAVEFORM A ━━━━━━  ━━━━━━ WAVEFORM B ━━━━━━", Color.CYAN))

        val main = row()
        main.addView(deck(0, Color.parseColor("#1565C0")))

        val mid = col()
        mid.addView(txt("FX: ECHO  REVERB  FLANGER  FILTER", Color.WHITE))
        val vols = row()
        for (i in 0..1) {
            val vc = col()
            vc.addView(slim(80).apply {
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                        chVol[i] = p / 100f; applyVol()
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            })
            vc.addView(txt("CH${i + 1} VOL", if (i == 0) Color.CYAN else Color.RED))
            vols.addView(vc)
        }
        mid.addView(vols)

        val eqRow = row()
        for (i in 0..1) {
            for (band in 0..2) {
                val ec = col()
                ec.addView(slim().apply {
                    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                            try {
                                val e = eqs[i] ?: return
                                val range = e.bandLevelRange
                                val level = (range[0] + (range[1] - range[0]) * p / 100).toShort()
                                val realBand = when (band) {
                                    0 -> (e.numberOfBands - 1).toShort()
                                    1 -> (e.numberOfBands / 2).toShort()
                                    else -> 0.toShort()
                                }
                                e.setBandLevel(realBand, level)
                            } catch (ex: Exception) {}
                        }
                        override fun onStartTrackingTouch(s: SeekBar?) {}
                        override fun onStopTrackingTouch(s: SeekBar?) {}
                    })
                })
                ec.addView(txt(
                    listOf("HI", "MID", "LOW")[band],
                    if (i == 0) Color.CYAN else Color.RED
                ))
                eqRow.addView(ec)
            }
        }
        mid.addView(eqRow)
        mid.addView(txt("EQ A          EQ B", Color.WHITE))
        main.addView(mid)
        main.addView(deck(1, Color.parseColor("#C62828")))
        root.addView(main)

       