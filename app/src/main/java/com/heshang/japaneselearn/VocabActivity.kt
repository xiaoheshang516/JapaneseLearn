package com.heshang.japaneselearn

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

data class VocabEntry(val lesson: Int, val word: String, val reading: String, val meaning: String)

class VocabActivity : AppCompatActivity() {

    private lateinit var lessonEdit: EditText
    private lateinit var wordEdit: EditText
    private lateinit var readingEdit: EditText
    private lateinit var meaningEdit: EditText
    private lateinit var vocabListContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vocab)

        lessonEdit = findViewById(R.id.lessonEdit)
        wordEdit = findViewById(R.id.wordEdit)
        readingEdit = findViewById(R.id.readingEdit)
        meaningEdit = findViewById(R.id.meaningEdit)
        vocabListContainer = findViewById(R.id.vocabListContainer)

        lessonEdit.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) refreshList()
        }

        findViewById<Button>(R.id.addWordButton).setOnClickListener {
            addWord()
        }
        findViewById<Button>(R.id.practiceButton).setOnClickListener {
            startPractice()
        }
        findViewById<Button>(R.id.reviewVocabButton).setOnClickListener {
            startReview()
        }

        refreshList()
    }

    private fun currentLesson(): Int? {
        return lessonEdit.text.toString().trim().toIntOrNull()
    }

    private fun loadEntries(): MutableList<VocabEntry> {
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

    private fun saveEntries(entries: List<VocabEntry>) {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val text = entries.joinToString("\n") {
            "${it.lesson}|${it.word}|${it.reading}|${it.meaning}"
        }
        prefs.edit().putString("custom_vocab", text).apply()
    }

    private fun addWord() {
        val lesson = currentLesson()
        val word = wordEdit.text.toString().trim()
        var reading = readingEdit.text.toString().trim()
        val meaning = meaningEdit.text.toString().trim()
        if (lesson == null) {
            Toast.makeText(this, "先填课号（数字）", Toast.LENGTH_SHORT).show()
            return
        }
        if (word.isEmpty() || meaning.isEmpty()) {
            Toast.makeText(this, "单词和中文意思不能为空", Toast.LENGTH_SHORT).show()
            return
        }
        if (reading.isEmpty()) reading = word
        val entries = loadEntries()
        entries.add(VocabEntry(lesson, word, reading, meaning))
        saveEntries(entries)
        wordEdit.text.clear()
        readingEdit.text.clear()
        meaningEdit.text.clear()
        wordEdit.requestFocus()
        refreshList()
        Toast.makeText(this, "已添加：$word", Toast.LENGTH_SHORT).show()
    }

    private fun refreshList() {
        vocabListContainer.removeAllViews()
        val lesson = currentLesson()
        if (lesson == null) {
            val hint = TextView(this)
            hint.text = "先在上面填课号，就能看到本课的词"
            hint.textSize = 16f
            vocabListContainer.addView(hint)
            return
        }
        val entries = loadEntries().filter { it.lesson == lesson }
        if (entries.isEmpty()) {
            val empty = TextView(this)
            empty.text = "本课还没有录入单词"
            empty.textSize = 16f
            vocabListContainer.addView(empty)
            return
        }
        for (entry in entries) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            val label = TextView(this)
            label.text = "${entry.word}（${entry.reading}） ${entry.meaning}"
            label.textSize = 18f
            label.layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
            val del = Button(this)
            del.text = "删除"
            del.setOnClickListener {
                val all = loadEntries()
                all.remove(entry)
                saveEntries(all)
                refreshList()
            }
            row.addView(label)
            row.addView(del)
            vocabListContainer.addView(row)
        }
    }

    private fun startPractice() {
        val lesson = currentLesson()
        if (lesson == null) {
            Toast.makeText(this, "先填课号（数字）", Toast.LENGTH_SHORT).show()
            return
        }
        val count = loadEntries().count { it.lesson == lesson }
        if (count < 4) {
            Toast.makeText(this, "本课至少录入 4 个单词才能练习（现在 $count 个）", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(this, QuizActivity::class.java)
        intent.putExtra("mode", "vocab")
        intent.putExtra("lesson", lesson)
        startActivity(intent)
    }

    private fun startReview() {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val saved = prefs.getString("wrong_vocab", "") ?: ""
        if (saved.isEmpty()) {
            Toast.makeText(this, "暂无错词", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, QuizActivity::class.java)
        intent.putExtra("mode", "vocab")
        intent.putExtra("level", -2)
        startActivity(intent)
    }
}