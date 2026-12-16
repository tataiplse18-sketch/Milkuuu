package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DairyProfile
import com.example.ui.components.AuroraBackground
import com.example.ui.components.DairyDropLogo
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald

@Composable
fun SetupWizardScreen(
    initialProfile: DairyProfile,
    onCompleteSetup: (
        dairyName: String,
        ownerName: String,
        phone: String,
        address: String,
        cowRate: Double,
        buffaloRate: Double,
        mixedRate: Double,
    ) -> Unit,
    onSkip: () -> Unit,
) {
    var dairyName by remember(initialProfile) { mutableStateOf(initialProfile.dairyName.ifBlank { "Meri Dairy" }) }
    var ownerName by remember(initialProfile) { mutableStateOf(initialProfile.ownerName) }
    var phone by remember(initialProfile) { mutableStateOf(initialProfile.phone) }
    var address by remember(initialProfile) { mutableStateOf(initialProfile.address) }
    var cowRate by remember(initialProfile) { mutableStateOf(initialProfile.cowRate.toInt().toString()) }
    var buffaloRate by remember(initialProfile) { mutableStateOf(initialProfile.buffaloRate.toInt().toString()) }
    var mixedRate by remember(initialProfile) { mutableStateOf(initialProfile.mixedRate.toInt().toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DairyDropLogo(size = 40.dp)
                        Column {
                            Text(
                                text = "Dairy Setup",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Apni dairy aur doodh ke rate set karein",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("wizard_skip_button"),
                    ) {
                        Text("Baad mein")
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_dairy_hero_1797423991589),
                    contentDescription = "Dairy setup illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )

                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "1. Dairy Ki Jankari",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        OutlinedTextField(
                            value = dairyName,
                            onValueChange = { dairyName = it },
                            label = { Text("Dairy ka Naam *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wizard_dairy_name"),
                        )
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Malik ka Naam") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Pata / Gaon / Ward") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "2. Aaj ke Doodh Rates (₹ / Liter)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = cowRate,
                                onValueChange = { cowRate = it },
                                label = { Text("Cow ₹/L") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = buffaloRate,
                                onValueChange = { buffaloRate = it },
                                label = { Text("Buffalo ₹/L") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = mixedRate,
                                onValueChange = { mixedRate = it },
                                label = { Text("Mixed ₹/L") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = "Note: Rate badalne par purane deliveries ka hisab nahi badlega.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Button(
                    onClick = {
                        val c = cowRate.toDoubleOrNull()
                        val b = buffaloRate.toDoubleOrNull()
                        val m = mixedRate.toDoubleOrNull()
                        when {
                            dairyName.isBlank() -> errorText = "Dairy ka naam zaroori hai"
                            c == null || c <= 0 || b == null || b <= 0 || m == null || m <= 0 ->
                                errorText = "Teeno doodh rates 0 se zyada dalein"
                            else -> {
                                errorText = null
                                onCompleteSetup(dairyName, ownerName, phone, address, c, b, m)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepEmerald,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("wizard_save_button"),
                ) {
                    Text("Shuru Karein", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
