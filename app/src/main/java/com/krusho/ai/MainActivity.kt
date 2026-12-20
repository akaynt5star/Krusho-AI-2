
package com.krusho.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        init {
            System.loadLibrary("krusho")
        }
        private const val PICK_MODEL = 1001
    }

    private external fun nativeGetStatus(): String
    private external fun nativeLoadModel(path: String): Boolean
    private external fun nativeGenerate(prompt: String): String

    private lateinit var status: TextView
    private lateinit var chat: LinearLayout
    private lateinit var input: EditText

    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(20, 20, 20, 20)
        root.setBackgroundColor(Color.rgb(18, 18, 18))

        val title = TextView(this)
        title.text = "KRUSHO AI"
        title.textSize = 26f
        title.gravity = Gravity.CENTER
        title.setTextColor(Color.WHITE)
        root.addView(title)

        status = TextView(this)
        status.text = nativeGetStatus()
        status.textSize = 14f
        status.setTextColor(Color.GREEN)
        status.gravity = Gravity.CENTER
        root.addView(status)

        val choose = Button(this)
        choose.text = "ВЫБРАТЬ GGUF-МОДЕЛЬ"
        root.addView(choose)

        choose.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "*/*"
            startActivityForResult(intent, PICK_MODEL)
        }

        val scroll = ScrollView(this)
        chat = LinearLayout(this)
        chat.orientation = LinearLayout.VERTICAL
        scroll.addView(chat)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        input = EditText(this)
        input.hint = "Напиши сообщение..."
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        root.addView(input)

        val send = Button(this)
        send.text = "ОТПРАВИТЬ"
        root.addView(send)

        send.setOnClickListener {
            val message = input.text.toString().trim()

            if (message.isEmpty()) return@setOnClickListener

            addMessage("Ты: $message")
            input.text.clear()

            send.isEnabled = false
            addMessage("Krusho AI: думаю...")

            worker.execute {
                val answer = try {
                    nativeGenerate(message)
                } catch (e: Exception) {
                    "Ошибка: ${e.message}"
                }

                runOnUiThread {
                    if (chat.childCount > 0) {
                        chat.removeViewAt(chat.childCount - 1)
                    }
                    addMessage("Krusho AI: $answer")
                    send.isEnabled = true
                }
            }
        }

        setContentView(root)
    }

    private fun addMessage(message: String) {
        val text = TextView(this)
        text.text = message
        text.textSize = 16f
        text.setTextColor(Color.WHITE)
        text.setPadding(12, 12, 12, 12)
        chat.addView(text)
    }

    @Deprecated("Используется для выбора модели")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != PICK_MODEL || resultCode != RESULT_OK) return

        val uri: Uri = data?.data ?: return
        status.text = "Копирование модели..."

        worker.execute {
            try {
                val modelFile = File(filesDir, "model.gguf")

                contentResolver.openInputStream(uri).use { stream ->
                    requireNotNull(stream)
                    FileOutputStream(modelFile).use { output ->
                        stream.copyTo(output)
                    }
                }

                val loaded = nativeLoadModel(modelFile.absolutePath)

                runOnUiThread {
                    status.text = if (loaded) {
                        "Модель загружена! Krusho AI готов."
                    } else {
                        "Ошибка загрузки модели."
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Ошибка: ${e.message}"
                }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
