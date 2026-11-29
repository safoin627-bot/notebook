package com.nopsihub.nopsinote

import android.app.AlertDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import android.content.Context

class MainActivity : AppCompatActivity() {

    private lateinit var list: LinearLayout
    private lateinit var search: EditText

    private val prefs by lazy {
        getSharedPreferences("notes", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(24, 24, 24, 24)

        val title = TextView(this)
        title.text = "NopsiNote"
        title.textSize = 30f
        title.setPadding(0, 0, 0, 20)

        search = EditText(this)
        search.hint = "Search notes..."
        search.setSingleLine(true)

        val add = Button(this)
        add.text = "+ New Note"

        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL

        val scroll = ScrollView(this)
        scroll.addView(list)

        root.addView(title)
        root.addView(search)
        root.addView(add)
        root.addView(scroll)

        setContentView(root)

        add.setOnClickListener {
            openEditor("", "")
        }

        search.addTextChangedListener(
            object : android.text.TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?, start: Int, count: Int, after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?, start: Int, before: Int, count: Int
                ) {
                    loadNotes(s.toString())
                }

                override fun afterTextChanged(s: android.text.Editable?) {}
            }
        )

        loadNotes()
    }

    private fun loadNotes(filter: String = "") {
        list.removeAllViews()

        val notes = prefs.all
            .filterKeys { it.endsWith("_title") }
            .map { key ->
                val id = key.removeSuffix("_title")
                val noteTitle = prefs.getString(key, "") ?: ""
                val content = prefs.getString("${id}_content", "") ?: ""

                Triple(id, noteTitle, content)
            }
            .filter {
                filter.isBlank() ||
                        it.second.contains(filter, true) ||
                        it.third.contains(filter, true)
            }

        if (notes.isEmpty()) {
            val empty = TextView(this)
            empty.text = "No notes yet.\nTap + New Note to create one."
            empty.textSize = 17f
            empty.setPadding(8, 30, 8, 30)
            list.addView(empty)
            return
        }

        notes.forEach { (id, title, content) ->

            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setPadding(20, 18, 20, 18)

            val titleView = TextView(this)
            titleView.text = title.ifBlank { "Untitled" }
            titleView.textSize = 20f

            val preview = TextView(this)
            preview.text = content.replace("\n", " ").take(100)
            preview.textSize = 14f

            card.addView(titleView)
            card.addView(preview)

            card.setOnClickListener {
                openEditor(id, title, content)
            }

            card.setOnLongClickListener {
                deleteNote(id)
                true
            }

            list.addView(card)
        }
    }

    private fun openEditor(
        id: String,
        oldTitle: String,
        oldContent: String = ""
    ) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(30, 10, 30, 10)

        val title = EditText(this)
        title.hint = "Note title"
        title.setText(oldTitle)

        val content = EditText(this)
        content.hint = "Write your note..."
        content.setText(oldContent)
        content.minLines = 8
        content.gravity = android.view.Gravity.TOP

        layout.addView(title)
        layout.addView(content)

        AlertDialog.Builder(this)
            .setTitle(if (id.isEmpty()) "New Note" else "Edit Note")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->

                val noteId =
                    if (id.isEmpty())
                        System.currentTimeMillis().toString()
                    else
                        id

                prefs.edit()
                    .putString("${noteId}_title", title.text.toString())
                    .putString("${noteId}_content", content.text.toString())
                    .apply()

                loadNotes(search.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteNote(id: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete note?")
            .setMessage("This note will be permanently deleted.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                prefs.edit()
                    .remove("${id}_title")
                    .remove("${id}_content")
                    .apply()

                loadNotes(search.text.toString())
            }
            .show()
    }
}
