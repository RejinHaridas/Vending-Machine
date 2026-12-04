package com.example.myapplication

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.VendLogEntity
import com.example.myapplication.data.local.VendingDatabase
import com.example.myapplication.repository.VendLogRepository
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import com.example.myapplication.ProductRepository.products
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

import com.example.myapplication.inventory.InventoryDb
import com.example.myapplication.inventory.InventoryRepository

// ============================================================
// VIEW MODEL
// ============================================================

private enum class UnitStatus { DISPENSED, FAILED_SLOT, FAILED_MACHINE, SKIPPED_FAULTY, NOT_ATTEMPTED }

private sealed class UnitResult {
    object Dispensed : UnitResult()
    object SlotFailed : UnitResult()
    data class MachineFault(val why: String) : UnitResult()
}

class VendingViewModel(
    private val vendLogRepository: VendLogRepository,
    private val transport: VmcTransport,
    private val inventoryRepo: InventoryRepository

) : ViewModel() {


    var vendingState by mutableStateOf(
        VendingState.HOME
    )
        private set

    var failedProduct by mutableStateOf<Product?>(
        null
    )
        private set

    var dispenseFailureReason by mutableStateOf(
        ""
    )
        private set

    var cart by mutableStateOf<List<CartItem>>(
        emptyList()
    )
        private set


    var currentDispensingProduct by mutableStateOf<Product?>(
        null
    )
        private set


    var dispensingIndex by mutableIntStateOf(
        0
    )
        private set


    var totalProductsToDispense by mutableIntStateOf(
        0
    )
        private set

    // --------------------------------------------------------
// TIMEOUT + RETRY
// --------------------------------------------------------

    private val responseTimeoutMs = 10_000L

    private val maxRetryCount = 3

    private var retryCount = 0

    private var responseTimeoutJob: Job? = null

    private var waitingForResponse = false

    // true  = send plain text like "Motor1 Slot1 Dispensed" (for PuTTY testing)
    // false = send the real binary VMC frame
    private val useDispenseFrame = true               // false = old unload frame
    private val sentProducts = mutableListOf<Product>()

    private val useTextMessage = true

    private var pendingProduct: Product? = null

    // ---------------- sequential dispensing ----------------
    private val replies = Channel<String>(Channel.UNLIMITED)
    private var dispenseJob: Job? = null
    private val acceptTimeoutMs = 1_500L     // waiting for "OK Mxx..." after sending
    private val resultTimeoutMs = 7_000L     // 4 s motor window + margin
    private val unitGapMs = 300L



    var dispensedCount by mutableIntStateOf(0)
        private set

    val inventorySlots = inventoryRepo.slots


    val salesLogs =
        vendLogRepository
            .getAllLogs()
    fun openAdminLogin() {
        vendingState = VendingState.ADMIN_LOGIN
    }

    fun openAdminDashboard() {
        vendingState = VendingState.ADMIN_DASHBOARD
    }

    fun openInventory() {
        vendingState = VendingState.ADMIN_INVENTORY
    }

    fun openSalesHistory() {
        vendingState =
            VendingState.ADMIN_SALES_HISTORY
    }

    fun getProductName(
        motorNo: Int
    ): String {

        return products
            .firstOrNull {
                (it.motorNumber.toInt() and 0xFF) == motorNo
            }
            ?.name
            ?: "Unknown"
    }

    fun logoutAdmin() {

        vendingState =
            VendingState.HOME
    }


    private val adminPin = "1234"

    fun refillSlot(
        motorNo: Int,
        stock: Int
    ) {

        viewModelScope.launch {

            inventoryRepo.restock(
                motorNo = motorNo,
                newCount = stock
            )
        }
    }

    fun verifyAdminPin(pin: String): Boolean {

        val valid = pin == adminPin

        if(valid) {
            vendingState = VendingState.ADMIN_DASHBOARD
        }

        return valid
    }
    private fun laneName(motor: Int, slot: Int) =
        String.format(Locale.US, "M%02dS%02d", motor, slot)

    fun isSlotFaulty(product: Product) =
        SlotHealth.isFaulty(product.motorNumber.toInt() and 0xFF, product.slotNumber.toInt())

    fun clearSlotFault(product: Product) =
        SlotHealth.clear(product.motorNumber.toInt() and 0xFF, product.slotNumber.toInt())

    fun startDispensing() {
        if (cart.isEmpty() || dispenseJob?.isActive == true) return
        vendingState = VendingState.DISPENSING
        dispensingIndex = 0
        dispensedCount = 0
        totalProductsToDispense = getTotalQuantity()
        dispenseJob = viewModelScope.launch { runOrder(getDispensingQueue()) }
    }



    fun sendUsbTestMessage() {
        viewModelScope.launch {
            val message = "HELLO STM32\r\n"
            val result = transport.send(
                message.toByteArray(Charsets.US_ASCII)
            )

            Log.d("STM32_USB", "Test message sent: $result")
        }
    }
    private suspend fun runOrder(queue: List<Product>) {
        val outcomes = mutableListOf<Pair<Product, UnitStatus>>()
        val newlyFaulty = linkedSetOf<String>()
        var machineFault: String? = null

        for ((i, product) in queue.withIndex()) {
            dispensingIndex = i
            currentDispensingProduct = product
            val motor = product.motorNumber.toInt() and 0xFF
            val slot = product.slotNumber.toInt()

            if (machineFault != null) {                       // order stopped earlier
                outcomes += product to UnitStatus.NOT_ATTEMPTED
                continue
            }
            if (SlotHealth.isFaulty(motor, slot)) {           // slot under maintenance: omit
                outcomes += product to UnitStatus.SKIPPED_FAULTY
                logVendResult(product, "SKIPPED_MAINTENANCE")
                continue
            }

            when (val r = dispenseOne(motor, slot)) {
                is UnitResult.Dispensed -> {
                    dispensedCount++
                    outcomes += product to UnitStatus.DISPENSED
                    logVendResult(product, "SUCCESS")

                    inventoryRepo.recordDispensed(
                        motorNo = product.motorNumber.toInt() and 0xFF,
                        orderId = null
                    )
                }
                is UnitResult.SlotFailed -> {
                    SlotHealth.markFaulty(motor, slot)
                    newlyFaulty += laneName(motor, slot)
                    outcomes += product to UnitStatus.FAILED_SLOT
                    logVendResult(product, "FAILED")
                    inventoryRepo.recordFailed(
                        motorNo = motor,
                        orderId = null
                    )
                }
                is UnitResult.MachineFault -> {
                    machineFault = r.why
                    outcomes += product to UnitStatus.FAILED_MACHINE
                    logVendResult(product, "MACHINE_FAULT")

                    inventoryRepo.recordFailed(
                        motorNo = motor,
                        orderId = null
                    )

                }
            }
            delay(unitGapMs)
        }
        finishDispensing(outcomes, newlyFaulty, machineFault)
    }

    // One command, then wait for PRODUCT DISPENSED / PRODUCT DISPENSE FAILED
    private suspend fun dispenseOne(motor: Int, slot: Int): UnitResult {
        sendAndAwaitAccept(laneName(motor, slot) + "Q01")?.let { return UnitResult.MachineFault(it) }

        val result = withTimeoutOrNull(resultTimeoutMs) {
            var r: UnitResult? = null
            while (r == null) {
                val line = replies.receive()
                r = when {
                    line == "PRODUCT DISPENSED" -> UnitResult.Dispensed
                    line == "PRODUCT DISPENSE FAILED" -> UnitResult.SlotFailed
                    line.startsWith("ERR") -> UnitResult.MachineFault("Controller error: $line")
                    else -> null                              // OK echo or anything else: keep waiting
                }
            }
            r
        }
        return result ?: UnitResult.MachineFault("No result from the controller")
    }

    // Returns null when the STM32 echoed "OK ...", otherwise the reason
    private suspend fun sendAndAwaitAccept(command: String): String? {
        for (attempt in 0..1) {
            while (replies.tryReceive().isSuccess) { }        // drop stale lines
            Log.d("VMC_DISPENSE", "COMMAND: $command")
            if (!transport.send((command + "\r\n").toByteArray(Charsets.US_ASCII)))
                return "UART not connected"

            val reply = withTimeoutOrNull(acceptTimeoutMs) {
                var r: String? = null
                while (r == null) {
                    val line = replies.receive()
                    if (line.startsWith("OK") || line.startsWith("ERR")) r = line
                }
                r
            } ?: return "No reply from the controller"

            when {
                reply.startsWith("OK") -> return null
                reply == "ERR BUSY" && attempt == 0 -> delay(500)   // still finishing: resend once
                else -> return "Controller rejected the command: $reply"
            }
        }
        return "Controller busy"
    }

    fun finishOrder() {

        dispenseJob?.cancel()
        dispenseJob = null
        dispensedCount = 0

        responseTimeoutJob?.cancel()

        responseTimeoutJob =
            null

        waitingForResponse =
            false

        retryCount =
            0


        currentDispensingProduct =
            null

        failedProduct =
            null

        dispenseFailureReason =
            ""

        cart =
            emptyList()

        dispensingIndex =
            0

        totalProductsToDispense =
            0

        vendingState =
            VendingState.HOME
    }

    private fun finishDispensing(
        outcomes: List<Pair<Product, UnitStatus>>,
        newlyFaulty: Set<String>,
        machineFault: String?
    ) {
        currentDispensingProduct = null
        val failed = outcomes.filter { it.second != UnitStatus.DISPENSED }

        if (failed.isEmpty()) {
            viewModelScope.launch {
                delay(3_000)                  // let the "collect your product" message show
                finishOrder()
            }
            return
        }

        val refund = failed.sumOf { it.first.price }
        failedProduct = failed.first().first
        dispenseFailureReason = buildString {
            append("Dispensed $dispensedCount of ${outcomes.size}. ")
            append("Refund: ₹${String.format(Locale.US, "%.2f", refund)}. ")
            if (newlyFaulty.isNotEmpty()) append("Under maintenance: ${newlyFaulty.joinToString()}. ")
            if (machineFault != null) append(machineFault)
        }
        // yours: start the real refund of `refund` here
        vendingState = VendingState.DISPENSE_FAILED
    }

    init {
        transport.onPacket = { bytes ->
            String(bytes, Charsets.US_ASCII).split('\n')
                .map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { line ->
                    Log.d("VMC_REPLY", line)
                    replies.trySend(line)
                }
        }
    }

/*    private fun handleStmReply(line: String) {
        Log.d("VMC_REPLY", line)
        val m = Regex("^(OK|DONE) M(\\d{2})S(\\d{2})Q(\\d{2})$").find(line) ?: return
        val type = m.groupValues[1]
        val motor = m.groupValues[2].toInt()

        if (type == "DONE") {
            val product = sentProducts.firstOrNull { (it.motorNumber.toInt() and 0xFF) == motor }
            if (product != null) logVendResult(product = product, result = "SUCCESS")
        }
    }*/
    // --------------------------------------------------------
    // ADD PRODUCT
    // --------------------------------------------------------

    fun addProduct(
        product: Product
    ) {

        if (isSlotFaulty(product)) return

        viewModelScope.launch {
            val canSell =
                inventoryRepo.canSell(
                    motorNo = product.motorNumber.toInt() and 0xFF
                )

            if (!canSell) {
                Log.d("INVENTORY", "Out of stock")
                return@launch
            }

        }
        val existingItem = cart.find {

            it.product.id == product.id
        }


        cart =

            if (
                existingItem != null
            ) {

                cart.map { item ->

                    if (
                        item.product.id == product.id
                    ) {

                        item.copy(

                            quantity =
                                item.quantity + 1
                        )

                    } else {

                        item
                    }
                }

            } else {

                cart +

                        CartItem(

                            product = product,

                            quantity = 1
                        )
            }
    }


    // --------------------------------------------------------
    // REMOVE PRODUCT
    // --------------------------------------------------------

    fun removeProduct(
        product: Product
    ) {

        val existingItem =

            cart.find {

                it.product.id == product.id
            }

                ?: return


        if (
            existingItem.quantity > 1
        ) {

            cart =

                cart.map { item ->

                    if (
                        item.product.id == product.id
                    ) {

                        item.copy(

                            quantity =
                                item.quantity - 1
                        )

                    } else {

                        item
                    }
                }

        } else {

            cart =

                cart.filter {

                    it.product.id != product.id
                }
        }
    }


    // --------------------------------------------------------
    // GET PRODUCT QUANTITY
    // --------------------------------------------------------

    fun getQuantity(product: Product): Int {

        return cart.find { item ->
            item.product.id == product.id
        }?.quantity ?: 0
    }


    // --------------------------------------------------------
    // TOTAL PRICE
    // --------------------------------------------------------

    fun getTotalPrice(): Double {

        return cart.sumOf { item ->
            item.product.price * item.quantity
        }
    }


    // --------------------------------------------------------
    // TOTAL ITEMS
    // --------------------------------------------------------

    fun getTotalQuantity(): Int {

        return cart.sumOf { item ->
            item.quantity
        }
    }


    // --------------------------------------------------------
    // PAYMENT SCREEN
    // --------------------------------------------------------

    fun proceedToPayment() {

        if (
            cart.isNotEmpty()
        ) {

            vendingState =
                VendingState.PAYMENT
        }
    }


    // --------------------------------------------------------
    // CANCEL PAYMENT
    // --------------------------------------------------------

    fun cancelPayment() {

        vendingState =
            VendingState.HOME
    }


    // --------------------------------------------------------
    // PAYMENT SUCCESS
    // --------------------------------------------------------

    fun paymentSuccess() {

        vendingState =
            VendingState.PAYMENT_SUCCESS
    }

    fun startPayment() {
        vendingState = VendingState.PAYMENT
    }


    // --------------------------------------------------------
    // CREATE DISPENSING QUEUE
    // --------------------------------------------------------

    fun getDispensingQueue(): List<Product> {

        return cart.flatMap { item ->

            List(item.quantity) {
                item.product
            }
        }
    }


    // --------------------------------------------------------
    // SET CURRENT PRODUCT
    // --------------------------------------------------------

    fun setCurrentProduct(
        product: Product
    ) {

        currentDispensingProduct =
            product
    }


    // --------------------------------------------------------
    // UPDATE DISPENSING INDEX
    // --------------------------------------------------------

    fun updateDispensingIndex(
        index: Int
    ) {

        dispensingIndex =
            index
    }



    fun showOrderSummary() {
        vendingState = VendingState.ORDER_SUMMARY
    }

    fun cancelOrderSummary() {
        vendingState = VendingState.HOME
    }

    // --------------------------------------------------------
    // SEND DISPENSE COMMAND
    // --------------------------------------------------------

    // --------------------------------------------------------
// SEND DISPENSE COMMAND
// --------------------------------------------------------

/*
    fun dispenseSpecificProduct(
        product: Product
    ) {

        retryCount = 0

        sendDispenseCommand(
            product = product
        )
    }

*/
    // --------------------------------------------------------
// SEND DISPENSE COMMAND WITH RETRY SUPPORT
// --------------------------------------------------------

/*
    private fun sendDispenseFrame(product: Product) {
        // One message per product line: skip the repeated units of the same product
        if (sentProducts.any { it.id == product.id }) return
        sentProducts.add(product)

        val motor = (product.motorNumber.toInt() and 0xFF).toString().padStart(2, '0')
        val slot = product.slotNumber.toString().padStart(2, '0')
        val qty = getQuantity(product).toString().padStart(2, '0')

        val command = "M${motor}S${slot}Q${qty}"        // e.g. M01S01Q02
        Log.d("VMC_DISPENSE", "COMMAND: $command")

        if (!transport.send((command + "\r\n").toByteArray(Charsets.US_ASCII))) {
            handleDispenseFailure(product, "UART not connected")
        }
    }
    private fun sendDispenseCommand(product: Product) {
        // One command per product line: skip the repeated units of the same product
        if (sentProducts.any { it.id == product.id }) return
        sentProducts.add(product)

        val motor = (product.motorNumber.toInt() and 0xFF).toString().padStart(2, '0')
        val slot = product.slotNumber.toString().padStart(2, '0')
        val qty = getQuantity(product).toString().padStart(2, '0')

        val command = "M${motor}S${slot}Q${qty}"          // e.g. M02S02Q02
        Log.d("VMC_DISPENSE", "COMMAND: $command")

        if (!transport.send((command + "\r\n").toByteArray(Charsets.US_ASCII))) {
            handleDispenseFailure(product, "UART not connected")
        }
    }
*/

    // --------------------------------------------------------
// START RESPONSE TIMEOUT
// --------------------------------------------------------

/*
    private fun startResponseTimeout(
        product: Product
    ) {

        // Cancel any previous timeout

        responseTimeoutJob?.cancel()


        responseTimeoutJob =

            viewModelScope.launch {

                delay(
                    responseTimeoutMs
                )


                // If response was received,
                // do nothing

                if (
                    !waitingForResponse
                ) {

                    return@launch
                }


                Log.w(
                    "VMC_TIMEOUT",
                    "No response for ${product.name}"
                )


                handleResponseTimeout(
                    product
                )
            }
    }
*/
    // --------------------------------------------------------
// HANDLE RESPONSE TIMEOUT
// --------------------------------------------------------

/*
    private fun handleResponseTimeout(
        product: Product
    ) {

        waitingForResponse =
            false


        retryCount++


        if (
            retryCount < maxRetryCount
        ) {

            Log.w(
                "VMC_RETRY",
                "Retrying ${product.name}. " +
                        "Attempt ${retryCount + 1} of $maxRetryCount"
            )


            sendDispenseCommand(
                product
            )

        } else {

            Log.e(
                "VMC_TIMEOUT",
                "Maximum retry count reached for ${product.name}"
            )


            handleDispenseFailure(
                product = product,
                reason = "Controller did not respond after $maxRetryCount attempts"
            )
        }
    }
*/

    // --------------------------------------------------------
// SAVE VEND RESULT LOCALLY
// --------------------------------------------------------

    fun logVendResult(
        product: Product,
        result: String
    ) {

        viewModelScope.launch {

            val vendLog = VendLogEntity(

                productId =
                    product.id,

                productName =
                    product.name,

                slotNumber =
                    product.slotNumber,

                motorNumber =
                    product.motorNumber.toInt() and 0xFF,

                quantity =
                    1,

                result =
                    result
            )


            vendLogRepository.insertLog(
                vendLog
            )
            Log.d(
                "VEND_DATABASE",
                "Saved: ${product.name} | Result: $result")
        }
    }


    fun handleDispenseFailure(
        product: Product,
        reason: String
    ) {

        Log.e(
            "VMC_FAILURE",
            "$reason: ${product.name}"
        )


        // Save failure locally

        logVendResult(
            product = product,
            result = "FAILED"
        )


        // Store information for failure screen

        failedProduct =
            product


        dispenseFailureReason =
            reason


        // Stop normal dispensing flow

        vendingState =
            VendingState.DISPENSE_FAILED
    }


    fun handleVmcResponse(
        response: VmcResponse,
        product: Product
    ) {

        waitingForResponse =
            false


        responseTimeoutJob?.cancel()


        responseTimeoutJob =
            null
        when (response) {

            is VmcResponse.UnloadResult -> {

                when (response.ackCode) {

                    // --------------------------------------------
                    // UNLOAD SUCCESS
                    // --------------------------------------------

                    VmcResponse.ACK_UNLOAD_COMPLETED -> {

                        Log.d(
                            "VMC_RESPONSE",
                            "Unload SUCCESS: ${product.name}"
                        )

                        logVendResult(
                            product = product,
                            result = "SUCCESS"
                        )
                    }


                    // --------------------------------------------
                    // UNLOAD FAILED
                    // --------------------------------------------

                    VmcResponse.ACK_UNLOAD_FAILED -> {

                        handleDispenseFailure(
                            product = product,
                            reason = "Product dispensing failed"
                        )
                    }


                    // --------------------------------------------
                    // MOTOR FAILED
                    // --------------------------------------------

                    VmcResponse.ACK_UNLOAD_MOTOR_FAILED -> {

                        handleDispenseFailure(
                            product = product,
                            reason = "Motor failure"
                        )
                    }


                    // --------------------------------------------
                    // UNLOADING IN PROGRESS
                    // --------------------------------------------

                    VmcResponse.ACK_UNLOADING_IN_PROGRESS -> {

                        Log.d(
                            "VMC_RESPONSE",
                            "Dispensing in progress: ${product.name}"
                        )
                    }


                    else -> {

                        Log.d(
                            "VMC_RESPONSE",
                            "Unhandled ACK: ${response.ackCode}"
                        )
                    }
                }
            }


            else -> {

                Log.d(
                    "VMC_RESPONSE",
                    "Received non-unload response"
                )
            }
        }
    }

    fun sendTestMotor1() {
        val packet = VmcProtocol.buildUnloadCommand(
            motorNo = 0x01,
            equipmentNo = 0x00,
            unloadType = 0x01,
            unloadTime = 0x03,
            timeOut = 0x07,
            pickupType = 0x00,
            pickupOvertime = 0x00
        )
        Log.d("VMC_TEST", "Motor 1 packet: ${VmcProtocol.toHexString(packet)}")
        transport.send(packet)
    }

    // --------------------------------------------------------
    // FINISH ORDER
    // --------------------------------------------------------


}
