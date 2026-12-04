package com.example.myapplication.display

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.DarkText
import com.example.myapplication.LightText
import com.example.myapplication.ScreenBackground
import com.example.myapplication.VendingRed
import com.example.myapplication.VendingViewModel
import kotlinx.coroutines.delay

// ============================================================
// MULTI PRODUCT DISPENSING SCREEN
// ============================================================

@Composable
fun MultiProductDispensingScreen(

    viewModel: VendingViewModel

) {


    val dispensingQueue =

        remember {

            viewModel.getDispensingQueue()
        }


/*    LaunchedEffect(
        Unit
    ) {


        dispensingQueue.forEachIndexed {

                index,
                product ->


*//*            viewModel.setCurrentProduct(
                product
            )*//*


*//*            viewModel.updateDispensingIndex(
                index
            )*//*


            *//*
             * SEND MOTOR COMMAND
             *//*

*//*
            viewModel.dispenseSpecificProduct(
                product
            )
*//*


            *//*
             * TEMPORARY DELAY
             *
             * Later replace this with
             * actual VMC feedback.
             *//*

            delay(
                4000
            )
        }


        delay(
            1500
        )


        viewModel.finishOrder()
    }*/


    val currentProduct =

        viewModel.currentDispensingProduct


    Column(

        modifier =
            Modifier

                .fillMaxSize()

                .background(
                    ScreenBackground
                )

                .padding(
                    24.dp
                ),


        horizontalAlignment =
            Alignment.CenterHorizontally,


        verticalArrangement =
            Arrangement.Center

    ) {


        Text(

            text =
                "DISPENSING",

            fontSize =
                26.sp,

            fontWeight =
                FontWeight.Bold,

            color =
                VendingRed
        )


        Spacer(
            modifier =
                Modifier.height(
                    30.dp
                )
        )


        currentProduct?.let { product ->


            Image(

                painter =
                    painterResource(
                        product.imageRes
                    ),

                contentDescription =
                    product.name,


                modifier =
                    Modifier.size(
                        180.dp
                    ),


                contentScale =
                    ContentScale.Fit
            )


            Spacer(
                modifier =
                    Modifier.height(
                        20.dp
                    )
            )


            Text(

                text =
                    product.name,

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
                    "Motor ${product.motorNumber}",

                fontSize =
                    14.sp,

                color =
                    LightText
            )
        }


        Spacer(
            modifier =
                Modifier.height(
                    30.dp
                )
        )


        CircularProgressIndicator(

            modifier =
                Modifier.size(
                    45.dp
                ),

            color =
                VendingRed
        )


        Spacer(
            modifier =
                Modifier.height(
                    20.dp
                )
        )


        Text(

            text =

                "Dispensing product " +

                        "${viewModel.dispensingIndex + 1} " +

                        "of ${viewModel.totalProductsToDispense}",


            fontSize =
                15.sp,

            color =
                LightText
        )


        Spacer(
            modifier =
                Modifier.height(
                    10.dp
                )
        )


        Text(

            text =
                "Please wait...",

            fontSize =
                13.sp,

            color =
                LightText
        )
    }
}