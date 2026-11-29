package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startMillis: Long = 0L
    private var player: MediaPlayer? = null

    fun startRecording(): Boolean {
        return try {
            stopRecording(discard = true)
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64000)
                setAudioSamplingRate(22050)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            startMillis = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            recorder = null
            false
        }
    }

    fun stopRecording(discard: Boolean = false): Pair<File?, Long> {
        val elapsedSec = ((System.currentTimeMillis() - startMillis) / 1000L).coerceAtLeast(1L)
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            recorder = null
        }
        val file = outputFile
        if (discard) {
            file?.delete()
            outputFile = null
            return null to 0L
        }
        outputFile = null
        return file to elapsedSec
    }

    fun playFile(path: String, onFinished: () -> Unit = {}) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    onFinished()
                }
                start()
            }
        } catch (_: Exception) {
            onFinished()
        }
    }

    fun release() {
        stopRecording(discard = true)
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
