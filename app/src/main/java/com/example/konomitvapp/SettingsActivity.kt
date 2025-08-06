package com.example.konomitvapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import androidx.core.content.edit
import android.widget.TextView
import android.widget.*

class SettingsActivity : AppCompatActivity() {

    private val urlKeys = listOf(
        "webview_url_1",
        "webview_url_2",
        "webview_url_3",
        "webview_url_4",
        "webview_url_5"
    )
    private val selectedUrlKey = "selected_url_index"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = 32
            setPadding(padding, padding, padding, padding)
        }

        val hintText = TextView(this).apply {
            text = "例: https://aa-bb-cc-dd.local.konomi.tv:7000"
            textSize = 14f
            setPadding(0, 0, 0, 16)
        }

        // それぞれのURLを読み込み（なければ空文字）
        val urlInputs = urlKeys.mapIndexed { index, key ->
            EditText(this).apply {
                hint = "URLパターン ${index + 1}"
                setText(prefs.getString(key, ""))
            }
        }

        val radioGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
        }

        val radioButtons = urlInputs.mapIndexed { index, _ ->
            RadioButton(this).apply {
                // res/values/strings.xml空文字列を取得
                text = getString(R.string.use_this_url, index + 1)

                id = index  // ここを固定のインデックスにする
                isChecked = (index == 0)
            }.also {
                radioGroup.addView(it)
            }
        }

        // 選択状態を復元。なければ0を選択
        val savedSelectedIndex = prefs.getInt(selectedUrlKey, 0).coerceIn(0..urlInputs.size - 1)
        radioGroup.check(savedSelectedIndex)

        radioButtons.getOrNull(savedSelectedIndex)?.isChecked = true

        val saveButton = Button(this).apply {
            text = "保存して戻る"
            setOnClickListener {
                //val selectedId = radioGroup.checkedRadioButtonId.coerceIn(0, urlInputs.size - 1)
                val selectedId = radioGroup.checkedRadioButtonId

                // URLをそれぞれ保存
                urlInputs.forEachIndexed { i, editText ->
                    prefs.edit {
                        putString(urlKeys[i], editText.text.toString())
                    }
                }
                // 選択中のURLのインデックスも保存
                prefs.edit {
                    putInt(selectedUrlKey, selectedId)
                }

                finish()
            }
        }

        layout.addView(hintText)
        layout.addView(radioGroup)
        urlInputs.forEach { input ->
            layout.addView(input)
        }
        // layoutにRadioGroupを追加（RadioButtonはRadioGroupにまとめてあるので個別追加は不要）
        layout.addView(saveButton)

        setContentView(layout)
    }
}
