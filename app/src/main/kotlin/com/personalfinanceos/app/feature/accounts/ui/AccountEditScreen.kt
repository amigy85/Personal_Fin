@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personalfinanceos.app.feature.accounts.ui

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
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountError
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.accounts.domain.EditAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 8.3 — creation and edit, with an actionable message for every [AccountError]. */
@Composable
fun AccountEditScreen(
    accountRepository: AccountRepository,
    createAccount: CreateAccount,
    editAccount: EditAccount,
    editingAccountId: String?,
    onDone: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.BANK) }
    var initialBalanceText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val isEditing = editingAccountId != null

    LaunchedEffect(editingAccountId) {
        if (editingAccountId != null) {
            accountRepository.findById(AccountId(editingAccountId))?.let { account ->
                name = account.name
                type = account.type
                initialBalanceText = account.initialBalance.format()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Editar conta" else "Nova conta") },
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
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome") },
                modifier = Modifier.fillMaxWidth(),
            )

            LazyRow(Modifier.padding(top = 8.dp)) {
                items(AccountType.entries) { candidate ->
                    FilterChip(
                        modifier = Modifier.padding(end = 8.dp),
                        selected = type == candidate,
                        onClick = { type = candidate },
                        label = { Text(candidate.name) },
                    )
                }
            }

            if (!isEditing) {
                OutlinedTextField(
                    value = initialBalanceText,
                    onValueChange = { initialBalanceText = it },
                    label = { Text("Saldo inicial") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            } else {
                Text("O saldo corrige-se através de um movimento de ajuste, não aqui.")
            }

            errorMessage?.let { Text(it) }

            Button(
                modifier = Modifier.padding(top = 16.dp),
                onClick = {
                    scope.launch {
                        val result = if (isEditing) {
                            editAccount(AccountId(editingAccountId!!), name, type)
                        } else {
                            val initial = Money.parse(initialBalanceText.ifBlank { "0,00" })
                            if (initial == null) {
                                errorMessage = "Montante inválido."
                                return@launch
                            }
                            createAccount(AccountDraft(name, type, initial))
                        }
                        withContext(Dispatchers.Main) {
                            when (result) {
                                is Result.Ok -> onDone()
                                is Result.Err -> errorMessage = result.error.toActionableMessage()
                            }
                        }
                    }
                },
            ) {
                Text(if (isEditing) "Guardar" else "Criar conta")
            }
        }
    }
}

private fun AccountError.toActionableMessage(): String = when (this) {
    AccountError.NameBlank -> "O nome é obrigatório."
    AccountError.NameTaken -> "Já existe uma conta com esse nome."
    AccountError.NegativeBalanceNotAllowed -> "O saldo inicial não pode ser negativo neste tipo de conta."
    AccountError.UnsupportedCurrency -> "Só é permitida a moeda MZN."
    AccountError.HasTransactions -> "Esta conta tem movimentos associados."
    AccountError.Archived -> "Esta conta está arquivada."
    AccountError.NotFound -> "Conta não encontrada."
}
