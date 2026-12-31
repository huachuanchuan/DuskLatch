package app.dusklatch

import android.content.Context
import android.graphics.*
import android.view.View

/** Draw on a local copy. The original app and its launcher entry stay intact. */
internal class LockedIcon(context: Context, pkg: String, name: String) : View(context) {
    private val icon = runCatching { context.packageManager.getApplicationIcon(pkg) }
        .getOrDefault(context.packageManager.defaultActivityIcon)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x660D1020 }

    init { contentDescription = "$name 已锁定，交叉锁链" }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height)
        icon.setBounds(0, 0, size, size)
        icon.draw(canvas)
        canvas.save()
        canvas.scale(size / 100f, size / 100f)
        canvas.drawCircle(50f, 50f, 48f, shade)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (angle in listOf(-45f, 45f)) {
            canvas.save()
            canvas.rotate(angle, 50f, 50f)
            for (outline in listOf(true, false)) {
                paint.color = if (outline) 0xff201a3a.toInt() else 0xffffedc7.toInt()
                paint.strokeWidth = if (outline) 9f else 4.5f
                for (x in listOf(15f, 85f)) {
                    canvas.drawRoundRect(x - 12f, 43f, x + 12f, 57f, 7f, 7f, paint)
                }
                canvas.drawLine(20f, 50f, 80f, 50f, paint)
            }
            canvas.restore()
        }
        paint.style = Paint.Style.FILL
        paint.color = 0xff201a3a.toInt()
        canvas.drawCircle(50f, 50f, 24f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4.5f
        paint.color = 0xffffca9d.toInt()
        canvas.drawRoundRect(42f, 34f, 58f, 54f, 8f, 8f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(35f, 46f, 65f, 67f, 5f, 5f, paint)
        paint.color = 0xff201a3a.toInt()
        canvas.drawCircle(50f, 55f, 3.5f, paint)
        canvas.drawRect(48f, 55f, 52f, 61f, paint)
        canvas.restore()
    }
}
