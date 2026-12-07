package com.example.weatherwidget

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.util.Calendar

/** Lịch tháng: hiện cả ngày dương và âm, đánh dấu các ngày có sự kiện. */
class CalendarActivity : Activity() {

    private lateinit var titleTv: TextView
    private lateinit var grid: LinearLayout
    private lateinit var detail: TextView
    private lateinit var monthList: TextView

    private var year = 0
    private var month = 0 // 0..11
    private var selected: Calendar = Calendar.getInstance()

    private val RED = 0xFFE53935.toInt()
    private val ORANGE = 0xFFFB8C00.toInt()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val now = Calendar.getInstance()
        year = now.get(Calendar.YEAR); month = now.get(Calendar.MONTH)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(16), dp(12), dp(16))
        }
        setContentView(ScrollView(this).apply { addView(root) })

        // Thanh tháng
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val prev = Button(this).apply { text = "‹"; textSize = 20f; setOnClickListener { shift(-1) } }
        val next = Button(this).apply { text = "›"; textSize = 20f; setOnClickListener { shift(1) } }
        titleTv = TextView(this).apply {
            textSize = 18f; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
        }
        bar.addView(prev, LinearLayout.LayoutParams(dp(56), -2))
        bar.addView(titleTv, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(next, LinearLayout.LayoutParams(dp(56), -2))
        root.addView(bar)

        // Tiêu đề thứ
        val head = LinearLayout(this)
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { i, s ->
            head.addView(TextView(this).apply {
                text = s; gravity = Gravity.CENTER; textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (i == 6) RED else 0xFF555555.toInt())
                setPadding(0, dp(8), 0, dp(4))
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(head)

        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(grid)

        detail = TextView(this).apply {
            textSize = 14f; setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply { setColor(0xFFF3F3F5.toInt()); cornerRadius = dp(12).toFloat() }
        }
        root.addView(detail, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        root.addView(TextView(this).apply {
            text = "Sự kiện trong tháng"; textSize = 16f
            setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(16), 0, dp(4))
        })
        monthList = TextView(this).apply { textSize = 14f }
        root.addView(monthList)

        root.addView(Button(this).apply {
            text = "Quản lý sự kiện âm lịch"; isAllCaps = false
            setOnClickListener { startActivity(Intent(context, EventsActivity::class.java)) }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        root.addView(Button(this).apply {
            text = "Về hôm nay"; isAllCaps = false
            setOnClickListener {
                val n = Calendar.getInstance()
                year = n.get(Calendar.YEAR); month = n.get(Calendar.MONTH); selected = n
                render()
            }
        }, LinearLayout.LayoutParams(-1, -2))

        render()
    }

    override fun onResume() {
        super.onResume()
        if (::grid.isInitialized) render() // cập nhật khi quay lại từ màn sự kiện
    }

    private fun shift(d: Int) {
        month += d
        if (month < 0) { month = 11; year-- } else if (month > 11) { month = 0; year++ }
        render()
    }

    private fun dayOf(y: Int, m: Int, d: Int) = Calendar.getInstance().apply {
        clear(); set(y, m, d, 12, 0, 0)
    }

    private fun render() {
        titleTv.text = "Tháng ${month + 1}/$year"

        val first = dayOf(year, month, 1)
        val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7 // T2 = 0
        val rows = (offset + daysInMonth + 6) / 7

        // Âm lịch cho từng ngày (+1 ngày cuối để xét ngày 30 của tháng thiếu)
        val lunar = (1..daysInMonth + 1).map { d ->
            val c = dayOf(year, month, 1).apply { add(Calendar.DATE, d - 1) }
            Events.lunarOf(c)
        }
        val events = Events.load(this)
        val byDay = HashMap<Int, List<LunarEvent>>()
        for (d in 1..daysInMonth) {
            val hit = events.filter { it.matches(lunar[d - 1], lunar[d]) }
            if (hit.isNotEmpty()) byDay[d] = hit
        }

        val today = Calendar.getInstance()
        fun isSame(a: Calendar, y: Int, m: Int, d: Int) =
            a.get(Calendar.YEAR) == y && a.get(Calendar.MONTH) == m && a.get(Calendar.DAY_OF_MONTH) == d

        grid.removeAllViews()
        var day = 1
        for (r in 0 until rows) {
            val row = LinearLayout(this)
            for (col in 0..6) {
                val idx = r * 7 + col
                if (idx < offset || day > daysInMonth) {
                    row.addView(View0(), LinearLayout.LayoutParams(0, dp(58), 1f))
                    continue
                }
                val d = day++
                val l = lunar[d - 1]
                val isToday = isSame(today, year, month, d)
                val isSel = isSame(selected, year, month, d)
                val hasEv = byDay.containsKey(d)

                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        when {
                            isToday -> setColor(RED)
                            hasEv -> setColor(0xFFFFF1DC.toInt())
                            else -> setColor(Color.TRANSPARENT)
                        }
                        if (isSel) setStroke(dp(2), if (isToday) 0xFF7F0000.toInt() else 0xFF3F51B5.toInt())
                    }
                    setOnClickListener {
                        selected = dayOf(year, month, d); render()
                    }
                }
                val fg = when { isToday -> Color.WHITE; col == 6 -> RED; else -> 0xFF1C1C1E.toInt() }
                val sub = if (isToday) 0xCCFFFFFF.toInt() else 0xFF777777.toInt()
                cell.addView(TextView(this).apply {
                    text = d.toString(); textSize = 16f; gravity = Gravity.CENTER
                    setTypeface(typeface, Typeface.BOLD); setTextColor(fg)
                })
                cell.addView(TextView(this).apply {
                    // Mùng 1 âm hiện kèm tháng để dễ nhận
                    text = if (l.day == 1) "1/${l.month}" else l.day.toString()
                    textSize = 11f; gravity = Gravity.CENTER
                    setTextColor(if (l.day == 1 && !isToday) RED else sub)
                })
                cell.addView(TextView(this).apply {
                    text = if (hasEv) "●" else " "; textSize = 8f; gravity = Gravity.CENTER
                    setTextColor(if (isToday) Color.WHITE else ORANGE)
                })
                row.addView(cell, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) })
            }
            grid.addView(row)
        }

        // Chi tiết ngày đang chọn
        val sy = selected.get(Calendar.YEAR); val sm = selected.get(Calendar.MONTH); val sd = selected.get(Calendar.DAY_OF_MONTH)
        val sl = Events.lunarOf(selected)
        val sn = Events.lunarOf((selected.clone() as Calendar).apply { add(Calendar.DATE, 1) })
        val dow = selected.get(Calendar.DAY_OF_WEEK)
        val dowName = if (dow == 1) "Chủ Nhật" else "Thứ $dow"
        val evs = events.filter { it.matches(sl, sn) }
        detail.text = buildString {
            append("$dowName, ${sd}/${sm + 1}/$sy\n")
            append("Âm lịch: ${sl.day}/${sl.month}${if (sl.leap) " (nhuận)" else ""} năm ${Lunar.canChi(sl.year)}")
            if (evs.isEmpty()) append("\nKhông có sự kiện") else evs.forEach { append("\n🕯️ ${it.name}") }
        }

        // Danh sách sự kiện trong tháng
        monthList.text = if (byDay.isEmpty()) "Không có sự kiện nào trong tháng này."
        else byDay.keys.sorted().joinToString("\n") { d ->
            val l = lunar[d - 1]
            "• ${d}/${month + 1} (âm ${l.day}/${l.month}): " + byDay[d]!!.joinToString(", ") { it.name }
        }
    }

    private fun View0() = android.view.View(this)
}
