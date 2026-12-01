package com.heshang.japaneselearn

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.BufferedReader
import java.io.InputStreamReader

class BooksActivity : AppCompatActivity() {

    private lateinit var bookCard: LinearLayout
    private lateinit var bookCount: TextView
    private val bookTitleText = "新经典日本语基础教程 第一册（第三版）"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_books)

        bookCard = findViewById(R.id.bookCard)
        bookCount = findViewById(R.id.bookCount)
        val searchEdit = findViewById<EditText>(R.id.searchEdit)
        val importButton = findViewById<Button>(R.id.importButton)

        searchEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim() ?: ""
                bookCard.visibility =
                    if (q.isEmpty() || bookTitleText.contains(q)) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        importButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
            }
            startActivityForResult(intent, 1001)
        }

        refreshCount()
    }

    override fun onResume() {
        super.onResume()
        refreshCount()
    }

    private fun loadVocabLines(): MutableList<String> {
        val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
        val raw = prefs.getString("custom_vocab", "") ?: ""
        return raw.split("\n").filter { it.isNotBlank() }.toMutableList()
    }

    private fun refreshCount() {
        bookCount.text = "词库共 ${loadVocabLines().size} 条"
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 1001 || resultCode != Activity.RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            val lines = mutableListOf<String>()
            contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).forEachLine { line ->
                    val t = line.trim()
                    if (t.isNotEmpty()) lines.add(t)
                }
            }
            val existing = loadVocabLines()
            val seen = existing.toMutableSet()
            var added = 0
            for (line in lines) {
                val parts = line.split("|")
                if (parts.size != 4) continue
                if (parts[0].trim().toIntOrNull() == null) continue
                if (parts[1].isBlank() || parts[3].isBlank()) continue
                if (seen.add(line)) {
                    existing.add(line)
                    added++
                }
            }
            val prefs = getSharedPreferences("japanese_learn", MODE_PRIVATE)
            prefs.edit().putString("custom_vocab", existing.joinToString("\n")).apply()
            refreshCount()
            Toast.makeText(this, "导入了 $added 条新词", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "读取文件失败", Toast.LENGTH_SHORT).show()
        }
    }
}