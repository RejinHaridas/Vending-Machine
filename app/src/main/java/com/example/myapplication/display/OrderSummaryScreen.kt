package com.example.myapplication.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.CartItem


@Composable
fun OrderSummaryScreen(
    cart: List<CartItem>,
    totalPrice: Double,
    onCancel: () -> Unit,
    onConfirmPayment: () -> Unit
) {

    val totalItems = cart.sumOf { item ->
        item.quantity
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                color = ScreenBackground
            )
            .padding(
                horizontal = 28.dp,
                vertical = 24.dp
            )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize(),

            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {


            // ==========================================
            // TOP SPACER
            // ==========================================

            Spacer(
                modifier = Modifier.height(25.dp)
            )


            // ==========================================
            // CART ICON AREA
            // ==========================================

            Box(
                modifier = Modifier
                    .width(58.dp)
                    .height(58.dp)
                    .background(
                        color = Color.White,
                        shape = RoundedCornerShape(50.dp)
                    ),

                contentAlignment =
                    Alignment.Center
            ) {

                Text(
                    text = "🛒",

                    fontSize = 26.sp
                )
            }


            Spacer(
                modifier = Modifier.height(18.dp)
            )


            // ==========================================
            // TITLE
            // ==========================================

            Text(
                text = "ORDER SUMMARY",

                fontSize = 28.sp,

                fontWeight = FontWeight.Bold,

                color = DarkText,

                letterSpacing = 1.sp
            )


            Spacer(
                modifier = Modifier.height(8.dp)
            )


            Text(
                text = "Review your selected products",

                fontSize = 16.sp,

                color = LightText,

                textAlign = TextAlign.Center
            )


            Spacer(
                modifier = Modifier.height(28.dp)
            )


            // ==========================================
            // MAIN ORDER CARD
            // ==========================================

            Card(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .weight(1f),

                shape = RoundedCornerShape(28.dp),

                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),

                elevation = CardDefaults.cardElevation(
                    defaultElevation = 6.dp
                )
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {


                    // ==========================================
                    // TABLE HEADER
                    // ==========================================

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 10.dp,
                                vertical = 8.dp
                            ),

                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Text(
                            text = "PRODUCT",

                            modifier =
                                Modifier.weight(1f),

                            fontSize = 13.sp,

                            fontWeight =
                                FontWeight.Bold,

                            color = LightText
                        )


                        Text(
                            text = "QTY",

                            modifier =
                                Modifier.width(65.dp),

                            fontSize = 13.sp,

                            fontWeight =
                                FontWeight.Bold,

                            color = LightText,

                            textAlign =
                                TextAlign.Center
                        )


                        Text(
                            text = "PRICE",

                            modifier =
                                Modifier.width(80.dp),

                            fontSize = 13.sp,

                            fontWeight =
                                FontWeight.Bold,

                            color = LightText,

                            textAlign =
                                TextAlign.End
                        )
                    }


                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )


                    HorizontalDivider(
                        color = SoftBorder
                    )


                    // ==========================================
                    // PRODUCT LIST
                    // ==========================================

                    LazyColumn(

                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),

                        contentPadding =
                            PaddingValues(
                                vertical = 12.dp
                            ),

                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {

                        items(
                            items = cart
                        ) { item ->

                            ProfessionalOrderItemRow(
                                item = item
                            )
                        }
                    }


                    HorizontalDivider(
                        color = SoftBorder
                    )


                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )


                    // ==========================================
                    // TOTAL ITEMS
                    // ==========================================

                    SummaryInfoRow(
                        label = "Total Items",

                        value =
                            totalItems.toString()
                    )


                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )


                    HorizontalDivider(
                        color = SoftBorder
                    )


                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )


                    // ==========================================
                    // SUBTOTAL
                    // ==========================================

                    SummaryInfoRow(
                        label = "Subtotal",

                        value =
                            "₹${totalPrice.toInt()}"
                    )


                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )


                    // ==========================================
                    // TAXES
                    // ==========================================

                    SummaryInfoRow(
                        label = "Taxes & Charges",

                        value = "₹0"
                    )


                    Spacer(
                        modifier = Modifier.height(18.dp)
                    )


                    // ==========================================
                    // TOTAL AMOUNT BOX
                    // ==========================================

                    Card(

                        modifier = Modifier
                            .fillMaxWidth(),

                        shape =
                            RoundedCornerShape(20.dp),

                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    Color(0xFFFFF8F6)
                            ),

                        elevation =
                            CardDefaults.cardElevation(
                                defaultElevation = 0.dp
                            )
                    ) {

                        Row(

                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 22.dp,
                                    vertical = 20.dp
                                ),

                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Text(

                                text =
                                    "TOTAL AMOUNT",

                                modifier =
                                    Modifier.weight(1f),

                                fontSize = 16.sp,

                                fontWeight =
                                    FontWeight.Bold,

                                color =
                                    DarkText
                            )


                            Text(

                                text =
                                    "₹${totalPrice.toInt()}",

                                fontSize = 30.sp,

                                fontWeight =
                                    FontWeight.Bold,

                                color =
                                    VendingRed
                            )
                        }
                    }
                }
            }


            Spacer(
                modifier = Modifier.height(22.dp)
            )


            // ==========================================
            // CONFIRM PAYMENT BUTTON
            // ==========================================

            Button(

                onClick =
                    onConfirmPayment,

                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(58.dp),

                shape =
                    RoundedCornerShape(16.dp),

                colors =
                    ButtonDefaults.buttonColors(

                        containerColor =
                            VendingRed,

                        contentColor =
                            Color.White
                    )
            ) {

                Text(

                    text =
                        "CONFIRM PAYMENT",

                    fontSize = 16.sp,

                    fontWeight =
                        FontWeight.Bold
                )
            }


            Spacer(
                modifier = Modifier.height(12.dp)
            )


            // ==========================================
            // CANCEL BUTTON
            // ==========================================

            Button(

                onClick =
                    onCancel,

                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(52.dp),

                shape =
                    RoundedCornerShape(16.dp),

                colors =
                    ButtonDefaults.buttonColors(

                        containerColor =
                            Color(0xFFE8E8E8),

                        contentColor =
                            DarkText
                    )
            ) {

                Text(

                    text = "CANCEL",

                    fontSize = 15.sp,

                    fontWeight =
                        FontWeight.SemiBold
                )
            }


            Spacer(
                modifier = Modifier.height(14.dp)
            )


            // ==========================================
            // PAYMENT SECURITY MESSAGE
            // ==========================================

            Text(

                text =
                    "✓  Your payment is secured and safe.",

                fontSize = 14.sp,

                color =
                    VendingGreen,

                textAlign =
                    TextAlign.Center
            )


            Spacer(
                modifier = Modifier.height(8.dp)
            )
        }
    }
}


// =====================================================
// PRODUCT ROW
// =====================================================

@Composable
fun ProfessionalOrderItemRow(
    item: CartItem
) {

    Card(

        modifier = Modifier
            .fillMaxWidth(),

        shape =
            RoundedCornerShape(18.dp),

        colors =
            CardDefaults.cardColors(
                containerColor =
                    Color(0xFFFCFCFC)
            ),

        elevation =
            CardDefaults.cardElevation(
                defaultElevation = 1.dp
            )
    ) {

        Row(

            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 16.dp
                ),

            verticalAlignment =
                Alignment.CenterVertically
        ) {


            // ==========================================
            // PRODUCT DETAILS
            // ==========================================

            Column(

                modifier =
                    Modifier.weight(1f)
            ) {

                Text(

                    text =
                        item.product.name,

                    fontSize = 18.sp,

                    fontWeight =
                        FontWeight.SemiBold,

                    color =
                        DarkText
                )


                Spacer(
                    modifier =
                        Modifier.height(5.dp)
                )


                Text(

                    text =
                        "₹${item.product.price.toInt()} × ${item.quantity}",

                    fontSize = 13.sp,

                    color =
                        LightText
                )
            }


            // ==========================================
            // QUANTITY
            // ==========================================

            Text(

                text =
                    item.quantity.toString(),

                modifier =
                    Modifier.width(65.dp),

                fontSize = 17.sp,

                fontWeight =
                    FontWeight.Medium,

                color =
                    DarkText,

                textAlign =
                    TextAlign.Center
            )


            // ==========================================
            // TOTAL PRICE
            // ==========================================

            Text(

                text =
                    "₹${(item.product.price * item.quantity).toInt()}",

                modifier =
                    Modifier.width(80.dp),

                fontSize = 17.sp,

                fontWeight =
                    FontWeight.Bold,

                color =
                    DarkText,

                textAlign =
                    TextAlign.End
            )
        }
    }
}


// =====================================================
// SUMMARY ROW
// =====================================================

@Composable
fun SummaryInfoRow(

    label: String,

    value: String
) {

    Row(

        modifier =
            Modifier.fillMaxWidth(),

        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Text(

            text = label,

            modifier =
                Modifier.weight(1f),

            fontSize = 16.sp,

            color =
                LightText
        )


        Text(

            text = value,

            fontSize = 17.sp,

            fontWeight =
                FontWeight.SemiBold,

            color =
                DarkText
        )
    }
}