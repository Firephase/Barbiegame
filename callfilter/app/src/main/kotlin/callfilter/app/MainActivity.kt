package callfilter.app

import android.app.Activity
import android.app.TimePickerDialog
import android.app.role.RoleManager
import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.time.LocalTime

class MainActivity : Activity() {
    private lateinit var store: SettingsStore
    private lateinit var roleStatus: TextView
    private lateinit var startBtn: Button
    private lateinit var endBtn: Button
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SettingsStore(this)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 40, 40, 40) }
        roleStatus = TextView(this)
        val roleBtn = Button(this).apply { text = "Назначить фильтром звонков"; setOnClickListener { requestRole() } }
        val enabled = Switch(this).apply {
            text = "Режим включён"; isChecked = store.enabled
            setOnCheckedChangeListener { _, c -> store.enabled = c }
        }
        startBtn = Button(this).apply { setOnClickListener { pickTime(store.start) { store.start = it; refresh() } } }
        endBtn = Button(this).apply { setOnClickListener { pickTime(store.end) { store.end = it; refresh() } } }
        val addBtn = Button(this).apply { text = "Добавить контакт со звуком"; setOnClickListener { pickContact() } }
        val hint = TextView(this).apply { text = "Нажмите на контакт, чтобы убрать его из списка" }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        listOf(roleStatus, roleBtn, enabled, startBtn, endBtn, addBtn, hint, list).forEach(root::addView)
        setContentView(android.widget.ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val held = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        roleStatus.text = if (held) "Фильтр активен ✓" else "Фильтр не назначен: без этого он не работает"
        startBtn.text = "Тишина с ${fmt(store.start)}"
        endBtn.text = "Тишина до ${fmt(store.end)}"
        list.removeAllViews()
        store.contacts.forEach { c ->
            list.addView(TextView(this).apply {
                text = "${c.name}  ${c.number}"; textSize = 16f; setPadding(0, 20, 0, 20)
                setOnClickListener { store.contacts = store.contacts - c; refresh() }
            })
        }
        if (store.contacts.isEmpty()) list.addView(TextView(this).apply { text = "Список пуст: ночью без звука будут все" })
    }

    private fun fmt(t: LocalTime) = "%02d:%02d".format(t.hour, t.minute)

    private fun pickTime(cur: LocalTime, onSet: (LocalTime) -> Unit) =
        TimePickerDialog(this, { _, h, m -> onSet(LocalTime.of(h, m)) }, cur.hour, cur.minute, true).show()

    private fun requestRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (!rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            Toast.makeText(this, "Роль недоступна на этом устройстве", Toast.LENGTH_LONG).show(); return
        }
        startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQ_ROLE)
    }

    // Выбор через системный пикер: разрешение READ_CONTACTS не нужно, доступ выдаётся к выбранной записи.
    private fun pickContact() =
        startActivityForResult(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI), REQ_CONTACT)

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CONTACT && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val number = c.getString(0).orEmpty()
                    val name = c.getString(1).orEmpty()
                    if (number.isNotBlank() && store.contacts.none { it.number == number }) {
                        store.contacts = store.contacts + AllowedContact(number, name)
                    }
                }
            }
        }
        refresh()
    }

    private companion object { const val REQ_ROLE = 1; const val REQ_CONTACT = 2 }
}
