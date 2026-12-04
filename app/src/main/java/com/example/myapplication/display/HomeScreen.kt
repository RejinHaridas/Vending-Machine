package com.example.myapplication.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.DarkText
import com.example.myapplication.Product
import com.example.myapplication.ScreenBackground
import com.example.myapplication.VendingViewModel


import androidx.compose.foundation.background


import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp




import androidx.compose.ui.graphics.Color


val HeaderColor = Color(0xFFFAFAF8)

val ProductCardColor = Color(0xFFFFFFFF)




val SoftSelected = Color(0xFFF1EDE7)


val PayButtonColor = Color(0xFF343434)

// ============================================================
// HOME SCREEN
// ============================================================


@Composable
fun HomeScreen(
    products: List<Product>,
    viewModel: VendingViewModel,
    onPayClick: () -> Unit
){

    Scaffold(

        containerColor = ScreenBackground,


        topBar = {

            VendingMachineHeader(

                cartCount =
                    viewModel.getTotalQuantity()
            )
        },


        bottomBar = {

            VendingCartPanel(

                cart = viewModel.cart,

                totalPrice =
                    viewModel.getTotalPrice(),

                onPayClick = {

                    viewModel.proceedToPayment()
                }
            )
        }

    ) { innerPadding ->


        Box(

            modifier = Modifier

                .fillMaxSize()

                .padding(innerPadding)

                .background(

                    Brush.verticalGradient(

                        colors = listOf(

                            Color(0xFFF9F9F7),

                            Color(0xFFF1F1EE),

                            Color(0xFFECECE9)
                        )
                    )
                )

        ) {


            Column(

                modifier = Modifier

                    .fillMaxSize()

                    .padding(

                        start = 28.dp,

                        end = 28.dp,

                        top = 18.dp,

                        bottom = 8.dp
                    )

            ) {


                // =====================================
                // PAGE TITLE
                // =====================================

                Text(

                    text = "Select Your Products",

                    fontSize = 28.sp,

                    fontWeight = FontWeight.Bold,

                    color = DarkText
                )


                Spacer(

                    modifier =
                        Modifier.height(4.dp)
                )


                Text(

                    text =
                        "Choose your favorite items and adjust the quantity",

                    fontSize = 14.sp,

                    color = LightText
                )


                Spacer(

                    modifier =
                        Modifier.height(20.dp)
                )


                // =====================================
                // MAIN PRODUCT AREA
                // =====================================

                Surface(

                    modifier = Modifier

                        .fillMaxWidth()

                        .weight(1f),


                    shape =
                        RoundedCornerShape(28.dp),


                    color =
                        Color(0xFFF8F8F6),


                    shadowElevation =
                        2.dp

                ) {


                    LazyVerticalGrid(

                        columns =
                            GridCells.Fixed(3),


                        modifier = Modifier

                            .fillMaxSize()

                            .padding(

                                start = 22.dp,

                                end = 22.dp,

                                top = 20.dp,

                                bottom = 20.dp
                            ),


                        horizontalArrangement =

                            Arrangement.spacedBy(
                                18.dp
                            ),


                        verticalArrangement =

                            Arrangement.spacedBy(
                                18.dp
                            )


                    ) {


                        items(

                            items = products,

                            key = { product ->

                                product.id
                            }

                        ) { product ->


                            ProductQuantityCard(

                                product = product,


                                quantity =

                                    viewModel.getQuantity(
                                        product
                                    ),

                                isFaulty = viewModel.isSlotFaulty(product),


                                onAdd = {

                                    viewModel.addProduct(
                                        product
                                    )
                                },


                                onRemove = {

                                    viewModel.removeProduct(
                                        product
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}