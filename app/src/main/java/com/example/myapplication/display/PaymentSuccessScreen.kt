package com.example.myapplication.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay


@Composable
fun PaymentSuccessScreen(
    totalPrice: Double,
    onContinue: () -> Unit
) {

    var visible by remember {
        mutableStateOf(false)
    }


    LaunchedEffect(Unit) {

        visible = true

        delay(2500)

        onContinue()
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Color.Black.copy(alpha = 0.35f)
            ),

        contentAlignment = Alignment.Center
    ) {


        AnimatedVisibility(
            visible = visible,

            enter = fadeIn() +
                    scaleIn(
                        initialScale = 0.85f
                    )
        ) {


            Card(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .padding(horizontal = 20.dp),

                shape = RoundedCornerShape(30.dp),

                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),

                elevation = CardDefaults.cardElevation(
                    defaultElevation = 14.dp
                )
            ) {


                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 42.dp,
                            vertical = 46.dp
                        ),

                    horizontalAlignment = Alignment.CenterHorizontally
                ) {


                    // SUCCESS ICON

                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(
                                color = VendingGreen,
                                shape = CircleShape
                            ),

                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = "✓",

                            color = Color.White,

                            fontSize = 46.sp,

                            fontWeight = FontWeight.Bold
                        )
                    }


                    Spacer(modifier = Modifier.height(24.dp))


                    Text(
                        text = "Payment Successful",

                        fontSize = 28.sp,

                        fontWeight = FontWeight.Bold,

                        color = DarkText,

                        textAlign = TextAlign.Center
                    )


                    Spacer(modifier = Modifier.height(10.dp))


                    Text(
                        text = "Your payment has been successfully confirmed.",

                        fontSize = 15.sp,

                        color = LightText,

                        textAlign = TextAlign.Center
                    )


                    Spacer(modifier = Modifier.height(28.dp))


                    // AMOUNT PAID

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = SoftAccent,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(vertical = 18.dp),

                        contentAlignment = Alignment.Center
                    ) {

                        Column(
                            horizontalAlignment =
                                Alignment.CenterHorizontally
                        ) {

                            Text(
                                text = "AMOUNT PAID",

                                fontSize = 11.sp,

                                fontWeight = FontWeight.Bold,

                                color = LightText
                            )


                            Spacer(
                                modifier = Modifier.height(5.dp)
                            )


                            Text(
                                text = "₹${totalPrice.toInt()}",

                                fontSize = 30.sp,

                                fontWeight = FontWeight.Bold,

                                color = DarkText
                            )
                        }
                    }


                    Spacer(modifier = Modifier.height(24.dp))


                    Text(
                        text = "Preparing your products...",

                        fontSize = 14.sp,

                        fontWeight = FontWeight.Medium,

                        color = VendingGreen,

                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}