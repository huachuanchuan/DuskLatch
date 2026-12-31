package app.dusklatch

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager.LayoutParams as WindowParams
import android.widget.*
import java.time.ZonedDateTime

internal class FocusCover(context: Context, val pkg: String, name: String, val end: ZonedDateTime)
    : FrameLayout(context) {
    private val timer = TextView(context)
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    init {
        isClickable = true
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xff302952.toInt(), 0xff16172f.toInt(), 0xff0d1020.toInt()))
        val content = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        addView(ScrollView(context).apply { isFillViewport = true; addView(content) })
        fun label(text: String, size: Float, color: Long, gap: Int, view: TextView = TextView(context)) {
            view.text = text
            view.textSize = size
            view.setTextColor(color.toInt())
            view.gravity = Gravity.CENTER
            view.setPadding(0, dp(gap), 0, 0)
            content.addView(view)
        }
        content.addView(LockedIcon(context, pkg, name), dp(104), dp(104))
        label("$name 已锁定", 22f, 0xfff4f3ff, 24)
        timer.typeface = Typeface.MONOSPACE
        label("", 40f, 0xffffca9d, 12, timer)
        label("${clock(end.minuteOfDay)} 恢复使用", 16f, 0xffd1c9fa, 8)
        val home = Button(context).apply {
            text = "返回桌面"
            textSize = 16f
            setTextColor(0xff241755.toInt())
            background = GradientDrawable().apply { setColor(0xffc3b6ff.toInt()); cornerRadius = dp(28).toFloat() }
            setOnClickListener {
                context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        content.addView(home, LinearLayout.LayoutParams(dp(208), dp(56)).apply { topMargin = dp(32) })
        label("DuskLatch  /  兼容模式", 13f, 0xffaeb4d0, 24)
    }

    fun update(now: ZonedDateTime) { timer.text = remaining(now, end) }

    fun windowParams() = WindowParams(WindowParams.MATCH_PARENT, WindowParams.MATCH_PARENT,
        WindowParams.TYPE_APPLICATION_OVERLAY, WindowParams.FLAG_NOT_FOCUSABLE, PixelFormat.OPAQUE).apply {
        title = "DuskLatch focus"
    }
}
