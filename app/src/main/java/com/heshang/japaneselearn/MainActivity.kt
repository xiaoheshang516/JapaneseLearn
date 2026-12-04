package com.heshang.japaneselearn

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    // 当前版本号：每次发新版时把这里 +1，并把仓库里 version.json 的 version 也改成同样的数
    private val currentVersion = 10

    private val levelNames = listOf(
        "あ行", "か行", "さ行", "た行", "な行", "は行",
        "ま行", "や行", "ら行", "わ行", "综合复习"
    )

    private val levelSymbols = listOf(
        "あ", "か", "さ", "た", "な", "は",
        "ま", "や", "ら", "わ", "★"
    )

    private lateinit var xpText: TextView
    private lateinit var levelContainer: LinearLayout
    private lateinit var reviewButton: Button
    private lateinit var recordButton: Button
    private lateinit var vocabButton: Button
    private lateinit var booksButton: Button
    private lateinit var voiceSettingsButton: Button
    private lateinit var updateButton: Button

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
        updateButton = findViewById(R.id.updateButton)
        updateButton.setOnClickListener {
            checkUpdate()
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

    private fun checkUpdate() {
        Toast.makeText(this, "正在检查更新…", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val url = URL("https://cdn.jsdelivr.net/gh/xiaoheshang516/JapaneseLearn@main/version.json")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("User-Agent", "JapaneseLearn")
                val text = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(text)
                val latest = json.optInt("version", 0)
                val notes = json.optString("notes")
                val apkUrl = json.optString("apk")
                runOnUiThread {
                    if (latest > currentVersion) {
                        AlertDialog.Builder(this)
                            .setTitle("发现新版本 v$latest")
                            .setMessage(if (notes.isBlank()) "有新版本可以下载啦" else notes)
                            .setPositiveButton("下载更新") { _, _ ->
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                            }
                            .setNegativeButton("以后再说", null)
                            .show()
                    } else {
                        Toast.makeText(this, "已是最新版本", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "检查失败，打开下载页手动查看", Toast.LENGTH_SHORT).show()
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/xiaoheshang516/JapaneseLearn/releases/latest")
                        )
                    )
                }
            }
        }.start()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun addUnitBanner(text: String, bgColor: String) {
        val banner = TextView(this)
        banner.text = text
        banner.textSize = 15f
        banner.setTypeface(null, Typeface.BOLD)
        banner.setTextColor(Color.WHITE)
        banner.setBackgroundColor(Color.parseColor(bgColor))
        banner.setPadding(dp(14), dp(9), dp(14), dp(9))
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(20)
        banner.layoutParams = params
        levelContainer.addView(banner)
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val totalXp = prefs.getInt("total_xp", 0)
        val unlocked = prefs.getInt("unlocked_level", 0)
        xpText.text = "⭐ 总经验 $totalXp"
        val wrongSaved = prefs.getString("wrong_kana", "") ?: ""
        val wrongCount = if (wrongSaved.isEmpty()) 0 else wrongSaved.split(",").size
        if (wrongCount > 0) {
            reviewButton.text = "📖\n错题复习（$wrongCount）"
            reviewButton.isEnabled = true
            reviewButton.setOnClickListener {
                val intent = Intent(this, QuizActivity::class.java)
                intent.putExtra("level", -1)
                startActivity(intent)
            }
        } else {
            reviewButton.text = "📖\n错题复习"
            reviewButton.isEnabled = false
        }

        levelContainer.removeAllViews()
        for (i in levelNames.indices) {
            if (i == 0) addUnitBanner("单元一 · あ行 〜 な行", "#1CB0F6")
            if (i == 5) addUnitBanner("单元二 · は行 〜 わ行", "#CE82FF")
            if (i == 10) addUnitBanner("单元三 · 综合复习", "#FF9600")

            val wrapper = LinearLayout(this)
            wrapper.orientation = LinearLayout.HORIZONTAL
            val wParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            wParams.topMargin = dp(12)
            wrapper.layoutParams = wParams
            wrapper.gravity = when (i % 4) {
                0 -> Gravity.CENTER_HORIZONTAL
                1 -> Gravity.END
                2 -> Gravity.CENTER_HORIZONTAL
                else -> Gravity.START
            }
            if (i % 4 == 1) wrapper.setPadding(0, 0, dp(52), 0)
            if (i % 4 == 3) wrapper.setPadding(dp(52), 0, 0, 0)

            val inner = LinearLayout(this)
            inner.orientation = LinearLayout.VERTICAL
            inner.gravity = Gravity.CENTER_HORIZONTAL

            val button = Button(this)
            button.backgroundTintList = null
            button.setPadding(0, 0, 0, 0)
            val size = when {
                i == 10 -> 84
                i == unlocked -> 76
                else -> 64
            }
            button.layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
            if (i < unlocked) {
                button.text = "✓"
                button.textSize = 24f
                button.setBackgroundResource(R.drawable.node_done)
                button.setTextColor(Color.WHITE)
                button.setOnClickListener {
                    val intent = Intent(this, QuizActivity::class.java)
                    intent.putExtra("level", i)
                    startActivity(intent)
                }
            } else if (i == unlocked) {
                button.text = levelSymbols[i]
                button.textSize = 26f
                button.setBackgroundResource(R.drawable.node_current)
                button.setTextColor(Color.WHITE)
                button.setOnClickListener {
                    val intent = Intent(this, QuizActivity::class.java)
                    intent.putExtra("level", i)
                    startActivity(intent)
                }
            } else {
                button.text = "🔒"
                button.textSize = 20f
                button.setBackgroundResource(R.drawable.node_locked)
                button.isEnabled = false
            }
            inner.addView(button)

            val label = TextView(this)
            label.text = if (i == unlocked) {
                "第 ${i + 1} 关 · ${levelNames[i]} · 当前关"
            } else {
                "第 ${i + 1} 关 · ${levelNames[i]}"
            }
            label.textSize = 12f
            label.setTextColor(Color.parseColor("#777777"))
            if (i == unlocked) label.setTypeface(null, Typeface.BOLD)
            val lParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lParams.topMargin = dp(3)
            label.layoutParams = lParams
            inner.addView(label)

            wrapper.addView(inner)
            levelContainer.addView(wrapper)
        }
    }
}