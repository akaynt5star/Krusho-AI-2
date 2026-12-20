
package com.krusho.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.text.InputType

class MainActivity : Activity() {

    private lateinit var chat: LinearLayout
    private lateinit var input: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.rgb(16, 17, 20))

        val title = TextView(this)
        title.text = "Krusho AI"
        title.textSize = 23f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER
        title.setPadding(10, 25, 10, 25)
        root.addView(title)

        val scroll = ScrollView(this)
        chat = LinearLayout(this)
        chat.orientation = LinearLayout.VERTICAL
        chat.setPadding(16, 16, 16, 16)

        scroll.addView(chat)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0, 1f
            )
        )

        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.HORIZONTAL
        bottom.setPadding(10, 10, 10, 10)

        input = EditText(this)
        input.hint = "Спроси что-нибудь..."
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        input.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE

        bottom.addView(input, LinearLayout.LayoutParams(0, -2, 1f))

        val send = Button(this)
        send.text = "➤"
        bottom.addView(send)

        send.setOnClickListener {
            val question = input.text.toString().trim()

            if (question.isNotEmpty()) {
                addMessage(question, true)
                addMessage(
                    "Я получил вопрос. Локальная ИИ-модель ещё подключается.",
                    false
                )
                input.text.clear()
            }
        }

        root.addView(bottom)
        setContentView(root)

        addMessage("Привет! Я Krusho AI. Задавай вопросы!", false)
    }

    private fun addMessage(text: String, user: Boolean) {
        val message = TextView(this)
        message.text = text
        message.textSize = 16f
        message.setTextColor(Color.WHITE)
        message.setPadding(20, 15, 20, 15)

        message.setBackgroundColor(
            if (user) Color.rgb(36, 91, 213)
            else Color.rgb(36, 38, 44)
        )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(0, 8, 0, 8)
        params.gravity = if (user) Gravity.END else Gravity.START

        chat.addView(message, params)
    }
}
