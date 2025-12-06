package com.example.app5

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.location.LocationRequest
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.tasks.await
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale


class MainActivity : AppCompatActivity() {

    // Переменные объектов UI
    private lateinit var tvContent: TextView
    private lateinit var btnRead: Button
    private lateinit var btnEdit: Button
    private lateinit var btnDelete: Button
    private lateinit var btnToggle: ImageButton

    private var pendingLocationAction: (() -> Unit)? = null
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
        btnDelete = findViewById(R.id.btn_delete)
        btnToggle = findViewById(R.id.btn_toggle)



        // Проверка существования файла
        ensureFileExists()

        requestLocationPermission(this, 100)

        // При нажатии любой кнопки сначала проверяем логин/пароль
        btnRead.setOnClickListener { auth { readFileIntoView() } }
        btnEdit.setOnClickListener { auth { showEditDialog() } }
        btnToggle.setOnClickListener { togglePanel() }
        btnDelete.setOnClickListener { auth { deleteFile() } }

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
        ensureFileExists()
        val text = File(filesDir, FILE_NAME).readText()
        if (text.isEmpty()){
            tvContent.text = "Список заметок пуст"
        }
        else {
            tvContent.text = text
        }
    }

    private fun deleteFile() {
        val result = File(filesDir, FILE_NAME).delete()
        if (result){
            tvContent.text = "Список заметок пуст"
        } else {
            Toast.makeText(this, getString(R.string.delete_error), Toast.LENGTH_SHORT).show()
        }
    }

    fun requestLocationPermission(context: Context, requestCode: Int) {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (!permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
            ActivityCompat.requestPermissions(context as android.app.Activity, permissions, requestCode)
        }
    }

    fun getLocation(context: Context): String {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var location: Location? = null

        try {
            location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        } catch (e: SecurityException) {
            return "Permission denied"
        }

        return if (location != null) {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            val address = addresses?.getOrNull(0)?.getAddressLine(0) ?: "Unknown location"
            val latitude = String.format("%.2f", location.latitude)
            val longitude = String.format("%.2f", location.longitude)
            "${latitude}, ${longitude}, $address"
        } else {
            "Location not available"
        }
    }
    // Форма диалога для изменения текста
    @RequiresApi(Build.VERSION_CODES.O)
    private fun showEditDialog() {
        // Текущее содержание файла
        val currentText = File(filesDir, FILE_NAME).readText()
        val now = LocalDateTime.now()

        // Форматтер согласно переданному шаблону
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        // Преобразуем в строку
        val currentDateTime = "Дата/Время: "+now.format(formatter)
        // EditText, куда пользователь вводит новый текст
        val edit = EditText(this).apply {
            setText("")
            setSelection(0) // курсор в конец
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 5
        }
        val myLocation = "Локация: "+getLocation(this)

        // Диалог с EditText
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.edit))
            .setView(edit)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                // Сохранение нового текста
                File(filesDir, FILE_NAME).writeText(currentText +"\n\n-------------\n"+currentDateTime+"\n"+myLocation+"\n"+"Заметка: "+edit.text.toString())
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
