package com.fooddelivery.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fooddelivery.ui.theme.Linen
import com.fooddelivery.ui.theme.Wine

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            viewModel.resetState()
            onLoginSuccess()
        }
    }
    AuthPage(
        title = "Вход",
        button = "Войти",
        action = viewModel::login,
        link = "Создать аккаунт",
        onLink = onNavigateToRegister,
        state = uiState
    ) {
        AuthField(viewModel.email, { viewModel.email = it }, "Email", KeyboardType.Email)
        AuthField(viewModel.password, { viewModel.password = it }, "Пароль", KeyboardType.Password)
    }
}

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            viewModel.resetState()
            onRegisterSuccess()
        }
    }
    AuthPage(
        title = "Регистрация",
        button = "Зарегистрироваться",
        action = viewModel::register,
        link = "Уже есть аккаунт",
        onLink = onNavigateToLogin,
        state = uiState
    ) {
        AuthField(viewModel.name, { viewModel.name = it }, "Имя")
        AuthField(viewModel.email, { viewModel.email = it }, "Email", KeyboardType.Email)
        AuthField(viewModel.password, { viewModel.password = it }, "Пароль", KeyboardType.Password)
        AuthField(viewModel.confirmPassword, { viewModel.confirmPassword = it }, "Повторите пароль", KeyboardType.Password)
    }
}

@Composable
private fun AuthPage(
    title: String,
    button: String,
    action: () -> Unit,
    link: String,
    onLink: () -> Unit,
    state: AuthUiState,
    fields: @Composable () -> Unit
) {
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Wine)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val compact = maxWidth < 345.dp
                Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(RestaurantName, color = Linen,
                            style = if (compact) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge)
                        Text("Славянская кухня", color = Linen, style = MaterialTheme.typography.labelLarge)
                    }
                    PlateIllustration(Modifier.size(if (compact) 76.dp else 102.dp), ornate = true)
                }
            }
            Embroidery(Modifier.fillMaxWidth().height(25.dp))
            Spacer(Modifier.height(10.dp))
        }
        Surface(shape = RoundedCornerShape(23.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 2.dp))
                fields()
                (state as? AuthUiState.Error)?.let {
                    Text(it.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                FullAction(button, action, loading = state == AuthUiState.Loading)
                TextButton(onClick = onLink, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(link) }
            }
        }
    }
}

@Composable
private fun AuthField(value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value, onChange, modifier = Modifier.fillMaxWidth(), label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (keyboard == KeyboardType.Password) PasswordVisualTransformation()
            else VisualTransformation.None,
        singleLine = true, shape = RoundedCornerShape(12.dp)
    )
}
