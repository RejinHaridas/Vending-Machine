package com.example.myapplication.display

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.DarkText
import com.example.myapplication.LightText
import com.example.myapplication.Product
import com.example.myapplication.ProductCardColor
import com.example.myapplication.SoftBorder
import com.example.myapplication.SoftRed
import com.example.myapplication.VendingRed
import androidx.compose.ui.graphics.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size

// ============================================================
// PRODUCT CARD
// ============================================================



@Composable
fun ProductQuantityCard(

    product: Product,

    quantity: Int,

    isFaulty: Boolean,

    onAdd: () -> Unit,

    onRemove: () -> Unit

) {


    val cardScale by animateFloatAsState(

        targetValue =

            if (quantity > 0) {

                0.97f

            } else {

                1f
            },


        animationSpec =
            spring(),


        label =
            "ProductCardScale"
    )


    val selectedBorder =

        if (quantity > 0) {

            VendingRed

        } else {

            SoftBorder
        }


    Card(

        modifier = Modifier

            .fillMaxWidth()

            .height(190.dp)

            .scale(cardScale),


        shape =
            RoundedCornerShape(20.dp),


        colors =

            CardDefaults.cardColors(

                containerColor =

                    if (quantity > 0) {

                        Color(0xFFFFFCF9)

                    } else {

                        ProductCardColor
                    }
            ),


        elevation =

            CardDefaults.cardElevation(

                defaultElevation =

                    if (quantity > 0) {

                        7.dp

                    } else {

                        3.dp
                    }
            )

    ) {


        Column(

            modifier = Modifier

                .fillMaxSize()

                .border(

                    width =

                        if (quantity > 0) {

                            1.5.dp

                        } else {

                            1.dp
                        },

                    color =
                        selectedBorder,

                    shape =
                        RoundedCornerShape(20.dp)
                )

                .padding(

                    horizontal = 12.dp,

                    vertical = 10.dp
                ),


            horizontalAlignment =
                Alignment.CenterHorizontally

        ) {


            // =================================
            // PRODUCT IMAGE
            // =================================

            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .height(92.dp),

                contentAlignment =
                    Alignment.Center

            ) {


                Image(

                    painter =

                        painterResource(
                            product.imageRes
                        ),

                    contentDescription =
                        product.name,


                    modifier = Modifier

                        .fillMaxSize()

                        .padding(5.dp),


                    contentScale =
                        ContentScale.Fit
                )
            }


            // =================================
            // PRODUCT NAME
            // =================================

            Text(

                text =
                    product.name,


                fontSize =
                    14.sp,


                fontWeight =
                    FontWeight.SemiBold,


                color =
                    DarkText,


                maxLines =
                    1,


                textAlign =
                    TextAlign.Center
            )


            Spacer(

                modifier =
                    Modifier.height(2.dp)
            )


            // =================================
            // PRICE
            // =================================

            Text(

                text =
                    "₹${product.price.toInt()}",


                fontSize =
                    12.sp,


                fontWeight =
                    FontWeight.Bold,


                color =
                    LightText
            )

            if (isFaulty) {
                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                Text(
                    text = "UNDER MAINTENANCE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Red,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(

                modifier =
                    Modifier.weight(1f)
            )


            // =================================
            // ADD BUTTON
            // =================================

            if (quantity == 0) {


                Box(

                    modifier = Modifier

                        .fillMaxWidth()

                        .height(34.dp)

                        .background(

                            color =
                                SoftAccent,


                            shape =
                                RoundedCornerShape(12.dp)
                        )

                        .clickable {

                            onAdd()
                        },


                    contentAlignment =
                        Alignment.Center

                ) {


                    Text(

                        text =
                            "ADD TO CART",


                        fontSize =
                            11.sp,


                        fontWeight =
                            FontWeight.Bold,


                        color =
                            DarkText
                    )
                }

            } else {


                // =================================
                // QUANTITY CONTROLS
                // =================================

                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .height(36.dp)

                        .background(

                            color =
                                SoftSelected,


                            shape =
                                RoundedCornerShape(12.dp)
                        )

                        .padding(

                            horizontal = 4.dp
                        ),


                    verticalAlignment =
                        Alignment.CenterVertically

                ) {


                    // -------------------------
                    // MINUS
                    // -------------------------

                    Box(

                        modifier = Modifier

                            .size(30.dp)

                            .background(

                                color =
                                    Color.White,


                                shape =
                                    CircleShape
                            )

                            .clickable {

                                onRemove()
                            },


                        contentAlignment =
                            Alignment.Center

                    ) {


                        Text(

                            text = "−",

                            fontSize =
                                20.sp,


                            fontWeight =
                                FontWeight.Bold,


                            color =
                                DarkText
                        )
                    }


                    // -------------------------
                    // QUANTITY
                    // -------------------------

                    Box(

                        modifier = Modifier

                            .weight(1f),

                        contentAlignment =
                            Alignment.Center

                    ) {


                        Text(

                            text =
                                quantity.toString(),


                            fontSize =
                                16.sp,


                            fontWeight =
                                FontWeight.Bold,


                            color =
                                DarkText
                        )
                    }


                    // -------------------------
                    // PLUS
                    // -------------------------

                    Box(

                        modifier = Modifier

                            .size(30.dp)

                            .background(

                                color =
                                    PayButtonColor,


                                shape =
                                    CircleShape
                            )

                            .clickable {

                                onAdd()
                            },


                        contentAlignment =
                            Alignment.Center

                    ) {


                        Text(

                            text = "+",

                            fontSize =
                                18.sp,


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