package com.example.myapplication

import com.example.myapplication.ProductRepository.products
import com.example.myapplication.display.HomeScreen
import com.example.myapplication.display.PaymentScreen
import com.example.myapplication.display.PaymentSuccessScreen
import com.example.myapplication.display.MultiProductDispensingScreen
import com.example.myapplication.display.OrderSummaryScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.local.VendingDatabase
import com.example.myapplication.repository.VendLogRepository
import com.example.myapplication.display.DispenseFailedScreen
import android.os.Bundle
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

import com.example.myapplication.inventory.InventoryDb
import com.example.myapplication.inventory.InventoryRepository

import androidx.compose.foundation.layout.padding


import androidx.compose.runtime.Composable

import androidx.compose.ui.Modifier

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.unit.dp

import com.example.myapplication.ui.theme.MyApplicationTheme
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.util.Log

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

import androidx.compose.material3.Card

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height

import androidx.compose.runtime.collectAsState

import androidx.compose.ui.unit.sp


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.CardDefaults



// ============================================================
// COLORS
// ============================================================

val VendingRed = Color(0xFFE94B4B)

val VendingOrange = Color(0xFFF4A261)

val VendingGreen = Color(0xFF6BA583)

val ScreenBackground = Color(0xFFF4F5F7)

val ProductCardColor = Color(0xFFFFFFFF)

val DarkText = Color(0xFF30343B)

val LightText = Color(0xFF8A8F98)

val SoftBorder = Color(0xFFE7E9ED)

val SoftRed = Color(0xFFFFE9E7)

val HeaderBackground = Color(0xFFF8F9FA)


// ============================================================
// MAIN ACTIVITY
// ============================================================

class MainActivity : ComponentActivity() {

    private lateinit var transport: Stm32UsbCdcTransport

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val inventoryRepository =
            InventoryRepository(
                InventoryDb.get(applicationContext)
            )

        lifecycleScope.launch {

            inventoryRepository.upsertProduct(
                com.example.myapplication.inventory.Product(
                    id = 1,
                    name = "DEFAULT",
                    pricePaise = 0
                )
            )



            inventoryRepository.seedIfEmpty(
                defaultProductId = 1
            )
        }


        val database = VendingDatabase.getDatabase(applicationContext)
        val repository = VendLogRepository(database.vendLogDao())

        transport = Stm32UsbCdcTransport(this)
       // val transport = UsbSerialTransport(applicationContext)

        transport.connect()


        lifecycleScope.launch {

            products.forEach { p ->

                inventoryRepository.upsertProduct(
                    com.example.myapplication.inventory.Product(
                        id = p.id,
                        name = p.name,
                        pricePaise = (p.price * 100).toLong()
                    )
                )

                inventoryRepository.assignProduct(
                    motorNo = p.motorNumber.toInt() and 0xFF,
                    productId = p.id,
                    capacity = 10,
                    stock = 10
                )
            }
        }
        val factory = VendingViewModelFactory(
            repository,
            transport,
            inventoryRepository
        )


        SlotHealth.init(applicationContext)
        SlotHealth.clearAll()

        setContent {
            MyApplicationTheme {
                val viewModel: VendingViewModel =
                    viewModel(factory = factory)

                VendingMachineApp(viewModel = viewModel)
            }
        }
    }


}
// ============================================================
// MAIN APP
// ============================================================

        @Composable
        fun VendingMachineApp(
            viewModel: VendingViewModel
        ) {

            when (viewModel.vendingState) {


                // ----------------------------------------------------
                // HOME
                // ----------------------------------------------------

                VendingState.HOME -> {

                    var adminTapCount by remember {
                        mutableIntStateOf(0)
                    }

                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {

                        HomeScreen(
                            products = products,
                            viewModel = viewModel,
                            onPayClick = {
                                viewModel.showOrderSummary()
                            }
                        )

                        Button(
                            onClick = {
                                viewModel.sendUsbTestMessage()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text("SEND USB TEST")
                        }

                        Button(
                            onClick = {

                                adminTapCount++

                                Log.d(
                                    "ADMIN",
                                    "Tap Count = $adminTapCount"
                                )

                                if (adminTapCount >= 5) {

                                    adminTapCount = 0

                                    viewModel.openAdminLogin()
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                        ) {
                            Text("SERVICE")
                        }
                    }
                }

                VendingState.ADMIN_LOGIN -> {

                    var pin by remember {
                        mutableStateOf("")
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {

                        Text(
                            text = "🔐 Admin Access",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Vending Machine Service Console",
                            color = LightText
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        OutlinedTextField(
                            value = pin,
                            onValueChange = {
                                pin = it
                            },
                            label = {
                                Text("PIN")
                            }
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        Button(
                            onClick = {

                                if (pin == "1234") {

                                    viewModel.openAdminDashboard()
                                }
                            }
                        ) {
                            Text("LOGIN")
                        }

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Button(
                            onClick = {
                                viewModel.finishOrder()
                            }
                        ) {
                            Text("BACK")
                        }
                    }

                }

                VendingState.ADMIN_DASHBOARD -> {

                    val slots by viewModel.inventorySlots.collectAsState(
                        initial = emptyList()
                    )

                    val totalStock =
                        slots.sumOf { it.stock }

                    val lowStock =
                        slots.count { it.stock <= 3 }

                    val emptySlots =
                        slots.count { it.stock == 0 }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {

                        Text(
                            text = "ADMIN DASHBOARD",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )

                        Text(
                            text = "MedBox Operator Console",
                            color = LightText
                        )

                        Spacer(
                            modifier = Modifier.height(20.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {

                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                            ) {

                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {

                                    Text("TOTAL STOCK")

                                    Text(
                                        text = "$totalStock",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VendingGreen
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                            ) {

                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {

                                    Text("LOW STOCK")

                                    Text(
                                        text = "$lowStock",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VendingOrange
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {

                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                            ) {

                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {

                                    Text("EMPTY")

                                    Text(
                                        text = "$emptySlots",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VendingRed
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                            ) {

                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {

                                    Text("SLOTS")

                                    Text(
                                        text = "${slots.size}",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VendingGreen
                                    )
                                }
                            }
                        }

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )

                        Button(
                            onClick = {
                                viewModel.openInventory()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text("📦 INVENTORY MANAGEMENT")
                        }

                        Button(
                            onClick = {
                                viewModel.openSalesHistory()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text("📊 SALES HISTORY")
                        }

                        Spacer(
                            modifier = Modifier.weight(1f)
                        )

                        Button(
                            onClick = {
                                viewModel.logoutAdmin()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🚪 LOGOUT")
                        }
                    }
                }
                VendingState.ADMIN_INVENTORY -> {

                    val slots by viewModel.inventorySlots.collectAsState(
                        initial = emptyList()
                    )

                    val lowStockCount =
                        slots.count { it.stock <= 3 }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {

                            Text(
                                text = "Inventory",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Button(
                                onClick = {
                                    viewModel.openAdminDashboard()
                                }
                            ) {
                                Text("← Dashboard")
                            }
                        }

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFFF3CD)
                            )
                        ) {

                            Text(
                                text = "⚠ Low Stock Slots : $lowStockCount",
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f)
                        ) {

                            items(slots) { slot ->

                                val cardColor = when {

                                    slot.stock == 0 ->
                                        Color(0xFFFFEBEE)

                                    slot.stock <= 3 ->
                                        Color(0xFFFFF8E1)

                                    else ->
                                        Color.White
                                }

                                val stockColor = when {

                                    slot.stock == 0 ->
                                        Color.Red

                                    slot.stock <= 3 ->
                                        Color(0xFFFF9800)

                                    else ->
                                        Color(0xFF4CAF50)
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),

                                    colors = CardDefaults.cardColors(
                                        containerColor = cardColor
                                    ),

                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = 6.dp
                                    )
                                ) {

                                    Column(
                                        modifier = Modifier.padding(16.dp)
                                    ) {

                                        Text(
                                            text = viewModel.getProductName(
                                                slot.motorNo
                                            ),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(
                                            modifier = Modifier.height(4.dp)
                                        )

                                        Text(
                                            text = "Motor ${slot.motorNo}"
                                        )

                                        Spacer(
                                            modifier = Modifier.height(8.dp)
                                        )

                                        Text(
                                            text = "Stock : ${slot.stock}/${slot.capacity}",
                                            color = stockColor
                                        )

                                        Spacer(
                                            modifier = Modifier.height(4.dp)
                                        )

                                        Text(
                                            text =
                                                when {

                                                    slot.stock == 0 ->
                                                        "🔴 OUT OF STOCK"

                                                    slot.stock <= 3 ->
                                                        "🟡 LOW STOCK"

                                                    else ->
                                                        "🟢 AVAILABLE"
                                                }
                                        )

                                        Spacer(
                                            modifier = Modifier.height(12.dp)
                                        )

                                        Button(
                                            onClick = {

                                                viewModel.refillSlot(
                                                    motorNo = slot.motorNo,
                                                    stock = slot.capacity
                                                )
                                            }
                                        ) {
                                            Text("REFILL")
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        Button(
                            onClick = {
                                viewModel.openAdminDashboard()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("BACK TO DASHBOARD")
                        }
                    }
                }
                VendingState.ADMIN_SALES_HISTORY -> {

                    val logs by viewModel.salesLogs.collectAsState(
                        initial = emptyList()
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {

                            Text(
                                text = "Sales History",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Button(
                                onClick = {
                                    viewModel.openAdminDashboard()
                                }
                            ) {
                                Text("← Dashboard")
                            }
                        }

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f)
                        ) {

                            items(logs) { log ->

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),

                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = 4.dp
                                    )
                                ) {

                                    Column(
                                        modifier = Modifier.padding(16.dp)
                                    ) {

                                        Text(
                                            text = log.productName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )

                                        Spacer(
                                            modifier = Modifier.height(4.dp)
                                        )

                                        Text(
                                            text = "Motor ${log.motorNumber}"
                                        )

                                        Text(
                                            text = "Result: ${log.result}"
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.openAdminDashboard()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("BACK TO DASHBOARD")
                        }
                    }
                }                // ----------------------------------------------------
                // ORDER SUMMARY
                // ----------------------------------------------------

                VendingState.ORDER_SUMMARY -> {

                    OrderSummaryScreen(

                        cart = viewModel.cart,

                        totalPrice =
                            viewModel.getTotalPrice(),

                        onCancel = {

                            viewModel.cancelOrderSummary()
                        },

                        onConfirmPayment = {

                            viewModel.startPayment()
                        }
                    )
                }


                // ----------------------------------------------------
                // PAYMENT
                // ----------------------------------------------------

                VendingState.PAYMENT -> {

                    PaymentScreen(

                        cart = viewModel.cart,

                        totalPrice =
                            viewModel.getTotalPrice(),

                        onCancel = {

                            viewModel.cancelPayment()
                        },

                        onPaymentSuccess = {

                            viewModel.paymentSuccess()
                        }
                    )
                }


                // ----------------------------------------------------
                // PAYMENT SUCCESS
                // ----------------------------------------------------

                VendingState.PAYMENT_SUCCESS -> {

                    PaymentSuccessScreen(

                        totalPrice =
                            viewModel.getTotalPrice(),

                        onContinue = {

                            viewModel.startDispensing()
                        }
                    )
                }


                // ----------------------------------------------------
                // DISPENSING
                // ----------------------------------------------------

                VendingState.DISPENSING -> {

                    MultiProductDispensingScreen(

                        viewModel = viewModel
                    )
                }

                VendingState.DISPENSE_FAILED -> {

                    DispenseFailedScreen(

                        product = viewModel.failedProduct,

                        reason = viewModel.dispenseFailureReason,

                        onContinue = {

                            viewModel.finishOrder()
                        }
                    )
                }

                else -> {  }
            }
        }





