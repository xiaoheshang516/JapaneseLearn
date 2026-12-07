package com.heshang.japaneselearn

import android.media.MediaPlayer
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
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

    // 一道题的全部状态：题面、选项、正确答案、答没答过
    private data class QuizItem(
        val displayText: CharSequence,
        val options: List<String>,
        val correctAnswer: String,
        val kana: String = "",
        val romaji: String = "",
        val word: String = "",
        val reading: String = "",
        var answered: Boolean = false,
        var wasCorrect: Boolean = false
    )

    private var level = 0
    private lateinit var quizKana: List<Pair<String, String>>

    private var mode = "kana"
    private var vocabLesson = 0
    private var vocabPool: List<VocabEntry> = emptyList()
    private var allVocab: List<VocabEntry> = emptyList()

    private val items = mutableListOf<QuizItem>()
    private var currentIndex = 0
    private var score = 0
    private var hearts = 5
    private val lessonSize = 10
    private var totalXp = 0
    private var player: MediaPlayer? = null
    private var navSeq = 0

    private lateinit var kanaText: TextView
    private lateinit var scoreText: TextView
    private lateinit var progressText: TextView
    private lateinit var xpText: TextView
    private lateinit var heartsText: TextView
    private lateinit var buttons: List<Button>
    private lateinit var prevButton: Button
    private lateinit var nextButton: Button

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
        prevButton = findViewById(R.id.prevButton)
        nextButton = findViewById(R.id.nextButton)

        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        totalXp = prefs.getInt("total_xp", 0)
        xpText.text = "总经验 $totalXp"

        for (button in buttons) {
            button.setOnClickListener {
                checkAnswer(button.text.toString())
            }
        }
        prevButton.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex = currentIndex - 1
                showItem()
            }
        }
        nextButton.setOnClickListener {
            if (currentIndex < lessonSize - 1) {
                currentIndex = currentIndex + 1
                showItem()
            } else {
                // 最后一题上点「完成本节」：全答完才结算
                val unanswered = items.count { !it.answered }
                if (unanswered > 0) {
                    Toast.makeText(this, "还有 $unanswered 题没答，带你去第一道没答的题", Toast.LENGTH_SHORT).show()
                    currentIndex = items.indexOfFirst { !it.answered }
                    showItem()
                } else {
                    finishLesson()
                }
            }
        }

        buildLesson()
    }

    // 一次性把本节 10 道题都生成好，翻题时直接取，不再临时随机
    private fun buildLesson() {
        items.clear()
        for (i in 1..lessonSize) {
            items.add(if (mode == "vocab") makeVocabItem() else makeKanaItem())
        }
        currentIndex = 0
        showItem()
    }

    private fun makeKanaItem(): QuizItem {
        val question = quizKana.random()
        val wrong = allKana.map { it.second }
            .filter { it != question.second }
            .shuffled()
            .take(3)
        val options = (wrong + question.second).shuffled()
        return QuizItem(
            displayText = question.first,
            options = options,
            correctAnswer = question.second,
            kana = question.first,
            romaji = question.second
        )
    }

    private fun makeVocabItem(): QuizItem {
        val entry = vocabPool.random()
        val display: CharSequence = if (entry.reading.isNotBlank() && entry.reading != entry.word) {
            val full = "${entry.word}（${entry.reading}）"
            val span = SpannableStringBuilder(full)
            span.setSpan(
                RelativeSizeSpan(0.45f),
                entry.word.length, full.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            span
        } else {
            entry.word
        }
        val wrongMeanings = vocabPool.map { it.meaning }
            .filter { it != entry.meaning }
            .distinct()
            .shuffled()
            .toMutableList()
        if (wrongMeanings.size < 3) {
            val extra = allVocab.map { it.meaning }
                .filter { it != entry.meaning && it !in wrongMeanings }
                .shuffled()
            wrongMeanings.addAll(extra)
        }
        val options = (wrongMeanings.take(3) + entry.meaning).shuffled()
        return QuizItem(
            displayText = display,
            options = options,
            correctAnswer = entry.meaning,
            word = entry.word,
            reading = entry.reading
        )
    }

    private fun showItem() {
        navSeq = navSeq + 1
        val item = items[currentIndex]
        kanaText.text = item.displayText
        // 题面字号按内容长短自动调整：假名单字最大，长单词缩小，免得撑爆屏幕
        val sizeSp = if (mode == "vocab") {
            if (item.word.length <= 3) 56f else 40f
        } else {
            96f
        }
        kanaText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        for (i in buttons.indices) {
            buttons[i].text = item.options[i]
        }
        // 答过的题选项锁住：能回看，不能改答案、不能重复计分
        setButtonsEnabled(!item.answered)
        progressText.text = "第 ${currentIndex + 1} / $lessonSize 题"
        scoreText.text = "答对 $score 题"
        prevButton.isEnabled = currentIndex > 0
        nextButton.text = if (currentIndex == lessonSize - 1) "完成本节 ✓" else "下一个 →"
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
        val seqAtStart = navSeq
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
                // 已经翻到别的题了就不出声，免得读错题；缓存已存好，下次秒播
                if (seqAtStart == navSeq) {
                    runOnUiThread { playFile(cacheFile) }
                }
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

    // 结算本节：加经验、解锁下一关，然后开新的一节
    private fun finishLesson() {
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
        hearts = 5
        updateHearts()
        buildLesson()
    }

    private fun checkAnswer(chosen: String) {
        val item = items[currentIndex]
        if (item.answered) return
        val isCorrect = chosen == item.correctAnswer
        item.answered = true
        item.wasCorrect = isCorrect
        if (isCorrect) {
            score = score + 1
            if (mode == "vocab") {
                speak(item.reading, item.word, item.word)
                if (level == -2) {
                    val wrong = loadWrongVocab()
                    wrong.remove(item.word)
                    saveWrongVocab(wrong)
                }
            } else {
                speak(item.kana, item.romaji, item.romaji)
                if (level == -1) {
                    val wrong = loadWrong()
                    wrong.remove(item.kana)
                    saveWrong(wrong)
                }
            }
            Toast.makeText(this, "答对了！点「下一个」继续", Toast.LENGTH_SHORT).show()
        } else {
            if (mode == "vocab") {
                val wrong = loadWrongVocab()
                wrong.add(item.word)
                saveWrongVocab(wrong)
            } else {
                val wrong = loadWrong()
                wrong.add(item.kana)
                saveWrong(wrong)
            }
            hearts = hearts - 1
            updateHearts()
            if (hearts <= 0) {
                Toast.makeText(this, "红心用完了！本节重来", Toast.LENGTH_LONG).show()
                score = 0
                hearts = 5
                updateHearts()
                buildLesson()
                return
            }
            Toast.makeText(this, "错了，正确答案是 ${item.correctAnswer}，还剩 $hearts 颗红心", Toast.LENGTH_SHORT).show()
        }
        // 不再自动跳题：锁住本题选项，等用户自己点「下一个」
        setButtonsEnabled(false)
        scoreText.text = "答对 $score 题"
    }
}