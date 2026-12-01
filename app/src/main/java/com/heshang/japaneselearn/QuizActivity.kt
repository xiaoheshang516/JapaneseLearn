package com.heshang.japaneselearn

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.RelativeSizeSpan
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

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

    private var mode = "kana"
    private var vocabLesson = 0
    private var vocabPool: List<VocabEntry> = emptyList()
    private var allVocab: List<VocabEntry> = emptyList()
    private var currentWord = ""
    private var currentReading = ""
    private var correctMeaning = ""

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
        mode = intent.getStringExtra("mode") ?: "kana"
        vocabLesson = intent.getIntExtra("lesson", 0)

        if (mode == "vocab") {
            val all = loadVocabEntries()
            allVocab = all
            vocabPool = if (level == -2) {
                val wrongWords = loadWrongVocab()
                val list = all.filter { it.word in wrongWords }
                if (list.isEmpty()) all else list
            } else {
                all.filter { it.lesson == vocabLesson }
            }
            quizKana = allKana
        } else {
            quizKana = if (level == -1) {
                val wrong = loadWrong()
                val list = allKana.filter { it.first in wrong }
                if (list.isEmpty()) allKana else list
            } else if (level < levels.size) {
                levels[level]
            } else {
                allKana
            }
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
        if (mode == "vocab") {
            nextVocabQuestion()
            return
        }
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

    private fun nextVocabQuestion() {
        val entry = vocabPool.random()
        currentWord = entry.word
        currentReading = entry.reading
        correctMeaning = entry.meaning
        if (entry.reading.isNotBlank() && entry.reading != entry.word) {
            val full = "${entry.word}（${entry.reading}）"
            val span = SpannableStringBuilder(full)
            span.setSpan(
                RelativeSizeSpan(0.45f),
                entry.word.length, full.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            kanaText.text = span
        } else {
            kanaText.text = entry.word
        }

        val wrongMeanings = vocabPool.map { it.meaning }
            .filter { it != correctMeaning }
            .distinct()
            .shuffled()
            .toMutableList()
        if (wrongMeanings.size < 3) {
            val extra = allVocab.map { it.meaning }
                .filter { it != correctMeaning && it !in wrongMeanings }
                .shuffled()
            wrongMeanings.addAll(extra)
        }
        val options = (wrongMeanings.take(3) + correctMeaning).shuffled()
        for (i in buttons.indices) {
            buttons[i].text = options[i]
        }
    }

    private fun updateHearts() {
        heartsText.text = "❤️".repeat(hearts)
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        for (button in buttons) {
            button.isEnabled = enabled
        }
    }

    private fun playFile(file: File) {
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

    private fun playVoice(fileKey: String) {
        val file = File(File(filesDir, "voice"), fileKey + ".m4a")
        if (!file.exists()) return
        playFile(file)
    }

    // 发声顺序：本人录音 → 本地缓存 → 联网用克隆音色合成（存缓存，下次免费）
    private fun speak(text: String, recordKey: String, cacheKey: String) {
        val recFile = File(File(filesDir, "voice"), recordKey + ".m4a")
        if (recFile.exists()) {
            playFile(recFile)
            return
        }
        val cacheDir = File(File(filesDir, "voice"), "cache")
        cacheDir.mkdirs()
        val cacheFile = File(cacheDir, cacheKey + ".mp3")
        if (cacheFile.exists()) {
            playFile(cacheFile)
            return
        }
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val apiKey = prefs.getString("minimax_api_key", "") ?: ""
        if (apiKey.isEmpty()) return
        Thread {
            try {
                val body = JSONObject()
                    .put("model", "speech-02-hd")
                    .put("text", text)
                    .put(
                        "voice_setting",
                        JSONObject().put("voice_id", "heshangVoice01")
                    )
                    .put(
                        "audio_setting",
                        JSONObject().put("format", "mp3")
                    )
                val conn = URL("https://api.minimaxi.com/v1/t2a_v2")
                    .openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Authorization", "Bearer $apiKey")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.doOutput = true
                conn.outputStream.write(body.toString().toByteArray(Charsets.UTF_8))
                val resp = conn.inputStream.bufferedReader().readText()
                val hex = JSONObject(resp).getJSONObject("data").getString("audio")
                val bytes = ByteArray(hex.length / 2) { i ->
                    hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                cacheFile.writeBytes(bytes)
                runOnUiThread { playFile(cacheFile) }
            } catch (e: Exception) {
                // 合成失败就跳过，不影响答题
            }
        }.start()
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

    private fun loadWrongVocab(): MutableSet<String> {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val saved = prefs.getString("wrong_vocab", "") ?: ""
        return if (saved.isEmpty()) mutableSetOf() else saved.split(",").toMutableSet()
    }

    private fun saveWrongVocab(wrong: MutableSet<String>) {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        prefs.edit().putString("wrong_vocab", wrong.joinToString(",")).apply()
    }

    private fun loadVocabEntries(): List<VocabEntry> {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val saved = prefs.getString("custom_vocab", "") ?: ""
        val result = mutableListOf<VocabEntry>()
        if (saved.isNotEmpty()) {
            for (line in saved.split("\n")) {
                val parts = line.split("|")
                if (parts.size == 4) {
                    result.add(
                        VocabEntry(
                            parts[0].toIntOrNull() ?: 0,
                            parts[1], parts[2], parts[3]
                        )
                    )
                }
            }
        }
        return result
    }

    // 跳到下一题（或结算本节）：答对时延迟调用，给朗读留时间
    private fun advanceQuestion() {
        if (questionNumber >= lessonSize) {
            totalXp = totalXp + score
            val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
            val editor = prefs.edit()
            editor.putInt("total_xp", totalXp)
            val unlocked = prefs.getInt("unlocked_level", 0)
            var unlockMessage = ""
            if (mode == "kana" && level == unlocked && level < 10) {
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

    private fun checkAnswer(chosen: String) {
        val isCorrect = if (mode == "vocab") {
            chosen == correctMeaning
        } else {
            chosen == correctRomaji
        }
        if (isCorrect) {
            score = score + 1
            if (mode == "vocab") {
                speak(currentReading, currentWord, currentWord)
                if (level == -2) {
                    val wrong = loadWrongVocab()
                    wrong.remove(currentWord)
                    saveWrongVocab(wrong)
                }
            } else {
                speak(currentKana, correctRomaji, correctRomaji)
                if (level == -1) {
                    val wrong = loadWrong()
                    wrong.remove(currentKana)
                    saveWrong(wrong)
                }
            }
            Toast.makeText(this, "答对了！", Toast.LENGTH_SHORT).show()
            scoreText.text = "答对 $score 题"
            // 停留 3 秒：字留在屏幕上等朗读完，再跳下一题；期间按钮锁住防误点
            setButtonsEnabled(false)
            Handler(Looper.getMainLooper()).postDelayed({
                setButtonsEnabled(true)
                advanceQuestion()
            }, 3000)
            return
        } else {
            if (mode == "vocab") {
                val wrong = loadWrongVocab()
                wrong.add(currentWord)
                saveWrongVocab(wrong)
            } else {
                val wrong = loadWrong()
                wrong.add(currentKana)
                saveWrong(wrong)
            }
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
            val answerText = if (mode == "vocab") correctMeaning else correctRomaji
            Toast.makeText(this, "错了，正确答案是 $answerText，还剩 $hearts 颗红心", Toast.LENGTH_SHORT).show()
        }
        advanceQuestion()
    }
}