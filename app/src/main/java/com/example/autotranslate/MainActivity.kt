package com.example.autotranslate

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var toggle: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val pad = (24 * d).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }

        toggle = Switch(this).apply {
            textSize = 20f
            text = "Tự động dịch  "
            isChecked = Prefs.isEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setEnabled(this@MainActivity, checked) }
        }

        val label = TextView(this).apply {
            textSize = 16f
            text = "Dịch sang ngôn ngữ:"
            setPadding(0, pad, 0, (8 * d).toInt())
        }

        // Danh sách toàn bộ ngôn ngữ ML Kit hỗ trợ, tên hiển thị bằng tiếng Việt
        val viLocale = Locale("vi")
        val langs = TranslateLanguage.getAllLanguages()
            .map { it to Locale.forLanguageTag(it).getDisplayLanguage(viLocale).replaceFirstChar { c -> c.uppercase() } }
            .sortedBy { it.second }
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                langs.map { it.second }
            )
            setSelection(langs.indexOfFirst { it.first == Prefs.targetLang(this@MainActivity) }.coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    val tag = langs[pos].first
                    if (tag != Prefs.targetLang(this@MainActivity)) {
                        Prefs.setTargetLang(this@MainActivity, tag)
                    }
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }

        val info = TextView(this).apply {
            textSize = 15f
            setPadding(0, pad, 0, pad)
            text = "Cách dùng:\n\n" +
                "1. Bấm nút bên dưới, vào \"Ứng dụng đã cài đặt\" > \"Tự Động Dịch\" > Bật.\n" +
                "2. Chọn ngôn ngữ muốn dịch sang ở ô phía trên.\n" +
                "3. Dùng công tắc để bật/tắt dịch. Cũng có thể thêm ô \"Tự Động Dịch\" vào thanh cài đặt nhanh (vuốt xuống > biểu tượng bút chì) để bật/tắt nhanh khi đang dùng app khác.\n\n" +
                "App tự nhận diện ngôn ngữ gốc của chữ trên màn hình và dịch sang ngôn ngữ bạn chọn (chữ đã đúng ngôn ngữ đó thì bỏ qua). Lần đầu dùng mỗi cặp ngôn ngữ, app tải gói dịch (khoảng 30MB mỗi ngôn ngữ) nên cần có mạng, sau đó dịch offline."
        }

        val btn = Button(this).apply {
            text = "Mở cài đặt Trợ năng"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        val footer = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, 0)
            text = "Sản phẩm của: SISO Interactive"
        }

        root.addView(toggle)
        root.addView(label)
        root.addView(spinner)
        root.addView(info)
        root.addView(btn)
        root.addView(footer)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        toggle.isChecked = Prefs.isEnabled(this)
    }
}
