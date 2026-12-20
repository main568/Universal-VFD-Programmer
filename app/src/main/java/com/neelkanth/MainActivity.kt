package com.neelkanth.vfd

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private var port: UsbSerialPort? = null
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var deviceSpinner: Spinner
    private lateinit var brandSpinner: Spinner
    private val devices = mutableListOf<UsbDevice>()
    private val actionUsbPermission = "com.neelkanth.vfd.USB_PERMISSION"

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == actionUsbPermission) {
                val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) && device != null) {
                    openDevice(device)
                } else {
                    setStatus("USB permission denied")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        registerReceiver(permissionReceiver, IntentFilter(actionUsbPermission), RECEIVER_NOT_EXPORTED)
        buildUi()
        refreshDevices()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFFF5F7FA.toInt())
        }
        val title = TextView(this).apply {
            text = "UNIVERSAL VFD PROGRAMMER"
            textSize = 21f
            setTextColor(0xFF102A43.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())
        root.addView(TextView(this).apply {
            text = "USB / Modbus RTU communication test"
            textSize = 13f; gravity = Gravity.CENTER
            setTextColor(0xFF52606D.toInt())
        }, matchWrap())

        brandSpinner = Spinner(this)
        brandSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Generic Modbus RTU", "ABB ACS380", "ABB ACS580", "Danfoss VLT", "Yaskawa CR700", "Delta ME300", "Schneider ATV320"))
        root.addView(label("Drive profile"))
        root.addView(brandSpinner, matchWrap())

        deviceSpinner = Spinner(this)
        root.addView(label("USB serial device"))
        root.addView(deviceSpinner, matchWrap())

        root.addView(button("Refresh USB devices") { refreshDevices() })
        root.addView(button("Connect selected USB device") { requestConnect() })

        status = TextView(this).apply {
            text = "Status: Not connected"; textSize = 15f
            setTextColor(0xFF9A3412.toInt()); setPadding(0, 18, 0, 12)
        }
        root.addView(status, matchWrap())

        root.addView(label("Modbus settings"))
        val settings = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val slave = EditText(this).apply { hint = "Slave ID"; setText("1"); inputType = 2 }
        val baud = EditText(this).apply { hint = "Baud"; setText("9600"); inputType = 2 }
        val parity = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Even", "None", "Odd"))
        }
        settings.addView(slave, LinearLayout.LayoutParams(0, 120, 1f))
        settings.addView(baud, LinearLayout.LayoutParams(0, 120, 1f))
        settings.addView(parity, LinearLayout.LayoutParams(0, 120, 1f))
        root.addView(settings)

        root.addView(label("Register test (generic Modbus only)"))
        val address = EditText(this).apply { hint = "Register address (decimal)"; setText("0"); inputType = 2 }
        val quantity = EditText(this).apply { hint = "Quantity"; setText("1"); inputType = 2 }
        root.addView(address, matchWrap())
        root.addView(quantity, matchWrap())
        root.addView(button("Read holding registers (03)") {
            val s = slave.text.toString().toIntOrNull() ?: 1
            val a = address.text.toString().toIntOrNull() ?: 0
            val q = quantity.text.toString().toIntOrNull() ?: 1
            sendModbus(ModbusRtu.readHoldingRegisters(s, a, q))
        })
        val writeValue = EditText(this).apply { hint = "Write value (0–65535)"; inputType = 2 }
        root.addView(writeValue, matchWrap())
        root.addView(button("Write single register (06)") {
            val s = slave.text.toString().toIntOrNull() ?: 1
            val a = address.text.toString().toIntOrNull() ?: 0
            val v = writeValue.text.toString().toIntOrNull()
            if (v == null) appendLog("Enter a valid write value")
            else sendModbus(ModbusRtu.writeSingleRegister(s, a, v))
        })

        root.addView(label("Communication log"))
        log = TextView(this).apply {
            textSize = 12f; setTextColor(0xFF243B53.toInt())
            setPadding(12, 12, 12, 12); setBackgroundColor(0xFFFFFFFF.toInt())
            text = "No communication yet."
        }
        val scroll = ScrollView(this)
        scroll.addView(log)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text; textSize = 14f; setTextColor(0xFF334E68.toInt())
        setPadding(0, 14, 0, 4)
    }
    private fun button(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text; setOnClickListener { action() }
    }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)

    private fun refreshDevices() {
        val drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        devices.clear()
        devices.addAll(drivers.map { it.device })
        val names = if (devices.isEmpty()) listOf("No USB serial devices detected")
            else devices.map { "USB ${it.vendorId.toString(16)}:${it.productId.toString(16)} – ${it.deviceName}" }
        deviceSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        appendLog("USB scan: ${devices.size} serial device(s) detected.")
        if (devices.isEmpty()) setStatus("No supported USB-serial adapter detected")
    }

    private fun requestConnect() {
        if (devices.isEmpty()) { refreshDevices(); return }
        val device = devices.getOrNull(deviceSpinner.selectedItemPosition) ?: return
        if (usbManager.hasPermission(device)) openDevice(device) else {
            val intent = PendingIntent.getBroadcast(this, 0, Intent(actionUsbPermission).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            usbManager.requestPermission(device, intent)
            setStatus("Waiting for USB permission…")
        }
    }

    private fun openDevice(device: UsbDevice) {
        executor.execute {
            try {
                val driver = UsbSerialProber.getDefaultProber().probeDevice(device)
                    ?: throw IllegalStateException("No supported USB serial driver for this device")
                val connection = usbManager.openDevice(device)
                    ?: throw IllegalStateException("Could not open USB device")
                val p = driver.ports.first()
                p.open(connection)
                p.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_EVEN)
                port?.close()
                port = p
                runOnUiThread { setStatus("USB serial connected – 9600, 8E1"); appendLog("Connected: ${device.deviceName}") }
            } catch (e: Exception) {
                runOnUiThread { setStatus("Connection failed"); appendLog("ERROR: ${e.message}") }
            }
        }
    }

    private fun sendModbus(frame: ByteArray) {
        val p = port
        if (p == null) { appendLog("Connect a supported USB-serial device first."); return }
        executor.execute {
            try {
                p.write(frame, 1500)
                val response = ByteArray(256)
                val count = p.read(response, 1500)
                val rx = response.copyOf(count)
                runOnUiThread {
                    appendLog("TX: ${ModbusRtu.hex(frame)}")
                    appendLog(if (count > 0) "RX: ${ModbusRtu.hex(rx)}" else "RX: timeout / no response")
                }
            } catch (e: Exception) {
                runOnUiThread { appendLog("Communication error: ${e.message}") }
            }
        }
    }

    private fun setStatus(value: String) { status.text = "Status: $value" }
    private fun appendLog(value: String) { log.append("\n$value") }

    override fun onDestroy() {
        try { unregisterReceiver(permissionReceiver) } catch (_: Exception) {}
        executor.execute { try { port?.close() } catch (_: Exception) {} }
        executor.shutdown()
        super.onDestroy()
    }
}
