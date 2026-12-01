package com.heshang.japaneselearn

import android.media.MediaPlayer
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class QuizActivity : AppCompatActivity() {

    private val allKana = listOf(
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

    private val levels = listOf(
        listOf("あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o"),
        listOf("か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko"),
        listOf("さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so"),
        listOf("た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to"),
        listOf("な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no"),
        listOf("は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho"),
        listOf("ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo"),
        listOf("や" to "ya", "ゆ" to "yu", "よ" to "yo"),
        listOf("ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro"),
        listOf("わ" to "wa", "を" to "wo", "ん" to "n")
    )

    private var level = 0
    private lateinit var quizKana: List<Pair<String, String>>

    private var correctRomaji = ""
    private var currentKana = ""
    private var score = 0
    private var hearts = 5
    private var questionNumber = 1
    private val lessonSize = 10
    private var totalXp = 0
    private var player: MediaPlayer? = null

    private lateinit var kanaText: TextView
    private lateinit var scoreText: TextView
    private lateinit var progressText: TextView
    private lateinit var xpText: TextView
    private lateinit var heartsText: TextView
    private lateinit var buttons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        level = intent.getIntExtra("level", 0)
        quizKana = if (level == -1) {
            val wrong = loadWrong()
            val list = allKana.filter { it.first in wrong }
            if (list.isEmpty()) allKana else list
        } else if (level < levels.size) {
            levels[level]
        } else {
            allKana
        }

        kanaText = findViewById(R.id.kanaText)
        scoreText = findViewById(R.id.scoreText)
        progressText = findViewById(R.id.progressText)
        xpText = findViewById(R.id.xpText)
        heartsText = findViewById(R.id.heartsText)
        updateHearts()
        buttons = listOf(
            findViewById(R.id.opt1),
            findViewById(R.id.opt2),
            findViewById(R.id.opt3),
            findViewById(R.id.opt4)
        )

        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        totalXp = prefs.getInt("total_xp", 0)
        xpText.text = "总经验 $totalXp"

        for (button in buttons) {
            button.setOnClickListener {
                checkAnswer(button.text.toString())
            }
        }

        nextQuestion()
    }

    private fun nextQuestion() {
        val question = quizKana.random()
        currentKana = question.first
        correctRomaji = question.second
        kanaText.text = question.first

        val wrong = allKana.map { it.second }
            .filter { it != correctRomaji }
            .shuffled()
            .take(3)
        val options = (wrong + correctRomaji).shuffled()
        for (i in buttons.indices) {
            buttons[i].text = options[i]
        }
    }

    private fun updateHearts() {
        heartsText.text = "❤️".repeat(hearts)
    }

    private fun playVoice() {
        val file = File(File(filesDir, "voice"), correctRomaji + ".m4a")
        if (!file.exists()) return
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            // 播放失败就跳过，不影响答题
        }
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }

    private fun loadWrong(): MutableSet<String> {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val saved = prefs.getString("wrong_kana", "") ?: ""
        return if (saved.isEmpty()) mutableSetOf() else saved.split(",").toMutableSet()
    }

    private fun saveWrong(wrong: MutableSet<String>) {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        prefs.edit().putString("wrong_kana", wrong.joinToString(",")).apply()
    }

    private fun checkAnswer(chosen: String) {
        if (chosen == correctRomaji) {
            score = score + 1
            playVoice()
            if (level == -1) {
                val wrong = loadWrong()
                wrong.remove(currentKana)
                saveWrong(wrong)
            }
            Toast.makeText(this, "答对了！", Toast.LENGTH_SHORT).show()
        } else {
            val wrong = loadWrong()
            wrong.add(currentKana)
            saveWrong(wrong)
            hearts = hearts - 1
            updateHearts()
            if (hearts <= 0) {
                Toast.makeText(this, "红心用完了！本节重来", Toast.LENGTH_LONG).show()
                score = 0
                questionNumber = 1
                hearts = 5
                updateHearts()
                scoreText.text = "答对 $score 题"
                progressText.text = "第 $questionNumber / $lessonSize 题"
                nextQuestion()
                return
            }
            Toast.makeText(this, "错了，正确答案是 $correctRomaji，还剩 $hearts 颗红心", Toast.LENGTH_SHORT).show()
        }

        if (questionNumber >= lessonSize) {
            totalXp = totalXp + score
            val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
            val editor = prefs.edit()
            editor.putInt("total_xp", totalXp)
            val unlocked = prefs.getInt("unlocked_level", 0)
            var unlockMessage = ""
            if (level == unlocked && level < 10) {
                editor.putInt("unlocked_level", unlocked + 1)
                unlockMessage = "，下一关解锁了！"
            }
            editor.apply()
            xpText.text = "总经验 $totalXp"
            Toast.makeText(
                this,
                "本节完成！答对 $score / $lessonSize 题，总经验 $totalXp$unlockMessage",
                Toast.LENGTH_LONG
            ).show()
            score = 0
            questionNumber = 1
            hearts = 5
            updateHearts()
        } else {
            questionNumber = questionNumber + 1
        }
        scoreText.text = "答对 $score 题"
        progressText.text = "第 $questionNumber / $lessonSize 题"
        nextQuestion()
    }
}