package com.example.hilife

import android.app.Activity
import android.content.Intent
import android.widget.ImageButton
import android.widget.Toast

fun bindBottomBar(activity: Activity, currentRoute: String) {
    val journalManager = JournalManager(activity)

    activity.findViewById<ImageButton>(R.id.btnNavHome)?.setOnClickListener {
        if (currentRoute != "dashboard") {
            val intent = Intent(activity, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            activity.startActivity(intent)
        }
    }

    activity.findViewById<ImageButton>(R.id.btnNavJournal)?.setOnClickListener {
        journalManager.showJournalListDialog()
    }

    activity.findViewById<ImageButton>(R.id.btnNavSettings)?.setOnClickListener {
        Toast.makeText(activity, "Opening Setting", Toast.LENGTH_SHORT).show()
    }
}