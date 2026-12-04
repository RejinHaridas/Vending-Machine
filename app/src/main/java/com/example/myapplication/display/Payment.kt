package com.example.myapplication.display

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.CartItem
import com.example.myapplication.DarkText
import com.example.myapplication.LightText
import com.example.myapplication.ScreenBackground
import com.example.myapplication.VendingGreen
import com.example.myapplication.VendingRed
import kotlinx.coroutines.delay
import kotlin.collections.forEach

// ============================================================
// PAYMENT SCREEN
// ============================================================

@Composable
fun PaymentScreen(

    cart: List<CartItem>,

    totalPrice: Double,

    onCancel: () -> Unit,

    onPaymentSuccess: () -> Unit

) {

    Scaffold(

        containerColor = ScreenBackground

    ) { innerPadding ->


        Column(

            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(
                    horizontal = 28.dp,
                    vertical = 22.dp
                ),

            horizontalAlignment =
                Alignment.CenterHorizontally

        ) {


            // ==========================================
            // HEADER
            // ==========================================

            Text(

                text = "ORDER SUMMARY",

                fontSize = 28.sp,

                fontWeight = FontWeight.Bold,

                color = DarkText
            )


            Spacer(
                modifier = Modifier.height(8.dp)
            )


            Text(

                text = "Review your selected products",

                fontSize = 15.sp,

                color = LightText
            )


            // ==========================================
            // CENTER AREA
            // ==========================================

            Box(

                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),

                contentAlignment =
                    Alignment.Center

            ) {


                // ======================================
                // ORDER CARD
                // ======================================

                androidx.compose.material3.Card(

                    modifier = Modifier
                        .fillMaxWidth(0.92f),

                    shape =
                        RoundedCornerShape(24.dp),

                    colors =
                        androidx.compose.material3.CardDefaults
                            .cardColors(
                                containerColor =
                                    Color.White
                            ),

                    elevation =
                        androidx.compose.material3.CardDefaults
                            .cardElevation(
                                defaultElevation = 5.dp
                            )

                ) {


                    Column(

                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)

                    ) {


                        // ==================================
                        // CARD TITLE
                        // ==================================

                        Text(

                            text = "YOUR ORDER",

                            fontSize = 14.sp,

                            fontWeight =
                                FontWeight.Bold,

                            color = LightText
                        )


                        Spacer(
                            modifier =
                                Modifier.height(12.dp)
                        )


                        HorizontalDivider()


                        Spacer(
                            modifier =
                                Modifier.height(8.dp)
                        )


                        // ==================================
                        // PRODUCT LIST
                        // ==================================

                        cart.forEach { item ->


                            Row(

                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        vertical = 12.dp
                                    ),

                                verticalAlignment =
                                    Alignment.CenterVertically

                            ) {


                                // ==========================
                                // PRODUCT IMAGE
                                // ==========================

                                Image(

                                    painter =
                                        painterResource(
                                            item.product.imageRes
                                        ),

                                    contentDescription =
                                        item.product.name,

                                    modifier =
                                        Modifier.size(58.dp),

                                    contentScale =
                                        ContentScale.Fit
                                )


                                Spacer(
                                    modifier =
                                        Modifier.width(16.dp)
                                )


                                // ==========================
                                // PRODUCT NAME
                                // ==========================

                                Column(

                                    modifier =
                                        Modifier.weight(1f)

                                ) {


                                    Text(

                                        text =
                                            item.product.name,

                                        fontSize = 17.sp,

                                        fontWeight =
                                            FontWeight.Bold,

                                        color =
                                            DarkText
                                    )


                                    Spacer(
                                        modifier =
                                            Modifier.height(4.dp)
                                    )


                                    Text(

                                        text =
                                            "₹${item.product.price.toInt()} × ${item.quantity}",

                                        fontSize =
                                            13.sp,

                                        color =
                                            LightText
                                    )
                                }


                                // ==========================
                                // ITEM TOTAL
                                // ==========================

                                Text(

                                    text =
                                        "₹${(item.product.price * item.quantity).toInt()}",

                                    fontSize =
                                        17.sp,

                                    fontWeight =
                                        FontWeight.Bold,

                                    color =
                                        DarkText
                                )
                            }


                            HorizontalDivider(
                                color =
                                    Color(0xFFE8E8E8)
                            )
                        }


                        Spacer(
                            modifier =
                                Modifier.height(18.dp)
                        )


                        // ==================================
                        // TOTAL
                        // ==================================

                        Row(

                            modifier =
                                Modifier.fillMaxWidth(),

                            verticalAlignment =
                                Alignment.CenterVertically

                        ) {


                            Column(

                                modifier =
                                    Modifier.weight(1f)

                            ) {


                                Text(

                                    text =
                                        "TOTAL AMOUNT",

                                    fontSize =
                                        13.sp,

                                    color =
                                        LightText,

                                    fontWeight =
                                        FontWeight.Medium
                                )


                                Spacer(
                                    modifier =
                                        Modifier.height(4.dp)
                                )


                                Text(

                                    text =
                                        "${cart.sumOf { it.quantity }} items selected",

                                    fontSize =
                                        12.sp,

                                    color =
                                        LightText
                                )
                            }


                            Text(

                                text =
                                    "₹${totalPrice.toInt()}",

                                fontSize =
                                    32.sp,

                                fontWeight =
                                    FontWeight.Bold,

                                color =
                                    VendingRed
                            )
                        }
                    }
                }
            }


            // ==========================================
            // CONFIRM PAYMENT
            // ==========================================

            Button(

                onClick =
                    onPaymentSuccess,

                modifier =
                    Modifier
                        .fillMaxWidth(0.92f)
                        .height(58.dp),

                shape =
                    RoundedCornerShape(16.dp),

                colors =
                    ButtonDefaults.buttonColors(

                        containerColor =
                            VendingRed
                    )

            ) {


                Text(

                    text =
                        "CONFIRM PAYMENT",

                    fontSize =
                        16.sp,

                    fontWeight =
                        FontWeight.Bold
                )
            }


            Spacer(
                modifier =
                    Modifier.height(12.dp)
            )


            // ==========================================
            // CANCEL
            // ==========================================

            Button(

                onClick =
                    onCancel,

                modifier =
                    Modifier
                        .fillMaxWidth(0.92f)
                        .height(52.dp),

                shape =
                    RoundedCornerShape(16.dp),

                colors =
                    ButtonDefaults.buttonColors(

                        containerColor =
                            Color(0xFFE7E7E7),

                        contentColor =
                            DarkText
                    )

            ) {


                Text(

                    text =
                        "CANCEL",

                    fontSize =
                        15.sp,

                    fontWeight =
                        FontWeight.SemiBold
                )
            }


            Spacer(
                modifier =
                    Modifier.height(12.dp)
            )
        }
    }
}

// ============================================================
// PAYMENT SUCCESS SCREEN
// ============================================================

@Composable
fun PaymentSuccessScreen(

    onContinue: () -> Unit

) {


    LaunchedEffect(
        Unit
    ) {


        delay(
            2000
        )


        onContinue()
    }


    Column(

        modifier =
            Modifier

                .fillMaxSize()

                .background(
                    ScreenBackground
                ),

        horizontalAlignment =
            Alignment.CenterHorizontally,


        verticalArrangement =
            Arrangement.Center

    ) {


        Box(

            modifier =
                Modifier

                    .size(
                        100.dp
                    )

                    .background(

                        color =
                            VendingGreen,

                        shape =
                            CircleShape
                    ),


            contentAlignment =
                Alignment.Center

        ) {


            Text(

                text =
                    "✓",

                fontSize =
                    55.sp,

                color =
                    Color.White
            )
        }


        Spacer(
            modifier =
                Modifier.height(
                    25.dp
                )
        )


        Text(

            text =
                "PAYMENT SUCCESSFUL",

            fontSize =
                24.sp,

            fontWeight =
                FontWeight.Bold,

            color =
                DarkText
        )


        Spacer(
            modifier =
                Modifier.height(
                    8.dp
                )
        )


        Text(

            text =
                "Preparing your products...",

            color =
                LightText
        )
    }
}
