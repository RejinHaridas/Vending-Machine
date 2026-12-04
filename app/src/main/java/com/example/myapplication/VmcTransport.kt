package com.example.myapplication

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import android.util.Log
import java.net.Socket

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager

import android.os.Handler
import android.os.Looper


import com.hoho.android.usbserial.driver.CdcAcmSerialDriver


interface VmcTransport {
    var onPacket: ((ByteArray) -> Unit)?
    fun connect()
    fun send(data: ByteArray): Boolean
    fun close()
}

// Collects incoming bytes into complete packets (EF ... FE)
class VmcFrameAssembler(private val onFrame: (ByteArray) -> Unit) {
    private var buf = ByteArray(0)

    @Synchronized
    fun feed(data: ByteArray, len: Int = data.size) {
        buf += data.copyOf(len)
        while (true) {
            val start = buf.indexOf(0xEF.toByte())
            if (start < 0) { buf = ByteArray(0); return }
            if (start > 0) buf = buf.copyOfRange(start, buf.size)
            if (buf.size < 3) return
            val total = (buf[2].toInt() and 0xFF) + 5
            if (buf.size < total) return
            if (buf[total - 1] == 0xFE.toByte()) {
                onFrame(buf.copyOfRange(0, total))
                buf = buf.copyOfRange(total, buf.size)
            } else {
                buf = buf.copyOfRange(1, buf.size)
            }
        }
    }
}

// Emulator: 10.0.2.2 means "the PC running the emulator"
class SocketTransport(
    private val host: String = "10.0.2.2",
    private val port: Int = 5000
) : VmcTransport {

    override var onPacket: ((ByteArray) -> Unit)? = null
    private var socket: Socket? = null
    private val assembler = VmcFrameAssembler { onPacket?.invoke(it) }

    override fun connect() {
        Thread {
            try {
                val s = Socket(host, port)
                socket = s
                Log.d("VMC_UART", "Connected to bridge")
                val b = ByteArray(256)
                val ins = s.getInputStream()
                while (true) {
                    val n = ins.read(b)
                    if (n < 0) break
                    assembler.feed(b, n)
                }
            } catch (e: Exception) {
                Log.e("VMC_UART", "Socket error: ${e.message}")
            }
        }.start()
    }

    override fun send(data: ByteArray): Boolean = try {
        val out = socket?.getOutputStream()
        out?.write(data)
        out?.flush()
        Log.d("VMC_UART", "TX: ${VmcProtocol.toHexString(data)}")
        out != null
    } catch (e: Exception) { false }

    override fun close() {
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }
}
class NativeSerialTransport(
    private val path: String = "/dev/ttyS4",
    private val baud: Int = 9600
) : VmcTransport {

    override var onPacket: ((ByteArray) -> Unit)? = null
    private var input: FileInputStream? = null
    private var output: FileOutputStream? = null
    @Volatile private var running = false

    private val assembler = VmcFrameAssembler { frame ->
        Log.d("VMC_UART", "RX: ${VmcProtocol.toHexString(frame)}")
        onPacket?.invoke(frame)
    }

    private val textBuf = StringBuilder()

    private fun feedText(b: ByteArray, n: Int) {
        for (i in 0 until n) {
            val ch = b[i].toInt() and 0xFF
            when {
                ch == 0x0A -> {
                    val line = textBuf.toString().trim()
                    textBuf.setLength(0)
                    if (line.isNotEmpty()) {
                        Log.d("VMC_UART", "RX: $line")
                        onPacket?.invoke(line.toByteArray(Charsets.US_ASCII))
                    }
                }
                ch == 0x0D -> { }
                ch in 0x20..0x7E -> {
                    if (textBuf.length < 64) textBuf.append(ch.toChar()) else textBuf.setLength(0)
                }
                else -> { }          // ignore noise bytes (FF, 7F, ...)
            }
        }
    }
    // Runs a shell command, returns (exit code, combined stdout+stderr)
    private fun run(cmd: String): Pair<Int, String> = try {
        val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", "$cmd 2>&1"))
        val text = p.inputStream.bufferedReader().readText().trim()
        p.waitFor() to text
    } catch (e: Exception) {
        -1 to (e.message ?: "exception")
    }

    @Synchronized
    override fun connect() {
        if (running) return

        val f = File(path)
        Log.d("VMC_UART", "exists=${f.exists()} canRead=${f.canRead()} canWrite=${f.canWrite()}")

        if (!f.canRead() || !f.canWrite()) run("su -c 'chmod 666 $path'")
        if (!f.canRead() || !f.canWrite()) {
            Log.e("VMC_UART", "No access to $path (permissions/SELinux)")
            return
        }

        try {
            input = FileInputStream(f)
            output = FileOutputStream(f)
        } catch (e: Exception) {
            Log.e("VMC_UART", "Open failed: ${e.message}")
            close()
            return
        }

        // Configure AFTER opening, so the raw settings stay while the app holds the port
        // Configure AFTER opening, so the settings stay while the app holds the port.
        // Every flag is set explicitly, because this board's "stty raw" only clears some of them.
        val groups = listOf(


            "$baud", "cs8", "-parenb", "-cstopb", "-crtscts", "clocal", "cread",
            "-ignpar", "-inpck", "-istrip", "-inlcr", "-igncr", "-icrnl",
            "-ixon", "-ixoff", "-iuclc", "-ixany", "-imaxbel",
            "-opost", "-onlcr", "-ocrnl",
            "-isig", "-icanon", "-iexten",
            "-echo", "-echoe", "-echok", "-echonl", "-echoctl", "-echoke",
            "min 1", "time 0"
        )
        val bulk = run("stty -F $path raw ${groups.joinToString(" ")}")
        if (bulk.first != 0) {
            Log.w("VMC_UART", "bulk stty failed (${bulk.first}): ${bulk.second}")
            // One flag may be unsupported: apply them one at a time and log the ones that fail
            for (g in groups) {
                val r = run("stty -F $path $g")
                if (r.first != 0) Log.w("VMC_UART", "flag '$g' failed: ${r.second}")
            }
        }
        Log.d("VMC_UART", "stty bulk ok=${bulk.first == 0}")
        // Show the actual port state, so we can see if raw mode really applied
        val dump = run("stty -F $path -a").second.replace("\n", " | ")
        Log.d("VMC_UART", "stty now: $dump")

        running = true
        Thread {
            val b = ByteArray(256)
            try {
                while (running) {
                    val n = input?.read(b) ?: break
                    if (n < 0) break
                    if (n > 0) {
                        feedText(b,n)
                    }
                }
            } catch (e: Exception) {
                Log.e("VMC_UART", "Read error: ${e.message}")
            }
            Log.w("VMC_UART", "Read loop ended")
            running = false
        }.apply { isDaemon = true }.start()

        Log.d("VMC_UART", "Connected $path @ $baud 8N1")
    }

    @Synchronized
    override fun send(data: ByteArray): Boolean {
        if (!running) connect()          // try once more if the port isn't open
        val out = output
        if (!running || out == null) {
            Log.e("VMC_UART", "send(): port not open")
            return false
        }
        return try {
            out.write(data)
            out.flush()
            Log.d("VMC_UART", "TX: ${String(data, Charsets.US_ASCII).trim()}")
            true
        } catch (e: Exception) {
            Log.e("VMC_UART", "Write failed: ${e.message}")
            false
        }
    }

    @Synchronized
    override fun close() {
        running = false
        try { input?.close() } catch (_: Exception) {}
        try { output?.close() } catch (_: Exception) {}
        input = null
        output = null
    }
}


class UsbSerialTransport(
    context: Context,
    private val baud: Int = 9600
) : VmcTransport {

    companion object {
        private const val TAG = "VMC_UART"
        private const val FTDI_VID = 0x0403          // FT232RL is 0403:6001
        private const val RESCAN_MS = 2_000L
    }

    private val appContext = context.applicationContext
    private val usb = appContext.getSystemService(Context.USB_SERVICE) as UsbManager
    private val main = Handler(Looper.getMainLooper())
    private val permissionAction = "com.example.myapplication.USB_PERMISSION"

    override var onPacket: ((ByteArray) -> Unit)? = null

    private var port: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private val textBuf = StringBuilder()

    private var running = false
    private var permissionPending = false
    private var permissionDenied = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                permissionAction -> {
                    permissionPending = false
                    if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                        Log.d(TAG, "USB permission granted")
                        if (running) main.post { tryOpen() }
                    } else {
                        permissionDenied = true
                        Log.e(TAG, "USB permission denied (replug to be asked again)")
                    }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Log.w(TAG, "USB device detached")
                    permissionPending = false
                    permissionDenied = false
                    closePort()                      // the scan loop reopens it on replug
                }
            }
        }
    }

    private val scanTask = object : Runnable {
        override fun run() {
            if (!running) return
            if (port == null) tryOpen()
            main.postDelayed(this, RESCAN_MS)
        }
    }

    override fun connect() {
        if (running) return
        running = true
        ContextCompat.registerReceiver(
            appContext, receiver,
            IntentFilter().apply {
                addAction(permissionAction)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        main.post(scanTask)
    }

    private fun tryOpen() {
        if (port != null) return

        val driver = UsbSerialProber.getDefaultProber().findAllDrivers(usb)
            .firstOrNull { it.device.vendorId == FTDI_VID } ?: return

        if (!usb.hasPermission(driver.device)) {
            if (permissionPending || permissionDenied) return
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pi = PendingIntent.getBroadcast(
                appContext, 0,
                Intent(permissionAction).setPackage(appContext.packageName),
                flags
            )
            permissionPending = true
            usb.requestPermission(driver.device, pi)
            Log.d(TAG, "USB permission requested")
            return
        }

        val conn = usb.openDevice(driver.device)
        if (conn == null) {
            Log.e(TAG, "openDevice returned null")
            return
        }

        try {
            val p = driver.ports[0]
            p.open(conn)
            p.setParameters(baud, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            port = p
            ioManager = SerialInputOutputManager(p, object : SerialInputOutputManager.Listener {
                override fun onNewData(data: ByteArray) { feedText(data) }
                override fun onRunError(e: Exception) {
                    Log.e(TAG, "USB I/O error: ${e.message}")
                    main.post { closePort() }        // the scan loop reopens it
                }
            }).also { it.start() }
            Log.d(TAG, "FT232 connected at $baud baud")
        } catch (e: Exception) {
            Log.e(TAG, "Port open failed: ${e.message}")
            try { conn.close() } catch (_: Exception) {}
            closePort()
        }
    }

    private fun feedText(b: ByteArray) {
        for (byte in b) {
            val ch = byte.toInt() and 0xFF
            when {
                ch == 0x0A -> {
                    val line = textBuf.toString().trim()
                    textBuf.setLength(0)
                    if (line.isNotEmpty()) {
                        Log.d(TAG, "RX: $line")
                        onPacket?.invoke(line.toByteArray(Charsets.US_ASCII))
                    }
                }
                ch == 0x0D -> { }
                ch in 0x20..0x7E -> {
                    if (textBuf.length < 64) textBuf.append(ch.toChar()) else textBuf.setLength(0)
                }
                else -> { }
            }
        }
    }

    override fun send(data: ByteArray): Boolean {
        val p = port ?: return false
        return try {
            p.write(data, 1000)
            Log.d(TAG, "TX: ${VmcProtocol.toHexString(data)}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Write failed: ${e.message}")
            false
        }
    }

    private fun closePort() {
        ioManager?.stop(); ioManager = null
        try { port?.close() } catch (_: Exception) {}
        port = null
        textBuf.setLength(0)
    }

    override fun close() {
        running = false
        main.removeCallbacks(scanTask)
        try { appContext.unregisterReceiver(receiver) } catch (_: Exception) {}
        closePort()
    }
}

class Stm32UsbCdcTransport(context: Context) : VmcTransport {

    companion object {
        private const val TAG = "STM32_USB"
        private const val STM_VID = 0x0483      // ST default (CubeMX USBD_VID = 1155)
        private const val STM_PID = 0x5740      // ST virtual COM port (CubeMX USBD_PID_FS = 22336)
        private const val RESCAN_MS = 2_000L
    }

    private val appContext = context.applicationContext
    private val usb = appContext.getSystemService(Context.USB_SERVICE) as UsbManager
    private val main = Handler(Looper.getMainLooper())
    private val permissionAction = "com.example.myapplication.STM32_USB_PERMISSION"

    override var onPacket: ((ByteArray) -> Unit)? = null

    private var port: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private val textBuf = StringBuilder()

    private var running = false
    private var permissionPending = false
    private var permissionDenied = false
    private var lastDeviceSig = ""

    // The default prober does not know ST's ID, so add it as a CDC device
    private val prober: UsbSerialProber by lazy {
        val table = UsbSerialProber.getDefaultProbeTable()
        table.addProduct(STM_VID, STM_PID, CdcAcmSerialDriver::class.java)
        UsbSerialProber(table)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                permissionAction -> {
                    permissionPending = false
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    if (granted) {
                        Log.d(TAG, "USB permission granted")
                        if (running) main.post { tryOpen() }
                    } else {
                        permissionDenied = true
                        Log.e(TAG, "USB permission denied (replug the device to be asked again)")
                    }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Log.w(TAG, "USB device detached")
                    permissionPending = false
                    permissionDenied = false
                    closePort()                 // the scan loop reconnects when it comes back
                }
            }
        }
    }

    private val scanTask = object : Runnable {
        override fun run() {
            if (!running) return
            if (port == null) tryOpen()
            main.postDelayed(this, RESCAN_MS)
        }
    }

    override fun connect() {
        if (running) return
        running = true
        ContextCompat.registerReceiver(
            appContext, receiver,
            IntentFilter().apply {
                addAction(permissionAction)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        //checkUsbDevices()
        main.post(scanTask)
    }

    private fun checkUsbDevices() {

        val usbManager =
            appContext.getSystemService(Context.USB_SERVICE) as UsbManager
        val deviceList = usbManager.deviceList

        Log.d("STM32_USB", "================================")
        Log.d("STM32_USB", "USB DEVICE DETECTION")
        Log.d("STM32_USB", "Total USB devices: ${deviceList.size}")

        if (deviceList.isEmpty()) {
            Log.e("STM32_USB", "NO USB DEVICE DETECTED")
            return
        }

        for ((key, device) in deviceList) {

            Log.d("STM32_USB", "Device name: $key")
            Log.d("STM32_USB", "Vendor ID: 0x${device.vendorId.toString(16)}")
            Log.d("STM32_USB", "Product ID: 0x${device.productId.toString(16)}")
            Log.d("STM32_USB", "Device class: ${device.deviceClass}")
            Log.d("STM32_USB", "Manufacturer: ${device.manufacturerName}")
            Log.d("STM32_USB", "Product: ${device.productName}")
            Log.d("STM32_USB", "Interface count: ${device.interfaceCount}")

            for (i in 0 until device.interfaceCount) {

                val usbInterface = device.getInterface(i)

                Log.d(
                    "STM32_USB",
                    "Interface $i: class=${usbInterface.interfaceClass}, " +
                            "subclass=${usbInterface.interfaceSubclass}, " +
                            "protocol=${usbInterface.interfaceProtocol}"
                )
            }

            Log.d(
                "STM32_USB",
                "Permission granted: ${usbManager.hasPermission(device)}"
            )
        }

        Log.d("STM32_USB", "================================")
    }

    private fun logDevices() {

        val devices = usb.deviceList.values

        Log.d(TAG, "========== USB DEVICE SCAN ==========")
        Log.d(TAG, "Total devices detected: ${devices.size}")

        if (devices.isEmpty()) {
            Log.e(TAG, "NO USB DEVICE DETECTED")
            lastDeviceSig = ""
            return
        }

        devices.forEach { device ->

            Log.d(TAG, "Device name: ${device.deviceName}")
            Log.d(TAG, "VID: 0x%04X".format(device.vendorId))
            Log.d(TAG, "PID: 0x%04X".format(device.productId))
            Log.d(TAG, "Device class: ${device.deviceClass}")
            Log.d(TAG, "Interface count: ${device.interfaceCount}")
            Log.d(TAG, "Permission: ${usb.hasPermission(device)}")

            for (i in 0 until device.interfaceCount) {

                val intf = device.getInterface(i)

                Log.d(
                    TAG,
                    "Interface $i: class=${intf.interfaceClass}, " +
                            "subclass=${intf.interfaceSubclass}, " +
                            "protocol=${intf.interfaceProtocol}"
                )
            }

            if (device.vendorId == STM_VID &&
                device.productId == STM_PID
            ) {
                Log.d(TAG, "STM32 VID/PID MATCH FOUND")
            }
        }

        Log.d(TAG, "=====================================")

        lastDeviceSig = devices.joinToString {
            "%04X:%04X".format(it.vendorId, it.productId)
        }
    }


    private fun tryOpen() {
        // Do not open again if already connected
        if (port != null) return

        // Display detected USB devices in Logcat
        logDevices()

        // Find the STM32 USB CDC device
        val driver = prober.findAllDrivers(usb).firstOrNull {
            it.device.vendorId == STM_VID &&
                    it.device.productId == STM_PID
        } ?: run {
            Log.e(TAG, "STM32 USB CDC device not found")
            return
        }

        val device = driver.device

        // Request USB permission if it has not been granted
        if (!usb.hasPermission(device)) {

            if (permissionPending || permissionDenied) return

            val flags = if (Build.VERSION.SDK_INT >= 31) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }

            val permissionIntent = PendingIntent.getBroadcast(
                appContext,
                0,
                Intent(permissionAction).setPackage(appContext.packageName),
                flags
            )

            permissionPending = true

            Log.d(TAG, "Requesting USB permission")
            usb.requestPermission(device, permissionIntent)

            return
        }

        // Open the USB device
        val connection = usb.openDevice(device)

        if (connection == null) {
            Log.e(TAG, "USB open failed")
            return
        }

        try {
            // Get the first CDC serial port
            val usbPort = driver.ports[0]

            usbPort.open(connection)

            // Configure serial parameters (CDC line coding)
            try {
                usbPort.setParameters(
                    9600,
                    8,
                    UsbSerialPort.STOPBITS_1,
                    UsbSerialPort.PARITY_NONE
                )
            } catch (e: Exception) {
                Log.w(TAG, "setParameters ignored: ${e.message}")
            }

            // Enable DTR and RTS if supported
            try {
                usbPort.setDTR(true)
                usbPort.setRTS(true)
            } catch (e: Exception) {
                Log.w(TAG, "DTR/RTS not supported: ${e.message}")
            }

            // Save the opened port
            port = usbPort

            // Start USB serial data reading
            ioManager = SerialInputOutputManager(
                usbPort,
                object : SerialInputOutputManager.Listener {

                    override fun onNewData(data: ByteArray) {
                        feedText(data)
                    }

                    override fun onRunError(e: Exception) {
                        Log.e(TAG, "USB read error: ${e.message}")

                        main.post {
                            closePort()
                        }
                    }
                }
            ).also {
                it.start()
            }

            Log.d(TAG, "STM32 USB CDC connected successfully")

        } catch (e: Exception) {
            Log.e(TAG, "USB connection error: ${e.message}", e)

            try {
                connection.close()
            } catch (_: Exception) {
            }

            closePort()
        }
    }

    private fun feedText(data: ByteArray) {
        for (byte in data) {
            val ch = byte.toInt() and 0xFF
            when {
                ch == 0x0A -> {
                    val line = textBuf.toString().trim()
                    textBuf.setLength(0)
                    if (line.isNotEmpty()) {
                        Log.d(TAG, "RX: $line")
                        onPacket?.invoke(line.toByteArray(Charsets.US_ASCII))
                    }
                }
                ch == 0x0D -> {}
                ch in 0x20..0x7E -> {
                    if (textBuf.length < 64) textBuf.append(ch.toChar()) else textBuf.setLength(0)
                }
                else -> {}
            }
        }
    }

    override fun send(data: ByteArray): Boolean {
        val p = port ?: return false
        return try {
            p.write(data, 1000)
            Log.d(TAG, "TX: ${VmcProtocol.toHexString(data)}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "USB write error: ${e.message}")
            false
        }
    }

    private fun closePort() {
        ioManager?.stop()
        ioManager = null
        try { port?.close() } catch (_: Exception) {}
        port = null
        textBuf.setLength(0)
    }

    override fun close() {
        running = false
        main.removeCallbacks(scanTask)
        try { appContext.unregisterReceiver(receiver) } catch (_: Exception) {}
        closePort()
    }
}