
package com.krusho.ai

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.Gravity
import android.widget.*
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

    private lateinit var status: TextView
    private val worker = Executors.newSingleThreadExecutor()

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

        status = TextView(this)
        status.text = nativeGetStatus()
        status.textSize = 16f
        status.setTextColor(Color.GREEN)
        status.gravity = Gravity.CENTER
        status.setPadding(10, 30, 10, 30)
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

        val input = EditText(this)
        input.hint = "Напиши сообщение..."
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        root.addView(input)

        val send = Button(this)
        send.text = "ОТПРАВИТЬ"
        root.addView(send)

        send.setOnClickListener {
            Toast.makeText(
                this,
                "Генерацию ответов подключим следующим шагом.",
                Toast.LENGTH_SHORT
            ).show()
        }

        setContentView(root)
    }

    @Deprecated("Используется для выбора файла модели")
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

                contentResolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "Не удалось открыть файл" }

                    FileOutputStream(modelFile).use { output ->
                        input.copyTo(output)
                    }
                }

                runOnUiThread {
                    status.text = "Загружаю модель в память..."
                }

                val loaded = nativeLoadModel(modelFile.absolutePath)

                runOnUiThread {
                    status.text = if (loaded) {
                        "Модель загружена! Krusho AI готов."
                    } else {
                        "Не удалось загрузить модель. Проверь GGUF-файл и память телефона."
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
