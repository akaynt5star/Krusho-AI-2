
package com.krusho.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    companion object {
        init {
            System.loadLibrary("krusho")
        }
    }

    external fun nativeGetStatus(): String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(24, 24, 24, 24)
        root.setBackgroundColor(Color.rgb(18, 18, 18))

        val title = TextView(this)
        title.text = "KRUSHO AI"
        title.textSize = 28f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER
        root.addView(title)

        val status = TextView(this)
        status.text = try {
            nativeGetStatus()
        } catch (e: Exception) {
            "Ошибка движка: ${e.message}"
        }
        status.textSize = 16f
        status.setTextColor(Color.GREEN)
        status.gravity = Gravity.CENTER
        status.setPadding(10, 40, 10, 40)
        root.addView(status)

        val input = EditText(this)
        input.hint = "Напиши сообщение..."
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        root.addView(input)

        val send = Button(this)
        send.text = "ОТПРАВИТЬ"
        root.addView(send)

        send.setOnClickListener {
            val message = input.text.toString()
            if (message.isNotBlank()) {
                Toast.makeText(
                    this,
                    "Сообщение принято: $message",
                    Toast.LENGTH_SHORT
                ).show()
                input.text.clear()
            }
        }

        setContentView(root)
    }
}
