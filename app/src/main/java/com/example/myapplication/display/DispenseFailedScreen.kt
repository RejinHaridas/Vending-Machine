package com.example.myapplication.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.Product


@Composable
fun DispenseFailedScreen(

    product: Product?,

    reason: String,

    onContinue: () -> Unit

) {

    Column(

        modifier =
            Modifier
                .fillMaxSize()
                .padding(32.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.Center
    ) {

        Card(

            shape =
                RoundedCornerShape(24.dp)

        ) {

            Column(

                modifier =
                    Modifier
                        .padding(32.dp),

                horizontalAlignment =
                    Alignment.CenterHorizontally,

                verticalArrangement =
                    Arrangement.spacedBy(16.dp)
            ) {

                Text(

                    text =
                        "Dispensing Failed",

                    style =
                        MaterialTheme.typography.headlineMedium
                )


                Text(

                    text =
                        product?.name
                            ?: "Product"
                )


                Text(

                    text =
                        reason,

                    style =
                        MaterialTheme.typography.bodyLarge
                )


                Text(

                    text =
                        "Please contact support for assistance.",

                    style =
                        MaterialTheme.typography.bodyMedium
                )


                Button(

                    onClick =
                        onContinue
                ) {

                    Text(
                        "Return to Home"
                    )
                }
            }
        }
    }
}