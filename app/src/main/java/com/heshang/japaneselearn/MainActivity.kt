package com.heshang.japaneselearn

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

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

    private var correctRomaji = ""
    private var score = 0
    private var questionNumber = 1
    private val lessonSize = 10
    private var totalXp = 0

    private lateinit var kanaText: TextView
    private lateinit var scoreText: TextView
    private lateinit var progressText: TextView
    private lateinit var xpText: TextView
    private lateinit var buttons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        kanaText = findViewById(R.id.kanaText)
        scoreText = findViewById(R.id.scoreText)
        progressText = findViewById(R.id.progressText)
        xpText = findViewById(R.id.xpText)
        buttons = listOf(
            findViewById(R.id.opt1),
            findViewById(R.id.opt2),
            findViewById(R.id.opt3),
            findViewById(R.id.opt4)
        )

        // 从小仓库读出之前存的总经验（第一次玩没有存过，就是 0）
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
        val question = kanaList.random()
        correctRomaji = question.second
        kanaText.text = question.first

        val wrong = kanaList.map { it.second }
            .filter { it != correctRomaji }
            .shuffled()
            .take(3)
        val options = (wrong + correctRomaji).shuffled()
        for (i in buttons.indices) {
            buttons[i].text = options[i]
        }
    }

    private fun checkAnswer(chosen: String) {
        if (chosen == correctRomaji) {
            score = score + 1
            Toast.makeText(this, "答对了！", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "错了，正确答案是 $correctRomaji", Toast.LENGTH_SHORT).show()
        }

        if (questionNumber >= lessonSize) {
            // 本节结束：把本节经验加到总经验里，并存回小仓库
            totalXp = totalXp + score
            val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
            prefs.edit().putInt("total_xp", totalXp).apply()
            xpText.text = "总经验 $totalXp"
            Toast.makeText(
                this,
                "本节完成！答对 $score / $lessonSize 题，总经验 $totalXp",
                Toast.LENGTH_LONG
            ).show()
            score = 0
            questionNumber = 1
        } else {
            questionNumber = questionNumber + 1
        }
        scoreText.text = "答对 $score 题"
        progressText.text = "第 $questionNumber / $lessonSize 题"
        nextQuestion()
    }
}