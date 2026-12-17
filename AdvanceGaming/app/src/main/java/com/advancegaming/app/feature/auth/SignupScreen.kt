package com.advancegaming.app.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.Spacing

@Composable
fun SignupScreen(
    onSignedUp: () -> Unit,
    onBackToLogin: () -> Unit,
    onOpenLegal: (String) -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var joiningCode by remember { mutableStateOf("") }
    var country by remember { mutableStateOf<Country?>(null) }
    var terms by remember { mutableStateOf(false) }

    LaunchedEffect(state.success) { if (state.success) onSignedUp() }

    Scaffold { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Spacer(Modifier.height(Spacing.md))
            Image(
                painter = painterResource(R.drawable.logo_advance_light),
                contentDescription = stringResource(R.string.logo_cd),
                modifier = Modifier.size(56.dp),
            )
            Text(stringResource(R.string.signup_title), style = MaterialTheme.typography.headlineMedium)
            AgTextField(name, { name = it }, stringResource(R.string.full_name), leadingIcon = Icons.Filled.Person)
            AgTextField(email, { email = it }, stringResource(R.string.email), keyboardType = KeyboardType.Email, leadingIcon = Icons.Filled.Email)
            AgTextField(password, { password = it }, stringResource(R.string.password), isPassword = true, leadingIcon = Icons.Filled.Lock)
            AgTextField(confirm, { confirm = it }, stringResource(R.string.confirm_password), isPassword = true, leadingIcon = Icons.Filled.Lock)
            AgTextField(
                value = joiningCode,
                onValueChange = { joiningCode = it.uppercase() },
                label = stringResource(R.string.joining_code),
                leadingIcon = Icons.Filled.CardGiftcard,
            )
            Text(
                stringResource(R.string.joining_code_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.country), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Country.entries.forEach { c ->
                    FilterChip(selected = country == c, onClick = { country = c }, label = { Text(stringResource(c.label)) })
                }
            }
            AcceptTermsRow(
                checked = terms,
                onCheckedChange = { terms = it },
                onOpenLegal = onOpenLegal,
            )
            AuthMessage(state.error, state.message)
            AgPrimaryButton(stringResource(R.string.create_account), state.isLoading) {
                viewModel.signUp(name, email, password, confirm, country, joiningCode, terms)
            }
            TextButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.lg)) {
                Text(stringResource(R.string.have_account))
            }
        }
    }
}
