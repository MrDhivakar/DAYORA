package online.dhiva404.dayora.features.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Voluntary support / donation settings.
 * Put your own UPI id in [UPI_ID]. While it is blank the whole "Support" section stays hidden.
 */
object DonationConfig {
    const val UPI_ID = "vikram74483051@okicici"
    const val PAYEE_NAME = "Dhivakar S"
    val amounts = listOf(20, 50, 100, 200)
    val enabled: Boolean get() = UPI_ID.isNotBlank()
}

/** Card content for the "Support DAYORA" section. Everything stays free; donating is optional. */
@Composable
fun SupportContent(onBeforeLaunch: () -> Unit) {
    val context = LocalContext.current
    var amount by remember { mutableIntStateOf(DonationConfig.amounts[1]) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text("Support DAYORA", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            "DAYORA is free. If you like it, a small tip helps me keep improving it. Totally optional.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DonationConfig.amounts.forEach { a ->
                FilterChip(
                    selected = amount == a,
                    onClick = { amount = a },
                    label = { Text("₹$a") }
                )
            }
        }
        Button(
            onClick = {
                onBeforeLaunch()
                payWithUpi(context, amount)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Pay ₹$amount with UPI") }
        OutlinedButton(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("UPI ID", DonationConfig.UPI_ID))
                Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Copy UPI ID: ${DonationConfig.UPI_ID}") }
    }
}

private fun payWithUpi(context: Context, amount: Int) {
    val uri = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", DonationConfig.UPI_ID)
        .appendQueryParameter("pn", DonationConfig.PAYEE_NAME)
        .appendQueryParameter("am", amount.toString())
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tn", "Support DAYORA")
        .build()
    val chooser = Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), "Pay with")
    try {
        context.startActivity(chooser)
    } catch (e: Exception) {
        Toast.makeText(context, "No UPI app found. You can copy the UPI ID instead.", Toast.LENGTH_LONG).show()
    }
}
