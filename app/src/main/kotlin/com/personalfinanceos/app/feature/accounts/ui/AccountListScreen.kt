@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personalfinanceos.app.feature.accounts.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.AccountWithBalance

/** 8.1 / 8.2 — active accounts with individual and aggregate balance, plus the empty state. */
@Composable
fun AccountListScreen(
    accountRepository: AccountRepository,
    onAccountClick: (String) -> Unit,
    onCreateAccountClick: () -> Unit,
) {
    val accounts by accountRepository.observeActive().collectAsState(initial = null)
    val aggregate by accountRepository.observeAggregateBalance().collectAsState(initial = Money.ZERO)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Personal Finance OS") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateAccountClick) {
                Icon(Icons.Filled.Add, contentDescription = "Criar conta")
            }
        },
    ) { padding ->
        val currentAccounts = accounts
        when {
            currentAccounts == null -> Unit
            currentAccounts.isEmpty() -> EmptyAccountsState(padding, onCreateAccountClick)
            else -> AccountList(padding, currentAccounts, aggregate, onAccountClick)
        }
    }
}

@Composable
private fun EmptyAccountsState(padding: PaddingValues, onCreateAccountClick: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Ainda não tem contas.")
            Text("Toque em + para criar a primeira.")
        }
    }
}

@Composable
private fun AccountList(
    padding: PaddingValues,
    accounts: List<AccountWithBalance>,
    aggregate: Money,
    onAccountClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("Saldo total") },
                    trailingContent = { Text(aggregate.format()) },
                )
            }
        }
        items(accounts, key = { it.account.id.value }) { accountWithBalance ->
            Card(Modifier.fillMaxWidth()) {
                ListItem(
                    modifier = Modifier.clickable { onAccountClick(accountWithBalance.account.id.value) },
                    headlineContent = { Text(accountWithBalance.account.name) },
                    supportingContent = { Text(accountWithBalance.account.type.name) },
                    trailingContent = { Text(accountWithBalance.confirmedBalance.format()) },
                )
            }
        }
    }
}
