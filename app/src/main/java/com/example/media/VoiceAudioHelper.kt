package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import java.io.File

class VoiceAudioHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): File? {
        return try {
            stopRecording()
            val file = File(context.cacheDir, "leafchat_voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64000)
            r.setAudioSamplingRate(22050)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            currentFile = file
            startTimeMs = System.currentTimeMillis()
            file
        } catch (e: Exception) {
            Log.w("VoiceAudio", "Failed to start recording", e)
            recorder?.release()
            recorder = null
            null
        }
    }

    fun stopRecording(): Pair<File?, Long> {
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
        val file = currentFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            recorder?.release()
            recorder = null
            currentFile = null
        }
        return file to elapsedSec
    }

    fun playUri(uriString: String, onComplete: () -> Unit) {
        stopPlayback()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onComplete()
                    true
                }
                prepareAsync()
                setOnPreparedListener { start() }
            }
            player = mp
        } catch (e: Exception) {
            Log.w("VoiceAudio", "Playback failed", e)
            onComplete()
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        player?.release()
        player = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}
