package com.heshang.japaneselearn

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File

class RecordActivity : AppCompatActivity() {

    private val kanaList = listOf(
        "あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o",
        "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
        "さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so",
        "た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to",
        "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
        "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
        "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
        "や" to "ya", "ゆ" to "yu", "よ" to "yo",
        "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
        "わ" to "wa", "を" to "wo", "ん" to "n"
    )

    private var index = 0
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var isRecording = false

    private lateinit var kanaText: TextView
    private lateinit var romajiText: TextView
    private lateinit var statusText: TextView
    private lateinit var recordButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record)

        kanaText = findViewById(R.id.recordKanaText)
        romajiText = findViewById(R.id.recordRomajiText)
        statusText = findViewById(R.id.recordStatusText)
        recordButton = findViewById(R.id.recordButton)

        findViewById<Button>(R.id.prevKanaButton).setOnClickListener {
            if (isRecording) stopRecording()
            index = (index - 1 + kanaList.size) % kanaList.size
            showKana()
        }
        findViewById<Button>(R.id.nextKanaButton).setOnClickListener {
            if (isRecording) stopRecording()
            index = (index + 1) % kanaList.size
            showKana()
        }
        recordButton.setOnClickListener {
            if (isRecording) stopRecording() else startRecording()
        }
        findViewById<Button>(R.id.playRecordButton).setOnClickListener {
            playRecording()
        }

        showKana()
    }

    private fun voiceFile(): File {
        val dir = File(filesDir, "voice")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, kanaList[index].second + ".m4a")
    }

    private fun showKana() {
        kanaText.text = kanaList[index].first
        romajiText.text = kanaList[index].second
        statusText.text = if (voiceFile().exists()) "已录音" else "未录音"
    }

    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), 1
            )
            Toast.makeText(this, "请允许麦克风权限，然后再点一次开始录音", Toast.LENGTH_LONG).show()
            return
        }
        try {
            recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(voiceFile().absolutePath)
                prepare()
                start()
            }
            isRecording = true
            recordButton.text = "停止录音"
            statusText.text = "录音中…请读出这个假名"
        } catch (e: Exception) {
            Toast.makeText(this, "录音启动失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording() {
        try {
            recorder?.stop()
        } catch (e: Exception) {
            // 录得太短时 stop 可能报错，忽略即可
        }
        recorder?.release()
        recorder = null
        isRecording = false
        recordButton.text = "开始录音"
        showKana()
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show()
    }

    private fun playRecording() {
        val file = voiceFile()
        if (!file.exists()) {
            Toast.makeText(this, "这个假名还没录音", Toast.LENGTH_SHORT).show()
            return
        }
        player?.release()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            start()
        }
    }

    override fun onStop() {
        super.onStop()
        if (isRecording) stopRecording()
        player?.release()
        player = null
    }
}