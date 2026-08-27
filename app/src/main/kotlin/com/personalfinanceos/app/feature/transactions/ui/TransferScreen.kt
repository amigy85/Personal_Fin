@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personalfinanceos.app.feature.transactions.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.transactions.domain.Transfer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** 8.7 — distinct source and destination, presented neutrally: never as income, never as
 *  expense, just money moving between the user's own accounts. */
@Composable
fun TransferScreen(
    accountRepository: AccountRepository,
    transfer: Transfer,
    onDone: () -> Unit,
) {
    val accounts by accountRepository.observeActive().collectAsState(initial = emptyList())
    var fromId by remember { mutableStateOf<String?>(null) }
    var toId by remember { mutableStateOf<String?>(null) }
    var amountText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transferência entre contas") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            Text("Origem")
            LazyRow {
                items(accounts) { candidate ->
                    FilterChip(
                        modifier = Modifier.padding(end = 8.dp),
                        selected = fromId == candidate.account.id.value,
                        onClick = { fromId = candidate.account.id.value },
                        label = { Text(candidate.account.name) },
                    )
                }
            }

            Text("Destino", modifier = Modifier.padding(top = 8.dp))
            LazyRow {
                items(accounts) { candidate ->
                    FilterChip(
                        modifier = Modifier.padding(end = 8.dp),
                        selected = toId == candidate.account.id.value,
                        onClick = { toId = candidate.account.id.value },
                        label = { Text(candidate.account.name) },
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Montante") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )

            errorMessage?.let { Text(it) }

            Button(
                modifier = Modifier.padding(top = 16.dp),
                onClick = {
                    val from = fromId
                    val to = toId
                    val amount = Money.parse(amountText)
                    if (from == null || to == null) {
                        errorMessage = "Escolha a origem e o destino."
                        return@Button
                    }
                    if (amount == null) {
                        errorMessage = "Montante inválido."
                        return@Button
                    }
                    scope.launch {
                        val result = transfer(AccountId(from), AccountId(to), amount, today, null)
                        withContext(Dispatchers.Main) {
                            when (result) {
                                is Result.Ok -> onDone()
                                is Result.Err -> errorMessage = result.error.toActionableMessage()
                            }
                        }
                    }
                },
            ) {
                Text("Transferir")
            }
        }
    }
}
