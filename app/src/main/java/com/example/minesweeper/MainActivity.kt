package com.example.minesweeper

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(22, 32, 45)
        window.navigationBarColor = android.graphics.Color.rgb(22, 32, 45)
        setContentView(MinesweeperView(this))
    }
}

private class MinesweeperView(activity: Activity) : View(activity) {
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val rows = 20
    private val cols = 20
    private val mineCount = 16
    private val cells = Array(rows) { Array(cols) { Cell() } }
    private var minesPlaced = false
    private var openedSafe = 0
    private var revives = 2
    private var gameOver = false
    private var won = false
    private var flagMode = false

    private data class Cell(
        var mine: Boolean = false,
        var opened: Boolean = false,
        var flagged: Boolean = false,
        var adjacent: Int = 0
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var boardRect = RectF()
    private var cellSize = 0f
    private var resetRect = RectF()
    private var flagRect = RectF()

    init {
        isFocusable = true
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    private fun resetGame() {
        for (r in 0 until rows) for (c in 0 until cols) cells[r][c] = Cell()
        minesPlaced = false
        openedSafe = 0
        revives = 2
        gameOver = false
        won = false
        flagMode = false
        invalidate()
    }

    private fun placeMines(firstR: Int, firstC: Int) {
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until rows) for (c in 0 until cols) {
            if (r != firstR || c != firstC) candidates.add(r to c)
        }
        candidates.shuffle()
        for ((r, c) in candidates.take(mineCount)) cells[r][c].mine = true
        for (r in 0 until rows) for (c in 0 until cols) {
            var count = 0
            for (nr in r - 1..r + 1) for (nc in c - 1..c + 1) {
                if (nr in 0 until rows && nc in 0 until cols && cells[nr][nc].mine) count++
            }
            cells[r][c].adjacent = count
        }
        minesPlaced = true
    }

    private fun openCell(r: Int, c: Int) {
        if (gameOver || won) return
        val cell = cells[r][c]
        if (cell.opened || cell.flagged) return
        if (!minesPlaced) placeMines(r, c)

        if (cell.mine) {
            cell.opened = true
            if (revives > 0) {
                revives--
            } else {
                gameOver = true
                revealAllMines()
            }
            invalidate()
            return
        }
        floodOpen(r, c)
        if (openedSafe == rows * cols - mineCount) won = true
        invalidate()
    }

    private fun floodOpen(startR: Int, startC: Int) {
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(startR to startC)
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            val cell = cells[r][c]
            if (cell.opened || cell.flagged || cell.mine) continue
            cell.opened = true
            openedSafe++
            if (cell.adjacent == 0) {
                for (nr in r - 1..r + 1) for (nc in c - 1..c + 1) {
                    if (nr in 0 until rows && nc in 0 until cols) {
                        val next = cells[nr][nc]
                        if (!next.opened && !next.mine && !next.flagged) queue.add(nr to nc)
                    }
                }
            }
        }
    }

    private fun revealAllMines() {
        for (r in 0 until rows) for (c in 0 until cols) {
            if (cells[r][c].mine) cells[r][c].opened = true
        }
    }

    private fun toggleFlag(r: Int, c: Int) {
        if (gameOver || won) return
        val cell = cells[r][c]
        if (!cell.opened) cell.flagged = !cell.flagged
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(android.graphics.Color.rgb(22, 32, 45))
        val w = width.toFloat()
        val pad = dp(16f)

        paint.color = android.graphics.Color.WHITE
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        paint.textSize = dp(27f)
        canvas.drawText("扫雷", pad, dp(43f), paint)

        paint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        paint.textSize = dp(14f)
        paint.color = android.graphics.Color.rgb(190, 204, 220)
        canvas.drawText("20 × 20  ·  16 个雷", pad, dp(69f), paint)

        paint.textSize = dp(16f)
        paint.color = android.graphics.Color.WHITE
        canvas.drawText("剩余复活机会：$revives", pad, dp(103f), paint)
        val status = when {
            won -> "恭喜通关！"
            gameOver -> "本轮结束：游戏失败"
            else -> "已安全揭开：$openedSafe / ${rows * cols - mineCount}"
        }
        paint.color = if (won) android.graphics.Color.rgb(113, 220, 157)
            else if (gameOver) android.graphics.Color.rgb(255, 126, 126)
            else android.graphics.Color.rgb(190, 204, 220)
        canvas.drawText(status, pad, dp(130f), paint)

        val buttonY = dp(148f)
        val buttonH = dp(40f)
        resetRect = RectF(pad, buttonY, pad + dp(118f), buttonY + buttonH)
        flagRect = RectF(pad + dp(128f), buttonY, pad + dp(260f), buttonY + buttonH)
        drawButton(canvas, resetRect, "重新开始", true)
        drawButton(canvas, flagRect, if (flagMode) "插旗：开启" else "插旗：关闭", flagMode)

        val top = dp(202f)
        val availableW = w - pad * 2
        val availableH = height - top - dp(18f)
        val boardSide = min(availableW, availableH)
        cellSize = boardSide / cols
        boardRect = RectF((w - boardSide) / 2f, top, (w + boardSide) / 2f, top + boardSide)

        for (r in 0 until rows) for (c in 0 until cols) {
            val left = boardRect.left + c * cellSize
            val topCell = boardRect.top + r * cellSize
            val rect = RectF(left + dp(0.7f), topCell + dp(0.7f),
                left + cellSize - dp(0.7f), topCell + cellSize - dp(0.7f))
            val cell = cells[r][c]
            paint.style = Paint.Style.FILL
            paint.color = when {
                cell.opened && cell.mine -> android.graphics.Color.rgb(210, 76, 76)
                cell.opened -> android.graphics.Color.rgb(218, 226, 234)
                else -> android.graphics.Color.rgb(83, 111, 139)
            }
            canvas.drawRoundRect(rect, dp(2f), dp(2f), paint)

            if (cell.opened && !cell.mine && cell.adjacent > 0) {
                val colors = intArrayOf(0, 0xff2764b5.toInt(), 0xff23834b.toInt(),
                    0xffd04444.toInt(), 0xff6b45a5.toInt(), 0xffa04b22.toInt(),
                    0xff168d91.toInt(), 0xff333333.toInt(), 0xff777777.toInt())
                paint.color = colors[cell.adjacent.coerceIn(1, 8)]
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                paint.textSize = cellSize * 0.67f
                canvas.drawText(cell.adjacent.toString(), rect.centerX(),
                    rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint)
            } else if (cell.opened && cell.mine) {
                paint.color = android.graphics.Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = cellSize * 0.72f
                canvas.drawText("✹", rect.centerX(),
                    rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint)
            } else if (cell.flagged) {
                paint.color = android.graphics.Color.rgb(255, 224, 112)
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = cellSize * 0.72f
                canvas.drawText("⚑", rect.centerX(),
                    rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint)
            }
        }

        if (gameOver || won) {
            paint.color = android.graphics.Color.argb(170, 10, 15, 22)
            canvas.drawRect(boardRect, paint)
            paint.color = android.graphics.Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            paint.textSize = dp(24f)
            canvas.drawText(if (won) "本轮胜利！" else "游戏结束", boardRect.centerX(),
                boardRect.centerY(), paint)
            paint.textAlign = Paint.Align.LEFT
        }
    }

    private fun drawButton(canvas: Canvas, rect: RectF, label: String, active: Boolean) {
        paint.color = if (active) android.graphics.Color.rgb(46, 125, 91)
            else android.graphics.Color.rgb(54, 72, 91)
        canvas.drawRoundRect(rect, dp(9f), dp(9f), paint)
        paint.color = android.graphics.Color.WHITE
        paint.textSize = dp(14f)
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, rect.centerX(),
            rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val x = event.x
        val y = event.y
        if (resetRect.contains(x, y)) {
            resetGame()
            return true
        }
        if (flagRect.contains(x, y)) {
            flagMode = !flagMode
            invalidate()
            return true
        }
        if (boardRect.contains(x, y) && !gameOver && !won && cellSize > 0f) {
            val c = ((x - boardRect.left) / cellSize).toInt().coerceIn(0, cols - 1)
            val r = ((y - boardRect.top) / cellSize).toInt().coerceIn(0, rows - 1)
            if (flagMode) toggleFlag(r, c) else openCell(r, c)
            return true
        }
        return true
    }
}
