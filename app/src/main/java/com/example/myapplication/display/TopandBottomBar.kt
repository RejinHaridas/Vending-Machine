package com.example.myapplication.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.CartItem
import com.example.myapplication.DarkText
import com.example.myapplication.HeaderBackground
import com.example.myapplication.LightText
import com.example.myapplication.ScreenBackground
import com.example.myapplication.SoftBorder
import com.example.myapplication.SoftRed
import com.example.myapplication.VendingGreen
import com.example.myapplication.VendingRed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.layout.navigationBarsPadding
// ============================================================
// TOP BAR
// ============================================================

@Composable
fun VendingMachineHeader(

    cartCount: Int

) {


    Surface(

        modifier =

            Modifier.fillMaxWidth(),

        color =
            HeaderColor,


        shadowElevation =
            1.dp

    ) {


        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(

                    horizontal = 28.dp,

                    vertical = 18.dp
                )

        ) {


            Row(

                modifier =
                    Modifier.fillMaxWidth(),

                verticalAlignment =
                    Alignment.CenterVertically

            ) {


                // =================================
                // LEFT MENU
                // =================================

                Box(

                    modifier = Modifier

                        .size(46.dp)

                        .background(

                            color =
                                Color(0xFFF0F0ED),

                            shape =
                                RoundedCornerShape(14.dp)
                        ),


                    contentAlignment =
                        Alignment.Center

                ) {


                    Text(

                        text = "☰",

                        fontSize = 20.sp,

                        color = DarkText
                    )
                }


                // =================================
                // TITLE
                // =================================

                Column(

                    modifier =

                        Modifier.weight(1f),

                    horizontalAlignment =
                        Alignment.CenterHorizontally

                ) {


                    Text(

                        text =
                            "VENDING MACHINE",


                        fontSize =
                            19.sp,

                        fontStyle = FontStyle.Italic,


                        fontWeight =
                            FontWeight.Bold,


                        color =
                            DarkText
                    )


                    Spacer(

                        modifier =
                            Modifier.height(2.dp)
                    )


                    Text(

                        text =
                            "Pick your favorites",


                        fontSize =
                            11.sp,


                        color =
                            LightText
                    )
                }


                // =================================
                // CART
                // =================================

                Box(

                    modifier =
                        Modifier.size(46.dp),

                    contentAlignment =
                        Alignment.Center

                ) {


                    Box(

                        modifier = Modifier

                            .size(42.dp)

                            .background(

                                color =
                                    Color(0xFFF0F0ED),

                                shape =
                                    RoundedCornerShape(
                                        14.dp
                                    )
                            ),


                        contentAlignment =
                            Alignment.Center

                    ) {


                        Text(

                            text = "🛒",

                            fontSize = 18.sp
                        )
                    }


                    // CART BADGE

                    if (cartCount > 0) {


                        Box(

                            modifier = Modifier

                                .align(
                                    Alignment.TopEnd
                                )

                                .size(20.dp)

                                .background(

                                    color =
                                        VendingRed,

                                    shape =
                                        CircleShape
                                ),


                            contentAlignment =
                                Alignment.Center

                        ) {


                            Text(

                                text =
                                    cartCount.toString(),


                                fontSize =
                                    9.sp,


                                fontWeight =
                                    FontWeight.Bold,


                                color =
                                    Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// CART BOTTOM BAR
// ============================================================

@Composable
fun VendingCartPanel(

    cart: List<CartItem>,

    totalPrice: Double,

    onPayClick: () -> Unit

) {


    val totalItems =

        cart.sumOf {

            it.quantity
        }


    Surface(

        modifier =

            Modifier.fillMaxWidth(),

        color =
            ScreenBackground

    ) {


        Card(

            modifier = Modifier

                .fillMaxWidth()

                .padding(

                    start = 28.dp,

                    end = 28.dp,

                    top = 10.dp,

                    bottom = 18.dp
                ),

            shape =
                RoundedCornerShape(22.dp),

            colors =

                CardDefaults.cardColors(

                    containerColor =
                        Color.White
                ),

            elevation =

                CardDefaults.cardElevation(

                    defaultElevation =
                        8.dp
                )

        ) {


            Row(

                modifier = Modifier

                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = 24.dp,
                        vertical = 12.dp
                    ),


                verticalAlignment =
                    Alignment.CenterVertically

            ) {


                // =================================
                // CART INFO
                // =================================

                Box(

                    modifier = Modifier

                        .size(48.dp)

                        .background(

                            color =
                                SoftAccent,

                            shape =
                                RoundedCornerShape(
                                    15.dp
                                )
                        ),


                    contentAlignment =
                        Alignment.Center

                ) {


                    Text(

                        text = "🛒",

                        fontSize = 20.sp
                    )
                }


                Spacer(

                    modifier =
                        Modifier.width(14.dp)
                )


                Column(

                    modifier =
                        Modifier.weight(1f)

                ) {


                    Text(

                        text =

                            if (totalItems == 0) {

                                "No items selected"

                            } else {

                                "$totalItems item(s) selected"
                            },


                        fontSize =
                            12.sp,


                        color =
                            LightText
                    )


                    Spacer(

                        modifier =
                            Modifier.height(3.dp)
                    )


                    Text(

                        text =
                            "₹${totalPrice.toInt()}",


                        fontSize =
                            26.sp,


                        fontWeight =
                            FontWeight.Bold,


                        color =
                            DarkText
                    )
                }


                // =================================
                // PAY BUTTON
                // =================================

                Button(

                    onClick =
                        onPayClick,


                    enabled =
                        cart.isNotEmpty(),


                    modifier = Modifier

                        .width(150.dp)

                        .height(52.dp),


                    shape =
                        RoundedCornerShape(15.dp),


                    colors =

                        ButtonDefaults.buttonColors(

                            containerColor =
                                PayButtonColor,


                            disabledContainerColor =
                                Color(0xFFE4E4E2),


                            disabledContentColor =
                                LightText
                        )

                ) {


                    Text(

                        text = "PAY  →",


                        fontSize =
                            15.sp,


                        fontWeight =
                            FontWeight.Bold
                    )
                }
            }
        }
    }
}