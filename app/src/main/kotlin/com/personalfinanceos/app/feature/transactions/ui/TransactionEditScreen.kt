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
import androidx.compose.runtime.LaunchedEffect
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
import com.personalfinanceos.feature.transactions.domain.EditTransaction
import com.personalfinanceos.feature.transactions.domain.RecordTransaction
import com.personalfinanceos.feature.transactions.domain.TransactionDraft
import com.personalfinanceos.feature.transactions.domain.TransactionError
import com.personalfinanceos.feature.transactions.domain.TransactionId
import com.personalfinanceos.feature.transactions.domain.TransactionRepository
import com.personalfinanceos.feature.transactions.domain.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** 8.6 — expense and income, creation and edit; the date picker never accepts a value past
 *  today. 8.8 — a non-blocking warning is shown when the resulting balance goes negative. */
@Composable
fun TransactionEditScreen(
    accountId: String,
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    recordTransaction: RecordTransaction,
    editTransaction: EditTransaction,
    type: TransactionType,
    editingTransactionId: String?,
    onDone: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var negativeBalanceWarning by remember { mutableStateOf(false) }
    var effectiveType by remember { mutableStateOf(type) }
    val scope = rememberCoroutineScope()
    val isEditing = editingTransactionId != null

    LaunchedEffect(editingTransactionId) {
        if (editingTransactionId != null) {
            transactionRepository.findById(TransactionId(editingTransactionId))?.let { transaction ->
                amountText = transaction.signedAmount.let { if (it.isNegative) -it else it }.format()
                description = transaction.description.orEmpty()
                date = transaction.occurredAt
                effectiveType = transaction.type
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (effectiveType == TransactionType.EXPENSE) "Despesa" else "Receita") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Montante") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descrição (opcional)") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Text("Data", modifier = Modifier.padding(top = 8.dp))
            // A selector limited to today and the recent past — task 8.6. There is no
            // affordance for a future date at all, rather than offering one and rejecting
            // it after the fact.
            val dateChoices = remember(today) { (0..3).map { today.minusDays(it.toLong()) } }
            LazyRow(Modifier.padding(top = 4.dp)) {
                items(dateChoices) { choice ->
                    val label = when (choice) {
                        today -> "Hoje"
                        today.minusDays(1) -> "Ontem"
                        else -> choice.toString()
                    }
                    FilterChip(
                        modifier = Modifier.padding(end = 8.dp),
                        selected = date == choice,
                        onClick = { date = choice },
                        label = { Text(label) },
                    )
                }
            }

            errorMessage?.let { Text(it) }
            if (negativeBalanceWarning) {
                // Non-blocking: the movement is already recorded, this is purely informational.
                Text("Aviso: o saldo desta conta ficou negativo.")
            }

            Button(
                modifier = Modifier.padding(top = 16.dp),
                onClick = {
                    if (negativeBalanceWarning) {
                        onDone()
                        return@Button
                    }
                    val amount = Money.parse(amountText)
                    if (amount == null) {
                        errorMessage = "Montante inválido."
                        return@Button
                    }
                    scope.launch {
                        val account = accountRepository.findById(AccountId(accountId)) ?: return@launch
                        val draft = TransactionDraft(AccountId(accountId), effectiveType, amount, account.currency, date, description.ifBlank { null })
                        if (isEditing) {
                            val result = editTransaction(TransactionId(editingTransactionId!!), draft)
                            withContext(Dispatchers.Main) {
                                when (result) {
                                    is Result.Ok -> onDone()
                                    is Result.Err -> errorMessage = result.error.toActionableMessage()
                                }
                            }
                        } else {
                            val result = recordTransaction(draft)
                            withContext(Dispatchers.Main) {
                                when (result) {
                                    is Result.Ok -> {
                                        if (result.value.resultingBalance.isNegative) {
                                            negativeBalanceWarning = true
                                        } else {
                                            onDone()
                                        }
                                    }
                                    is Result.Err -> errorMessage = result.error.toActionableMessage()
                                }
                            }
                        }
                    }
                },
            ) {
                Text(if (negativeBalanceWarning) "Continuar" else if (isEditing) "Guardar" else "Registar")
            }
        }
    }
}

internal fun TransactionError.toActionableMessage(): String = when (this) {
    TransactionError.AmountNotPositive -> "O montante tem de ser superior a zero."
    TransactionError.FutureDate -> "A data não pode ser futura."
    TransactionError.AccountArchived -> "Esta conta está arquivada."
    TransactionError.SameAccount -> "As contas têm de ser diferentes."
    TransactionError.CurrencyMismatch -> "Moeda incompatível com a conta."
    TransactionError.NotFound -> "Movimento não encontrado."
}
