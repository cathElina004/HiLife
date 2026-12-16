package com.example.hilife

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class JournalEntry(
    val id: Long,
    val title: String,
    val body: String,
    val dateTime: String
)

class JournalManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("hilife_journal_prefs", Context.MODE_PRIVATE)
    private val entriesKey = "journal_entries_json"

    private var listDialog: AlertDialog? = null
    private var recyclerView: RecyclerView? = null
    private var tvEmptyJournal: TextView? = null
    private var adapter: JournalAdapter? = null
    private val entries = mutableListOf<JournalEntry>()

    fun showJournalListDialog() {
        loadEntries()

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_journal_list, null, false)
        val btnClose = view.findViewById<ImageButton>(R.id.btnCloseJournalList)
        val btnNew = view.findViewById<ImageButton>(R.id.btnNewJournal)
        rvInit(view)

        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        btnNew.setOnClickListener {
            showJournalEditorDialog(existingEntry = null)
        }

        listDialog = dialog
        dialog.show()
    }

    private fun rvInit(containerView: View) {
        recyclerView = containerView.findViewById(R.id.rvJournalEntries)
        tvEmptyJournal = containerView.findViewById(R.id.tvEmptyJournal)

        adapter = JournalAdapter(entries) { clickedEntry ->
            showJournalEditorDialog(existingEntry = clickedEntry)
        }

        recyclerView?.layoutManager = LinearLayoutManager(context)
        recyclerView?.adapter = adapter
        refreshEmptyState()
    }

    private fun showJournalEditorDialog(existingEntry: JournalEntry?) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_journal_editor, null, false)
        val btnClose = view.findViewById<ImageButton>(R.id.btnCloseJournalEditor)
        val etTitle = view.findViewById<EditText>(R.id.etJournalTitle)
        val etBody = view.findViewById<EditText>(R.id.etJournalBody)
        val btnDelete = view.findViewById<ImageButton>(R.id.btnDeleteJournal)
        val btnSave = view.findViewById<ImageButton>(R.id.btnSaveJournal)

        if (existingEntry != null) {
            etTitle.setText(existingEntry.title)
            etBody.setText(existingEntry.body)
            btnDelete.visibility = View.VISIBLE
        } else {
            btnDelete.visibility = View.INVISIBLE
        }

        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        btnSave.setOnClickListener {
            val titleInput = etTitle.text.toString().trim()
            val bodyInput = etBody.text.toString().trim()

            if (titleInput.isEmpty() && bodyInput.isEmpty()) {
                Toast.makeText(context, "Please write a title or journal entry.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val finalTitle = if (titleInput.isEmpty()) "Untitled Journal" else titleInput
            val nowDateTime = getCurrentDateTime()

            if (existingEntry != null) {
                val index = entries.indexOfFirst { it.id == existingEntry.id }
                if (index != -1) {
                    entries[index] = existingEntry.copy(
                        title = finalTitle,
                        body = bodyInput,
                        dateTime = nowDateTime
                    )
                }
            } else {
                val newEntry = JournalEntry(
                    id = System.currentTimeMillis(),
                    title = finalTitle,
                    body = bodyInput,
                    dateTime = nowDateTime
                )
                entries.add(0, newEntry)
            }

            saveEntries()
            adapter?.notifyDataSetChanged()
            refreshEmptyState()
            Toast.makeText(context, "Journal saved.", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnDelete.setOnClickListener {
            if (existingEntry != null) {
                entries.removeAll { it.id == existingEntry.id }
                saveEntries()
                adapter?.notifyDataSetChanged()
                refreshEmptyState()
                Toast.makeText(context, "Journal deleted.", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun refreshEmptyState() {
        if (entries.isEmpty()) {
            tvEmptyJournal?.visibility = View.VISIBLE
            recyclerView?.visibility = View.GONE
        } else {
            tvEmptyJournal?.visibility = View.GONE
            recyclerView?.visibility = View.VISIBLE
        }
    }

    private fun getCurrentDateTime(): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return formatter.format(Date())
    }

    private fun loadEntries() {
        entries.clear()
        val rawJson = prefs.getString(entriesKey, null) ?: return
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                entries.add(
                    JournalEntry(
                        id = obj.optLong("id", 0L),
                        title = obj.optString("title", ""),
                        body = obj.optString("body", ""),
                        dateTime = obj.optString("dateTime", "")
                    )
                )
            }
        } catch (_: Exception) {
            entries.clear()
        }
    }

    private fun saveEntries() {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("body", entry.body)
                put("dateTime", entry.dateTime)
            }
            array.put(obj)
        }
        prefs.edit().putString(entriesKey, array.toString()).apply()
    }

    private class JournalAdapter(
        private val items: List<JournalEntry>,
        private val onItemClick: (JournalEntry) -> Unit
    ) : RecyclerView.Adapter<JournalAdapter.JournalViewHolder>() {

        class JournalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvTitle: TextView = itemView.findViewById(R.id.tvJournalItemTitle)
            val tvDateTime: TextView = itemView.findViewById(R.id.tvJournalItemDateTime)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JournalViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_journal_entry, parent, false)
            return JournalViewHolder(view)
        }

        override fun onBindViewHolder(holder: JournalViewHolder, position: Int) {
            val item = items[position]
            holder.tvTitle.text = item.title
            holder.tvDateTime.text = item.dateTime
            holder.itemView.setOnClickListener {
                onItemClick(item)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}