@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personalfinanceos.app.feature.accounts.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.ArchiveAccount
import com.personalfinanceos.feature.accounts.domain.DeleteAccount
import com.personalfinanceos.feature.accounts.domain.UnarchiveAccount
import com.personalfinanceos.feature.transactions.domain.DeleteTransaction
import com.personalfinanceos.feature.transactions.domain.Transaction
import com.personalfinanceos.feature.transactions.domain.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 8.5 (listing + empty state), 8.4 (archive confirmation), 8.9 (delete confirmation, with
 *  an explicit warning when the movement is a transfer). */
@Composable
fun AccountDetailScreen(
    accountId: String,
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    archiveAccount: ArchiveAccount,
    unarchiveAccount: UnarchiveAccount,
    deleteAccount: DeleteAccount,
    deleteTransaction: DeleteTransaction,
    onBack: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onTransfer: () -> Unit,
    onEditTransaction: (String) -> Unit,
) {
    val id = AccountId(accountId)
    val accountWithBalance by accountRepository.observeById(id).collectAsState(initial = null)
    val transactions by transactionRepository.observeByAccount(id).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showArchiveConfirmation by remember { mutableStateOf(false) }
    var transactionPendingDeletion by remember { mutableStateOf<Transaction?>(null) }

    val account = accountWithBalance
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(account?.account?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (account != null) {
                Card(Modifier.fillMaxWidth().padding(16.dp)) {
                    ListItem(
                        headlineContent = { Text("Saldo") },
                        trailingContent = { Text(account.confirmedBalance.format()) },
                    )
                    if (!account.pendingAmount.isZero) {
                        ListItem(
                            headlineContent = { Text("Pendente") },
                            trailingContent = { Text(account.pendingAmount.format()) },
                        )
                    }
                }

                if (account.account.isArchived) {
                    // Transacoes spec, "Conta arquivada": an archived account must not
                    // appear as a possible movement destination at all — not merely be
                    // rejected after the attempt.
                    Text(
                        "Conta arquivada — não aceita novos movimentos.",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAddExpense) { Text("Despesa") }
                        Button(onClick = onAddIncome) { Text("Receita") }
                        OutlinedButton(onClick = onTransfer) { Text("Transferir") }
                    }
                }

                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (account.account.isArchived) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                val result = unarchiveAccount(id)
                                withContext(Dispatchers.Main) {
                                    if (result is Result.Err) {
                                        errorMessage = "Já existe uma conta activa com esse nome."
                                    }
                                }
                            }
                        }) { Text("Reactivar") }
                    } else {
                        OutlinedButton(onClick = { showArchiveConfirmation = true }) { Text("Arquivar") }
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val result = deleteAccount(id)
                            withContext(Dispatchers.Main) {
                                when (result) {
                                    is Result.Ok -> onBack()
                                    is Result.Err -> errorMessage =
                                        "Esta conta tem movimentos associados. Arquive-a em vez de eliminar."
                                }
                            }
                        }
                    }) { Text("Eliminar conta") }
                }
                errorMessage?.let { Text(it, modifier = Modifier.padding(horizontal = 16.dp)) }
            }

            if (transactions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sem movimentos. Registe o primeiro.")
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    items(transactions, key = { it.id.value }) { transaction ->
                        ListItem(
                            modifier = Modifier.clickable { onEditTransaction(transaction.id.value) },
                            headlineContent = { Text(transaction.description ?: transaction.type.name) },
                            supportingContent = { Text(transaction.occurredAt.toString()) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(transaction.signedAmount.format())
                                    IconButton(onClick = { transactionPendingDeletion = transaction }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar movimento")
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showArchiveConfirmation && account != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirmation = false },
            title = { Text("Arquivar conta") },
            text = {
                Text(
                    if (account.confirmedBalance.isZero) {
                        "Esta conta será arquivada."
                    } else {
                        "${account.confirmedBalance.format()} deixarão de contar para o saldo total."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showArchiveConfirmation = false
                    scope.launch { archiveAccount(id) }
                }) { Text("Arquivar") }
            },
            dismissButton = { TextButton(onClick = { showArchiveConfirmation = false }) { Text("Cancelar") } },
        )
    }

    transactionPendingDeletion?.let { transaction ->
        AlertDialog(
            onDismissRequest = { transactionPendingDeletion = null },
            title = { Text("Eliminar movimento") },
            text = {
                Text(
                    if (transaction.transferGroupId != null) {
                        "Esta é uma transferência — os dois lançamentos serão eliminados em conjunto."
                    } else {
                        "Esta acção não pode ser desfeita."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { deleteTransaction(transaction.id) }
                    transactionPendingDeletion = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { transactionPendingDeletion = null }) { Text("Cancelar") } },
        )
    }
}
