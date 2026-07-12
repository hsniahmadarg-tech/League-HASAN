package com.example.leaguemanager

import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

data class Team(
    val name: String,
    var p: Int = 0, var w: Int = 0, var d: Int = 0, var l: Int = 0,
    var gf: Int = 0, var ga: Int = 0, var pts: Int = 0
) { val gd get() = gf - ga }

data class Result(val home: String, val away: String, val hg: Int, val ag: Int)

class MainActivity : AppCompatActivity() {
    private val teams = mutableListOf<Team>()
    private val results = mutableListOf<Result>()
    private lateinit var table: TableLayout
    private lateinit var resultsBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
        }
        root.addView(TextView(this).apply {
            text = "⚽ إدارة الدوري"
            textSize = 26f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 20)
        })

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        table = TableLayout(this).apply { isStretchAllColumns = true }
        resultsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply { text = "جدول الترتيب"; textSize = 21f })
        content.addView(table)
        content.addView(TextView(this).apply { text = "\nالنتائج"; textSize = 21f })
        content.addView(resultsBox)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val buttons = LinearLayout(this)
        val addTeam = MaterialButton(this).apply { text = "إضافة فريق"; setOnClickListener { addTeam() } }
        val addResult = MaterialButton(this).apply { text = "إضافة نتيجة"; setOnClickListener { addResult() } }
        buttons.addView(addTeam, LinearLayout.LayoutParams(0, -2, 1f))
        buttons.addView(addResult, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(buttons)
        setContentView(root)
        refresh()
    }

    private fun addTeam() {
        val input = EditText(this).apply { hint = "اسم الفريق" }
        AlertDialog.Builder(this).setTitle("إضافة فريق").setView(input)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("إضافة") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty() && teams.none { it.name == name }) {
                    teams.add(Team(name)); recalculate()
                }
            }.show()
    }

    private fun addResult() {
        if (teams.size < 2) {
            Toast.makeText(this, "أضف فريقين على الأقل", Toast.LENGTH_SHORT).show(); return
        }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,0,32,0) }
        val home = Spinner(this); val away = Spinner(this)
        val names = teams.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        home.adapter = adapter; away.adapter = adapter; away.setSelection(1)
        val hg = EditText(this).apply { hint = "أهداف الفريق الأول"; inputType = InputType.TYPE_CLASS_NUMBER }
        val ag = EditText(this).apply { hint = "أهداف الفريق الثاني"; inputType = InputType.TYPE_CLASS_NUMBER }
        box.addView(home); box.addView(hg); box.addView(away); box.addView(ag)
        val dialog = AlertDialog.Builder(this).setTitle("إضافة نتيجة").setView(box)
            .setNegativeButton("إلغاء", null).setPositiveButton("حفظ", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val h = hg.text.toString().toIntOrNull()
                val a = ag.text.toString().toIntOrNull()
                if (home.selectedItemPosition == away.selectedItemPosition || h == null || a == null) {
                    Toast.makeText(this, "تحقق من الفرق والنتيجة", Toast.LENGTH_SHORT).show()
                } else {
                    results.add(Result(names[home.selectedItemPosition], names[away.selectedItemPosition], h, a))
                    recalculate(); dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun recalculate() {
        teams.forEach { it.p=0; it.w=0; it.d=0; it.l=0; it.gf=0; it.ga=0; it.pts=0 }
        results.forEach { r ->
            val h = teams.first { it.name == r.home }; val a = teams.first { it.name == r.away }
            h.p++; a.p++; h.gf += r.hg; h.ga += r.ag; a.gf += r.ag; a.ga += r.hg
            when {
                r.hg > r.ag -> { h.w++; h.pts += 3; a.l++ }
                r.hg < r.ag -> { a.w++; a.pts += 3; h.l++ }
                else -> { h.d++; a.d++; h.pts++; a.pts++ }
            }
        }
        teams.sortWith(compareByDescending<Team> { it.pts }.thenByDescending { it.gd }.thenByDescending { it.gf })
        refresh()
    }

    private fun cell(text: String) = TextView(this).apply {
        this.text = text; gravity = Gravity.CENTER; setPadding(8, 14, 8, 14)
    }

    private fun refresh() {
        table.removeAllViews()
        val header = TableRow(this)
        listOf("#","الفريق","لعب","ف","ت","خ","له","عليه","+/-","ن").forEach { header.addView(cell(it)) }
        table.addView(header)
        teams.forEachIndexed { i, t ->
            val row = TableRow(this)
            listOf("${i+1}",t.name,"${t.p}","${t.w}","${t.d}","${t.l}","${t.gf}","${t.ga}","${t.gd}","${t.pts}")
                .forEach { row.addView(cell(it)) }
            table.addView(row)
        }
        resultsBox.removeAllViews()
        results.asReversed().forEach { r ->
            resultsBox.addView(cell("${r.home}  ${r.hg} - ${r.ag}  ${r.away}"))
        }
    }
}
