package com.example.ui.screens.shopkeeper

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.core.ShopSettings
import com.example.data.CustomerEntity
import com.example.data.KhataTransactionEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalSemanticColors
import com.example.utils.WhatsAppHelper

@Composable
fun KhataScreen(
    customers: List<CustomerEntity>,
    allTransactions: List<KhataTransactionEntity>,
    settings: ShopSettings,
    onAddCustomer: (String, String, String) -> Unit,
    onRecordTransaction: (Long, String, Double, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current

    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var showAddCustomer by remember { mutableStateOf(false) }
    var txDialogType by remember { mutableStateOf<String?>(null) } // CREDIT or PAYMENT

    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }

    if (selectedCustomer != null) {
        BackHandler { selectedCustomerId = null }
        val custTx = remember(allTransactions, selectedCustomer.id) {
            allTransactions.filter { it.customerId == selectedCustomer.id }
                .sortedByDescending { it.timestamp }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Header with Back + Customer Name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedCustomerId = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedCustomer.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${selectedCustomer.mobile} • ${selectedCustomer.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Balance Banner + WhatsApp Reminder
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedCustomer.totalBalance > 0) semantic.dangerContainer else semantic.successContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                if (selectedCustomer.totalBalance > 0) s.balanceDue else s.settled,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedCustomer.totalBalance > 0) semantic.danger else semantic.success
                            )
                            Text(
                                FormatUtils.currencyShort(selectedCustomer.totalBalance),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (selectedCustomer.totalBalance > 0) semantic.danger else semantic.success
                            )
                        }
                        if (selectedCustomer.totalBalance > 0) {
                            Button(
                                onClick = {
                                    WhatsAppHelper.sendUdharReminder(
                                        context = context,
                                        customer = selectedCustomer,
                                        shopName = settings.shopName,
                                        shopNameHi = settings.shopNameHi,
                                        isHindi = s.lang == AppLang.HI
                                    ).onFailure {
                                        onShowMessage("Could not open WhatsApp: ${it.message}")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("whatsapp_reminder_button")
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.whatsappReminder)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { txDialogType = "CREDIT" },
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.danger),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("give_udhar_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.giveUdhar)
                        }
                        Button(
                            onClick = { txDialogType = "PAYMENT" },
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.success),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("receive_jama_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.receiveJama)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (custTx.isEmpty()) {
                EmptyStateCard(
                    Icons.Default.AccountBalanceWallet,
                    s.noTransactions,
                    if (s.lang == AppLang.HI) "ऊपर से उधार या जमा दर्ज करें" else "Tap Give Udhar or Receive Jama above."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(custTx, key = { it.id }) { tx ->
                        val isCredit = tx.type == "CREDIT"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (isCredit) semantic.dangerContainer else semantic.successContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isCredit) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                        contentDescription = null,
                                        tint = if (isCredit) semantic.danger else semantic.success,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isCredit) s.giveUdhar else s.receiveJama,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(tx.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        FormatUtils.formatDateTime(tx.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${if (isCredit) "+" else "-"}${FormatUtils.currencyShort(tx.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCredit) semantic.danger else semantic.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        txDialogType?.let { type ->
            var amountText by remember { mutableStateOf("") }
            var noteText by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { txDialogType = null },
                title = { Text(if (type == "CREDIT") s.giveUdhar else s.receiveJama) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text(s.amount) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("khata_tx_amount_input")
                        )
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text(s.noteOptional) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0) {
                                onRecordTransaction(selectedCustomer.id, type, amt, noteText)
                                txDialogType = null
                            }
                        },
                        enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0,
                        modifier = Modifier.testTag("khata_tx_save_button")
                    ) { Text(s.save) }
                },
                dismissButton = {
                    TextButton(onClick = { txDialogType = null }) { Text(s.cancel) }
                }
            )
        }
        return
    }

    // Main Khata Customer List View
    val totalPending = customers.sumOf { it.totalBalance.coerceAtLeast(0.0) }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Total Receivable Hero Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(s.totalReceivable, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            FormatUtils.currencyShort(totalPending),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${customers.count { it.totalBalance > 0 }} / ${customers.size} customers due",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFEF3C7)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(customers, key = { it.id }) { cust ->
                    val isDue = cust.totalBalance > 0
                    Card(
                        onClick = { selectedCustomerId = cust.id },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth().testTag("khata_customer_${cust.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (isDue) semantic.dangerContainer else semantic.successContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    cust.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isDue) semantic.danger else semantic.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cust.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    cust.mobile,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    FormatUtils.currencyShort(cust.totalBalance),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDue) semantic.danger else semantic.success,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isDue) s.balanceDue else s.settled,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDue) semantic.danger else semantic.success
                                )
                            }
                            if (isDue) {
                                IconButton(
                                    onClick = {
                                        WhatsAppHelper.sendUdharReminder(
                                            context = context,
                                            customer = cust,
                                            shopName = settings.shopName,
                                            shopNameHi = settings.shopNameHi,
                                            isHindi = s.lang == AppLang.HI
                                        ).onFailure {
                                            onShowMessage("WhatsApp error: ${it.message}")
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Chat,
                                        contentDescription = s.whatsappReminder,
                                        tint = Color(0xFF15803D)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddCustomer = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_customer_fab")
        ) {
            Icon(Icons.Default.PersonAdd, contentDescription = s.addCustomer)
        }
    }

    if (showAddCustomer) {
        var name by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCustomer = false },
            title = { Text(s.addCustomer) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(s.customerName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(12) },
                        label = { Text(s.mobileNumber) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(s.address) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomer(name, mobile, address)
                        showAddCustomer = false
                    },
                    enabled = name.isNotBlank() && mobile.length >= 10
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomer = false }) { Text(s.cancel) }
            }
        )
    }
}
