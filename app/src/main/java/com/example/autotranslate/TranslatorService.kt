package com.example.autotranslate

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

class TranslatorService : AccessibilityService() {

    data class Item(val rect: Rect, val text: String)

    companion object {
        @Volatile
        var instance: TranslatorService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var overlay: OverlayView? = null

    // "" = bỏ qua (đã đúng ngôn ngữ đích / không nhận diện được / không hỗ trợ)
    private val cache = HashMap<String, String>()
    private val pending = HashSet<String>()
    private val translators = HashMap<String, Translator>()
    private val langId by lazy { LanguageIdentification.getClient() }

    private var items: List<Item> = emptyList()
    private val scanRunnable = Runnable { scan() }
    private var enabled = true
    private var target = "vi"

    override fun onServiceConnected() {
        super.onServiceConnected()
        val view = OverlayView(this)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        (getSystemService(WINDOW_SERVICE) as WindowManager).addView(view, lp)
        overlay = view
        instance = this
        enabled = Prefs.isEnabled(this)
        target = Prefs.targetLang(this)
        if (enabled) schedule(300)
    }

    fun onToggle() {
        enabled = Prefs.isEnabled(this)
        handler.removeCallbacks(scanRunnable)
        if (enabled) {
            schedule(100)
        } else {
            items = emptyList()
            overlay?.clear()
        }
    }

    fun onTargetChanged() {
        target = Prefs.targetLang(this)
        cache.clear()
        pending.clear()
        translators.values.forEach { it.close() }
        translators.clear()
        items = emptyList()
        overlay?.clear()
        if (enabled) schedule(100)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!enabled) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                overlay?.clear()
                schedule(350)
            }
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                overlay?.clear()
                schedule(500)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> schedule(500)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        handler.removeCallbacks(scanRunnable)
        overlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        overlay = null
        translators.values.forEach { it.close() }
        super.onDestroy()
    }

    private fun schedule(delayMs: Long) {
        handler.removeCallbacks(scanRunnable)
        handler.postDelayed(scanRunnable, delayMs)
    }

    private fun scan() {
        if (!enabled) return
        val root = rootInActiveWindow ?: return
        val list = ArrayList<Item>()
        collect(root, list, 0)
        items = list
        render()
        for (item in list) request(item.text)
    }

    private fun collect(node: AccessibilityNodeInfo, out: MutableList<Item>, depth: Int) {
        if (depth > 40 || !node.isVisibleToUser) return
        if (node.packageName?.toString() == packageName) return

        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty() && !node.isEditable && text.length in 2..400) {
            val r = Rect()
            node.getBoundsInScreen(r)
            if (!r.isEmpty) out.add(Item(r, text))
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collect(child, out, depth + 1)
        }
    }

    private fun render() {
        if (!enabled) return
        val shown = items.mapNotNull {
            val t = cache[it.text]
            if (t.isNullOrEmpty() || t == it.text) null else Item(it.rect, t)
        }
        overlay?.setItems(shown)
    }

    private fun request(text: String) {
        if (cache.containsKey(text) || !pending.add(text)) return
        val tgt = target

        langId.identifyLanguage(text)
            .addOnSuccessListener { tag ->
                if (tgt != target) return@addOnSuccessListener
                val base = tag.substringBefore('-')
                val src = if (tag == "und" || base == tgt) null
                else TranslateLanguage.fromLanguageTag(tag)
                if (src == null) {
                    cache[text] = ""
                    pending.remove(text)
                    return@addOnSuccessListener
                }
                val tr = translators.getOrPut("$src>$tgt") {
                    Translation.getClient(
                        TranslatorOptions.Builder()
                            .setSourceLanguage(src)
                            .setTargetLanguage(tgt)
                            .build()
                    )
                }
                tr.downloadModelIfNeeded(DownloadConditions.Builder().build())
                    .addOnSuccessListener {
                        tr.translate(text)
                            .addOnSuccessListener { out ->
                                if (tgt == target) {
                                    cache[text] = out
                                    pending.remove(text)
                                    render()
                                }
                            }
                            .addOnFailureListener { pending.remove(text) }
                    }
                    .addOnFailureListener { pending.remove(text) }
            }
            .addOnFailureListener { pending.remove(text) }
    }
}
