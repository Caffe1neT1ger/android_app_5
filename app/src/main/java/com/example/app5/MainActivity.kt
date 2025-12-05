package com.example.app5

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.rotationMatrix
import java.io.File

class MainActivity : AppCompatActivity() {

    // Переменные объектов UI
    private lateinit var tvContent: TextView
    private lateinit var btnRead: Button
    private lateinit var btnEdit: Button
    private lateinit var btnToggle: ImageButton


    // Имя файла
    private val FILE_NAME = "notes.txt"
    // Ключи  SharedPreferences для аутентифкационных данных
    private val PREFS_NAME = "auth_prefs"
    private val KEY_LOGIN = "login"
    private val KEY_PASSWORD = "password"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)



        // Привязка UI‑элементов
        tvContent = findViewById(R.id.tv_content)
        btnRead = findViewById(R.id.btn_read)
        btnEdit = findViewById(R.id.btn_edit)
        btnToggle = findViewById(R.id.btn_toggle)



        // Проверка существования файла
        ensureFileExists()

        // При нажатии любой кнопки сначала проверяем логин/пароль
        btnRead.setOnClickListener { auth { readFileIntoView() } }
        btnEdit.setOnClickListener { auth { showEditDialog() } }
        btnToggle.setOnClickListener { togglePanel() }

        // Оторбражение текста из файла при заупске приложения
        readFileIntoView()
    }

    // Переключение видимости нижней панели
    private fun togglePanel() {
        // Объект панели с кнопками
        val panel = findViewById<LinearLayout>(R.id.button_panel)
        // Проверка на видимость панели
        if (panel.visibility == View.VISIBLE) {
            panel.visibility = View.GONE
            btnToggle.setImageResource(R.drawable.tmp_arrow)
            btnToggle.animate().rotationBy(180F).start()
        } else {
            panel.visibility = View.VISIBLE       // показать
            btnToggle.setImageResource(R.drawable.tmp_arrow)
            btnToggle.animate().rotationBy(180F).start()
        }
    }

    // Проверка наличия файла, если его нет, то создает новый
    private fun ensureFileExists() {
        val file = File(filesDir, FILE_NAME)
        if (!file.exists()) file.writeText("")
    }

    // Чтение файла и вывод его содержимого в TextView
    private fun readFileIntoView() {
        val text = File(filesDir, FILE_NAME).readText()
        tvContent.text = text
    }

    // Форма диалога для изменения текста
    private fun showEditDialog() {
        // Текущее содержание файла
        val currentText = File(filesDir, FILE_NAME).readText()

        // EditText, куда пользователь вводит новый текст
        val edit = EditText(this).apply {
            setText(currentText)
            setSelection(currentText.length) // курсор в конец
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 5
        }

        // Диалог с EditText
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.edit))
            .setView(edit)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                // Сохранение нового текста
                File(filesDir, FILE_NAME).writeText(edit.text.toString())
                // Вывод текста на экран
                readFileIntoView()
                Toast.makeText(this, getString(R.string.saved), Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }


    private fun auth(onSuccess: () -> Unit) {
        // Получение аутентифкационных данных из Shared preferences
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Чтение полей логина и пароля
        val savedLogin = prefs.getString(KEY_LOGIN, null)
        val savedPassword = prefs.getString(KEY_PASSWORD, null)

        // Отображение разметки и привязка UI
        val dialogView = layoutInflater.inflate(R.layout.dialog_auth, null)
        val etLogin = dialogView.findViewById<EditText>(R.id.et_login)
        val etPassword = dialogView.findViewById<EditText>(R.id.et_password)

        // Автоподстановка данных
        etLogin.setText(savedLogin)
        etPassword.setText(savedPassword)

        // Создание диалога
        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.auth_title))
            .setView(dialogView)
            .setPositiveButton(getString(R.string.ok), null)
            .setNegativeButton(getString(R.string.cancel), null)
            .create()

        // Обработчик кнопки OK
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val enteredLogin = etLogin.text.toString()
                val enteredPassword = etPassword.text.toString()

                // Если не сохранены данные для входа
                if (savedLogin.isNullOrEmpty() && savedPassword.isNullOrEmpty()) {
                    // Сохраняем в share preferences
                    prefs.edit()
                        .putString(KEY_LOGIN, enteredLogin)
                        .putString(KEY_PASSWORD, enteredPassword)
                        .apply()
                    dialog.dismiss()
                    onSuccess()
                } else {
                    // Налчиче сохранённых данных и проверка введенных
                    if (enteredLogin == savedLogin && enteredPassword == savedPassword) {
                        dialog.dismiss()
                        onSuccess()
                    } else {
                        // Ошибка – не закрываем диалог, просто показываем тост
                        Toast.makeText(
                            this,
                            getString(R.string.auth_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        dialog.show()
    }
}
