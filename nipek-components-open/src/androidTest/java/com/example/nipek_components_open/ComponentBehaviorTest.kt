package com.example.nipek_components_open

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Insets
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComponentBehaviorTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun topBarFadesAcrossTheWidthAndKeepsItsForegroundOpaque() =
        instrumentation.runOnMainSync {
            val bar = NiPEKTopBar(instrumentation.targetContext).apply {
                style = NiPEKTopBar.Style(backgroundTone = NiPEKTopBar.BackgroundTone.LIGHT)
                title = "Library"
            }
            val row = bar.getChildAt(0) as LinearLayout
            val title = row.getChildAt(0) as TextView
            val width = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY)
            val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            bar.measure(width, height)
            bar.layout(0, 0, bar.measuredWidth, bar.measuredHeight)

            fun render(): Bitmap = Bitmap.createBitmap(bar.width, bar.height, Bitmap.Config.ARGB_8888)
                .also { bar.draw(Canvas(it)) }

            val light = render()
            assertEquals(Color.WHITE, title.currentTextColor)
            assertTrue(Color.alpha(light.getPixel(0, 0)) > 250)
            assertEquals(light.getPixel(0, 0), light.getPixel(bar.width - 1, 0))
            assertTrue(Color.alpha(light.getPixel(0, bar.height / 2)) in 120..135)
            assertTrue(Color.alpha(light.getPixel(0, bar.height - 1)) < 5)

            bar.style = bar.style.copy(backgroundTone = NiPEKTopBar.BackgroundTone.DARK)
            assertEquals(Color.BLACK, title.currentTextColor)
            assertTrue(Color.red(render().getPixel(0, 0)) > 250)
        }

    @Test
    fun topBarKeepsActionsBesideALongTitleInsideTheSafeArea() =
        instrumentation.runOnMainSync {
            var clicks = 0
            val bar = NiPEKTopBar(instrumentation.targetContext).apply {
                title = "A long title that needs to be shortened on a narrow screen"
                avoidSystemBars = true
            }
            val start = bar.setStartAction("A") {}
            val end = bar.setEndAction("B") { clicks++ }
            val safeArea = Insets.of(9, 40, 8, 0)
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), safeArea)
                .build()
            assertEquals(insets, bar.dispatchApplyWindowInsets(insets))
            val widthPx = (230 * bar.resources.displayMetrics.density).toInt()
            val width = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
            val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            bar.measure(width, height)
            bar.layout(0, 0, bar.measuredWidth, bar.measuredHeight)

            val row = bar.getChildAt(0) as LinearLayout
            val title = row.getChildAt(1) as TextView
            assertEquals(safeArea.top, row.top)
            assertTrue(start.left >= safeArea.left)
            assertTrue(end.right <= row.width - safeArea.right)
            assertTrue(start.right <= title.left)
            assertTrue(title.right <= end.left)
            assertTrue(title.layout.getEllipsisCount(0) > 0)
            assertTrue(title.isAccessibilityHeading)
            assertTrue(end.performClick())
            assertEquals(1, clicks)
            bar.setEndContent(null)
            assertNull(end.parent)
        }

    @Test
    fun progressUsesActualFractionForDrawingAndAccessibility() = instrumentation.runOnMainSync {
        val indicator = NiPEKProgressIndicator(instrumentation.targetContext).apply {
            style = NiPEKProgressIndicator.Style(cornerRadiusDp = 0f)
            progress = 0.5f
        }
        val widthSpec = View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(40, View.MeasureSpec.EXACTLY)
        indicator.measure(widthSpec, heightSpec)
        indicator.layout(0, 0, 200, 40)

        val bitmap = Bitmap.createBitmap(200, 40, Bitmap.Config.ARGB_8888)
        indicator.draw(Canvas(bitmap))
        assertTrue(Color.blue(bitmap.getPixel(10, 20)) > 240)
        assertTrue(Color.red(bitmap.getPixel(99, 20)) > 220)
        val track = bitmap.getPixel(100, 20)
        assertEquals(Color.red(track), Color.blue(track))

        val range = indicator.createAccessibilityNodeInfo().rangeInfo
        assertEquals(0f, range.min, 0f)
        assertEquals(1f, range.max, 0f)
        assertEquals(0.5f, range.current, 0f)
        indicator.progress = 2f
        assertEquals(1f, indicator.progress, 0f)
    }

    @Test
    fun wheelAccessibilityChangesSelectionsAndRespectsBoundsAndDisabledState() =
        instrumentation.runOnMainSync {
            val changes = mutableListOf<Pair<Int, String>>()
            val picker = NiPEKWheelPicker(instrumentation.targetContext).apply {
                onSelectionChanged = { index, label -> changes.add(index to label) }
                setItems(listOf("A", "B", "C"), selectedIndex = 1)
            }

            val forward = AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
            val backward = AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            assertEquals("B", picker.stateDescription)
            assertTrue(picker.createAccessibilityNodeInfo().actionList.any { it.id == forward })
            assertTrue(picker.performAccessibilityAction(forward, null))
            assertFalse(picker.performAccessibilityAction(forward, null))
            assertEquals(listOf(2 to "C"), changes)
            assertEquals("C", picker.stateDescription)
            assertFalse(picker.createAccessibilityNodeInfo().actionList.any { it.id == forward })

            picker.selectedIndex = 0
            assertFalse(picker.performAccessibilityAction(backward, null))
            picker.isEnabled = false
            assertFalse(picker.performAccessibilityAction(forward, null))
            assertEquals(listOf(2 to "C"), changes)

            picker.setItems(emptyList())
            assertEquals(-1, picker.selectedIndex)
            assertNull(picker.selectedValue)
        }

    @Test
    fun wheelSelectsTheNearestRowDuringDragAndSupportsKeyboardAdjustment() =
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val picker = NiPEKWheelPicker(context).apply {
                reduceMotion = true
                selectionHapticsEnabled = false
                setItems(listOf("A", "B", "C", "D", "E"), selectedIndex = 1)
            }
            val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            picker.measure(unspecified, unspecified)
            picker.layout(0, 0, picker.measuredWidth, picker.measuredHeight)
            val centerX = picker.width / 2f
            val centerY = picker.height / 2f
            val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
            val destination = centerY - picker.height / 5f - touchSlop
            val start = SystemClock.uptimeMillis()

            fun dispatchTouch(action: Int, y: Float) {
                val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, centerX, y, 0)
                try {
                    assertTrue(picker.dispatchTouchEvent(event))
                } finally {
                    event.recycle()
                }
            }

            dispatchTouch(MotionEvent.ACTION_DOWN, centerY)
            dispatchTouch(MotionEvent.ACTION_MOVE, destination)
            assertEquals(2, picker.selectedIndex)
            dispatchTouch(MotionEvent.ACTION_UP, destination)
            assertEquals("C", picker.selectedValue)

            val up = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)
            assertTrue(picker.onKeyDown(up.keyCode, up))
            assertEquals("B", picker.selectedValue)
        }
}
