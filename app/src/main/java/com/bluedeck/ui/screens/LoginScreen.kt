package com.bluedeck.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.material.icons.automirrored.filled.Login
import com.bluedeck.ui.components.ActionButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.bluedeck.data.api.Region
import com.bluedeck.data.auth.OtpDeliveryMethod
import com.bluedeck.ui.components.credentialAutofill
import com.bluedeck.ui.theme.*
import com.bluedeck.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onLoginSuccess: () -> Unit
) {
    val uiState by authViewModel.loginUiState.collectAsStateWithLifecycle()
    val biometricLoginAvailable by authViewModel.biometricLoginAvailable.collectAsStateWithLifecycle()
    val selectedRegionName by authViewModel.region.collectAsStateWithLifecycle()
    val otpPending by authViewModel.otpPending.collectAsStateWithLifecycle()
    val otpPendingUsername by authViewModel.otpPendingUsername.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val autofillManager = LocalAutofillManager.current
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val scrollState = rememberScrollState()
    val bringOtpIntoView = remember { BringIntoViewRequester() }
    val otpFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var servicePin by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var rememberDevice by remember { mutableStateOf(true) }
    var passwordVisible by remember { mutableStateOf(false) }
    var saveForBiometrics by remember { mutableStateOf(true) }
    var stayLoggedIn30Days by remember { mutableStateOf(true) }
    var biometricPromptLaunched by remember { mutableStateOf(false) }
    var regionMenuExpanded by remember { mutableStateOf(false) }
    var showOptions by remember { mutableStateOf(false) }
    val selectedRegion = remember(selectedRegionName) {
        runCatching { Region.valueOf(selectedRegionName) }.getOrDefault(Region.US_HYUNDAI)
    }
    val otpRequired = uiState.otpChallenge != null

    LaunchedEffect(otpPending) {
        if (otpPending) authViewModel.resumePendingOtp()
    }

    LaunchedEffect(otpPendingUsername) {
        if (!otpPendingUsername.isNullOrBlank()) {
            username = otpPendingUsername.orEmpty()
        }
    }

    LaunchedEffect(uiState.otpChallenge) {
        uiState.otpChallenge?.rememberDeviceDefault?.let { rememberDevice = it }
        if (uiState.otpChallenge != null) {
            delay(150)
            bringOtpIntoView.bringIntoView()
        }
    }

    fun submitLogin() {
        if (otpRequired) {
            authViewModel.submitOtp(otpCode, rememberDevice)
        } else {
            authViewModel.login(username, password, servicePin, saveForBiometrics, stayLoggedIn30Days)
        }
    }

    fun launchBiometricLogin() {
        val fragmentActivity = activity
        if (fragmentActivity == null) {
            authViewModel.clearError()
            return
        }
        launchBlueDeckBiometricPrompt(
            activity = fragmentActivity,
            title = "Sign in to BlueDeck",
            subtitle = "Use fingerprint or face unlock to unlock your saved Hyundai login",
            onAuthenticated = { authViewModel.loginWithSavedCredentials() },
            onError = { message ->
                android.util.Log.d("BlueDeck", "Biometric login error: $message")
            }
        )
    }

    LaunchedEffect(uiState.success) {
        if (uiState.success) {
            // Offer to save/update credentials in the system password manager.
            autofillManager?.commit()
            onLoginSuccess()
        }
    }

    LaunchedEffect(biometricLoginAvailable) {
        if (biometricLoginAvailable && !biometricPromptLaunched) {
            biometricPromptLaunched = true
            launchBiometricLogin()
        }
    }

    val canSubmit = !uiState.isLoading &&
        username.isNotBlank() &&
        password.isNotBlank() &&
        (!otpRequired || otpCode.isNotBlank())

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .imePadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        ActionButton(
                            label = if (otpRequired) "Verify code" else "Sign in",
                            icon = if (otpRequired) Icons.Filled.Pin else Icons.AutoMirrored.Filled.Login,
                            primary = true,
                            enabled = canSubmit,
                            loading = uiState.isLoading
                        ) { submitLogin() }
                        if (!otpRequired) {
                            TextButton(
                                onClick = { authViewModel.enterDemoMode() },
                                enabled = !uiState.isLoading,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 4.dp)
                            ) {
                                Icon(Icons.Filled.PlayCircleOutline, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Try demo mode", style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(
                                text = "Unofficial app. Not affiliated with Hyundai or Kia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                            )
                        }
                    }
                }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text(
                text = if (otpRequired) "Verify it's you" else "Sign in",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(if (otpRequired) 20.dp else 28.dp))

            ExposedDropdownMenuBox(
                expanded = regionMenuExpanded,
                onExpandedChange = { regionMenuExpanded = !regionMenuExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                LoginField(
                    value = selectedRegion.label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Region and brand") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionMenuExpanded) },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                )

                ExposedDropdownMenu(
                    expanded = regionMenuExpanded,
                    onDismissRequest = { regionMenuExpanded = false }
                ) {
                    Text(
                        text = "Choose this before signing in. Different regions use different Hyundai/Kia services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 280.dp)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Region.entries.filter { it != Region.AU }.forEach { region ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = region.label,
                                    maxLines = 2,
                                    overflow = TextOverflow.Visible,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                authViewModel.setRegion(region)
                                otpCode = ""
                                regionMenuExpanded = false
                            },
                            modifier = Modifier.heightIn(min = 64.dp),
                            leadingIcon = {
                                if (region == selectedRegion) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            LoginField(
                value = username,
                onValueChange = { username = it; authViewModel.clearError() },
                label = { Text("Bluelink / UVO email") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .credentialAutofill(ContentType.Username + ContentType.EmailAddress),
            )

            Spacer(Modifier.height(4.dp))

            LoginField(
                value = password,
                onValueChange = { password = it; authViewModel.clearError() },
                label = { Text("Password") },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (otpRequired) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (otpRequired) {
                            focusManager.moveFocus(FocusDirection.Down)
                        } else {
                            focusManager.clearFocus()
                            submitLogin()
                        }
                    }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .credentialAutofill(ContentType.Password),
            )

            Spacer(Modifier.height(4.dp))

            LoginField(
                value = servicePin,
                onValueChange = { value ->
                    servicePin = value.filter { it.isDigit() }.take(4)
                    authViewModel.clearError()
                },
                label = { Text("Bluelink PIN") },
                supportingText = "Required for unlock, remote start, horn, and lights.",
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = if (otpRequired) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (otpRequired) {
                            focusManager.moveFocus(FocusDirection.Down)
                        } else {
                            focusManager.clearFocus()
                            submitLogin()
                        }
                    }
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (otpRequired) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(16.dp))
                    uiState.otpChallenge?.message?.let { message ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    uiState.otpChallenge?.let { challenge ->
                        if (challenge.availableMethods.size > 1) {
                            Text(
                                text = "Verification method",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                challenge.availableMethods.forEach { method ->
                                    FilterChip(
                                        selected = challenge.selectedMethod == method,
                                        onClick = { authViewModel.selectOtpMethod(method) },
                                        label = { Text(method.label()) },
                                        enabled = !uiState.isLoading
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    LoginField(
                        value = otpCode,
                        onValueChange = { value ->
                            otpCode = value.filter { it.isDigit() }.take(8)
                            authViewModel.clearError()
                        },
                        label = { Text("Verification code") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                submitLogin()
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(bringOtpIntoView)
                            .focusRequester(otpFocusRequester)
                            .credentialAutofill(ContentType.SmsOtpCode)
                            .onFocusEvent { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch { bringOtpIntoView.bringIntoView() }
                                }
                            },
                    )
                    Text(
                        text = uiState.otpChallenge?.destinationLabel?.let { "Code sent to $it" }
                            ?: "Enter the verification code sent to your email or phone.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                    TextButton(
                        onClick = { authViewModel.resendOtp() },
                        enabled = !uiState.isLoading && uiState.resendCooldownSeconds == 0,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            if (uiState.resendCooldownSeconds > 0) {
                                "Resend in ${uiState.resendCooldownSeconds}s"
                            } else {
                                "Resend code"
                            }
                        )
                    }
                    if (uiState.otpChallenge?.supportsTrustDevice == true) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .toggleable(value = rememberDevice, role = Role.Checkbox, onValueChange = { rememberDevice = it }),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = rememberDevice,
                                onCheckedChange = null,
                                colors = loginCheckboxColors()
                            )
                            Text(
                                text = "Trust this device for 90 days",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.error != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                uiState.error?.let { error ->
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Assertive }
                    ) {
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = error,
                            color = ErrorRed,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (!otpRequired) {
                Spacer(Modifier.height(20.dp))

                val optionsSummary = listOfNotNull(
                    if (stayLoggedIn30Days) "Stay signed in 30 days" else null,
                    if (saveForBiometrics) "Biometric sign-in" else null
                ).ifEmpty { listOf("Off") }.joinToString(" · ")
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .clickable(role = Role.Button) { showOptions = true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Sign-in options", style = MaterialTheme.typography.bodyLarge)
                        Text(optionsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Sign in with your existing Bluelink or Kia Connect account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )

                AnimatedVisibility(visible = biometricLoginAvailable) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        ActionButton(
                            label = "Sign in with biometrics",
                            icon = Icons.Filled.Fingerprint,
                            primary = false,
                            enabled = !uiState.isLoading
                        ) { launchBiometricLogin() }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime))
        }
        }
    }

    if (showOptions) {
        SignInOptionsSheet(
            stayLoggedIn = stayLoggedIn30Days,
            onStayLoggedIn = { stayLoggedIn30Days = it },
            saveBiometrics = saveForBiometrics,
            onSaveBiometrics = { saveForBiometrics = it },
            onDismiss = { showOptions = false }
        )
    }
}


@Composable
private fun neutralSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.background,
    checkedTrackColor = MaterialTheme.colorScheme.onSurface,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
    uncheckedTrackColor = Color.Transparent,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignInOptionsSheet(
    stayLoggedIn: Boolean,
    onStayLoggedIn: (Boolean) -> Unit,
    saveBiometrics: Boolean,
    onSaveBiometrics: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Sign-in options", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .toggleable(value = stayLoggedIn, role = Role.Switch, onValueChange = onStayLoggedIn),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Stay logged in for 30 days", style = MaterialTheme.typography.bodyLarge)
                    Text("Keep the app session open and refresh tokens when needed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(16.dp))
                Switch(checked = stayLoggedIn, onCheckedChange = null, colors = neutralSwitchColors())
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .toggleable(value = saveBiometrics, role = Role.Switch, onValueChange = onSaveBiometrics),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Save login for biometric sign-in", style = MaterialTheme.typography.bodyLarge)
                    Text("Stored locally with Android Keystore encryption.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(16.dp))
                Switch(checked = saveBiometrics, onCheckedChange = null, colors = neutralSwitchColors())
            }
            Spacer(Modifier.height(16.dp))
            ActionButton(label = "Done", icon = null, primary = true) { onDismiss() }
        }
    }
}

/** Underline field with no start/end inset, so labels and values sit flush with the screen margin. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = loginFieldColors()
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 56.dp),
        readOnly = readOnly,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.onSurface),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interaction,
        singleLine = singleLine,
        maxLines = maxLines,
        decorationBox = { inner ->
            TextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = inner,
                enabled = true,
                singleLine = singleLine,
                visualTransformation = visualTransformation,
                interactionSource = interaction,
                label = label,
                trailingIcon = trailingIcon,
                supportingText = if (focused && supportingText != null) { { Text(supportingText) } } else null,
                colors = colors,
                contentPadding = TextFieldDefaults.contentPaddingWithLabel(start = 0.dp, end = 0.dp)
            )
        }
    )
}

@Composable
private fun loginCheckboxColors() = CheckboxDefaults.colors(
    checkedColor = MaterialTheme.colorScheme.primary,
    uncheckedColor = MaterialTheme.colorScheme.outline,
    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
    disabledCheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledUncheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
)

@Composable
private fun loginFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = MaterialTheme.colorScheme.onSurface,
    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.onSurface,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.onSurface
)

private fun launchBlueDeckBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onAuthenticated: () -> Unit,
    onError: (String) -> Unit
) {
    val biometricManager = BiometricManager.from(activity)
    val canAuthenticate = biometricManager.canAuthenticate(BIOMETRIC_STRONG)
    if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
        val message = when (canAuthenticate) {
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "This device does not have biometric hardware."
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Biometric hardware is currently unavailable."
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "No fingerprint or face unlock is enrolled on this device."
            else -> "Biometric login is not available."
        }
        onError(message)
        return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onAuthenticated()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Fingerprint not recognized. Try again.")
            }
        }
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(BIOMETRIC_STRONG)
        .setNegativeButtonText("Use password")
        .build()

    prompt.authenticate(promptInfo)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.findFragmentActivity(): FragmentActivity? = findActivity() as? FragmentActivity
