package com.heshang.japaneselearn

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val levelNames = listOf(
        "あ行", "か行", "さ行", "た行", "な行", "は行",
        "ま行", "や行", "ら行", "わ行", "综合复习"
    )

    private lateinit var xpText: TextView
    private lateinit var levelContainer: LinearLayout
    private lateinit var reviewButton: Button
    private lateinit var recordButton: Button
    private lateinit var vocabButton: Button
    private lateinit var booksButton: Button
    private lateinit var voiceSettingsButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        xpText = findViewById(R.id.xpText)
        levelContainer = findViewById(R.id.levelContainer)
        reviewButton = findViewById(R.id.reviewButton)
        recordButton = findViewById(R.id.recordButton)
        recordButton.setOnClickListener {
            val intent = Intent(this, RecordActivity::class.java)
            startActivity(intent)
        }
        vocabButton = findViewById(R.id.vocabButton)
        vocabButton.setOnClickListener {
            val intent = Intent(this, VocabActivity::class.java)
            startActivity(intent)
        }
        booksButton = findViewById(R.id.booksButton)
        booksButton.setOnClickListener {
            val intent = Intent(this, BooksActivity::class.java)
            startActivity(intent)
        }
        voiceSettingsButton = findViewById(R.id.voiceSettingsButton)
        voiceSettingsButton.setOnClickListener {
            showVoiceSettings()
        }
    }

    private fun showVoiceSettings() {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val input = EditText(this)
        input.setText(prefs.getString("minimax_api_key", ""))
        input.hint = "粘贴你的 MiniMax API 密钥"
        AlertDialog.Builder(this)
            .setTitle("克隆语音设置")
            .setView(input)
            .setPositiveButton("保存") { _, _ ->
                prefs.edit()
                    .putString("minimax_api_key", input.text.toString().trim())
                    .apply()
                Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val totalXp = prefs.getInt("total_xp", 0)
        val unlocked = prefs.getInt("unlocked_level", 0)
        xpText.text = "总经验 $totalXp"
        val wrongSaved = prefs.getString("wrong_kana", "") ?: ""
        val wrongCount = if (wrongSaved.isEmpty()) 0 else wrongSaved.split(",").size
        if (wrongCount > 0) {
            reviewButton.text = "错题复习（共 $wrongCount 个）"
            reviewButton.isEnabled = true
            reviewButton.setOnClickListener {
                val intent = Intent(this, QuizActivity::class.java)
                intent.putExtra("level", -1)
                startActivity(intent)
            }
        } else {
            reviewButton.text = "错题复习（暂无错题）"
            reviewButton.isEnabled = false
        }

        levelContainer.removeAllViews()
        for (i in levelNames.indices) {
            val button = Button(this)
            button.textSize = 20f
            if (i <= unlocked) {
                button.text = "第 ${i + 1} 关  ${levelNames[i]}"
                button.setOnClickListener {
                    val intent = Intent(this, QuizActivity::class.java)
                    intent.putExtra("level", i)
                    startActivity(intent)
                }
            } else {
                button.text = "🔒 第 ${i + 1} 关  ${levelNames[i]}"
                button.isEnabled = false
            }
            levelContainer.addView(button)
        }
    }
}