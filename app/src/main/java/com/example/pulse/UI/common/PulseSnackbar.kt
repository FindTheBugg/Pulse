package com.example.pulse.ui.common

import com.example.pulse.R
import java.lang.ref.WeakReference
import android.annotation.SuppressLint
import com.example.pulse.databinding.ViewPulseSnackbarBinding
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.max
@Suppress("StaticFieldLeak")
object PulseSnackbar {

    private const val DURATION_MS = 3000L
    private const val SWIPE_THRESHOLD_DP = 80

    private val handler = Handler(Looper.getMainLooper())
    private var currentRef: WeakReference<View>? = null
    private val current: View? get() = currentRef?.get()
    private var pulseAnimator: ValueAnimator? = null
    private var hideRunnable: Runnable? = null

    fun show(
        activity: Activity,
        message: String,
        durationMs: Long = DURATION_MS,
        anchor: View? = null
    ) {
        removeCurrent()

        val content = activity.findViewById<ViewGroup>(android.R.id.content)

        val binding = ViewPulseSnackbarBinding.inflate(
            LayoutInflater.from(activity), content, false
        )
        binding.pulseText.text = message

        val root = binding.root
        root.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        ).apply {
            bottomMargin = bottomOffset(content, anchor ?: defaultAnchor(activity))
        }

        setupSwipe(root)
        startPulse(binding)

        content.addView(root)
        currentRef = WeakReference(root)

        root.alpha = 0f
        root.post {
            root.translationY = root.height.toFloat()
            root.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(250)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        scheduleHide(root, durationMs)
    }

    fun clear() = removeCurrent()
    @SuppressLint("ClickableViewAccessibility")
    private fun setupSwipe(view: View) {
        val threshold = SWIPE_THRESHOLD_DP * view.resources.displayMetrics.density
        var downX = 0f
        var downY = 0f

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    v.animate().cancel()
                    cancelHide()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = max(0f, event.rawY - downY)
                    v.translationX = dx
                    v.translationY = dy
                    val progress = max(abs(dx), dy) / (v.width.coerceAtLeast(1) * 0.6f)
                    v.alpha = (1f - progress).coerceIn(0.2f, 1f)
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = v.translationX
                    val dy = v.translationY
                    when {
                        dx > threshold -> dismiss(v, toX = v.width.toFloat(), toY = dy)
                        dx < -threshold -> dismiss(v, toX = -v.width.toFloat(), toY = dy)
                        dy > threshold -> dismiss(v, toX = dx, toY = v.height * 2f)
                        else -> {
                            v.animate().translationX(0f).translationY(0f).alpha(1f)
                                .setDuration(200).start()
                            scheduleHide(v, 2000)
                        }
                    }
                    true
                }

                else -> false
            }
        }
    }


    private fun scheduleHide(view: View, delayMs: Long) {
        cancelHide()
        val r = Runnable { dismiss(view, toX = 0f, toY = view.height * 2f) }
        hideRunnable = r
        handler.postDelayed(r, delayMs)
    }

    private fun cancelHide() {
        hideRunnable?.let { handler.removeCallbacks(it) }
        hideRunnable = null
    }

    private fun dismiss(view: View, toX: Float, toY: Float) {
        cancelHide()
        view.setOnTouchListener(null)
        view.animate()
            .translationX(toX)
            .translationY(toY)
            .alpha(0f)
            .setDuration(200)
            .withEndAction { removeView(view) }
            .start()
    }

    private fun removeCurrent() {
        cancelHide()
        current?.let {
            it.animate().cancel()
            removeView(it)
        }
    }

    private fun removeView(view: View) {
        if (current === view) {
            pulseAnimator?.cancel()
            pulseAnimator = null
            currentRef = null
        }
        (view.parent as? ViewGroup)?.removeView(view)
    }

    private fun defaultAnchor(activity: Activity): View? {
        val mini = activity.findViewById<View>(R.id.miniPlayer)
        if (mini != null && mini.isShown) return mini
        return activity.findViewById(R.id.bottomNavigation)
    }

    private fun bottomOffset(content: ViewGroup, anchor: View?): Int {
        if (anchor == null || !anchor.isShown) return 0
        val a = IntArray(2)
        val c = IntArray(2)
        anchor.getLocationInWindow(a)
        content.getLocationInWindow(c)
        return (c[1] + content.height - a[1]).coerceAtLeast(0)
    }


    private fun startPulse(binding: ViewPulseSnackbarBinding) {
        val bg = binding.pulseText.background.mutate() as? GradientDrawable ?: return
        val strokePx = (1 * binding.root.resources.displayMetrics.density).toInt().coerceAtLeast(1)

        pulseAnimator?.cancel()
        pulseAnimator = ValueAnimator.ofInt(50, 255).apply {
            duration = 600
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                val alpha = it.animatedValue as Int
                bg.setStroke(strokePx, ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), alpha))
            }
            start()
        }
    }
}