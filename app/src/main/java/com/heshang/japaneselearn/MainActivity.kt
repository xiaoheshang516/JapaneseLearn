package com.heshang.japaneselearn

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val levelNames = listOf(
        "あ行", "か行", "さ行", "た行", "な行", "は行",
        "ま行", "や行", "ら行", "わ行", "综合复习"
    )

    private lateinit var xpText: TextView
    private lateinit var levelContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        xpText = findViewById(R.id.xpText)
        levelContainer = findViewById(R.id.levelContainer)
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val totalXp = prefs.getInt("total_xp", 0)
        val unlocked = prefs.getInt("unlocked_level", 0)
        xpText.text = "总经验 $totalXp"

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