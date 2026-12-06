
package car.parts.chozuba

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AccountLoginScreen(
    onBack: () -> Unit,
    onLoginClick: (String, String) -> Unit,
    isLoading: Boolean,
    successMessage: String?,
    errorMessage: String?,
    alwaysShowTypedPassword: Boolean
)
{
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember(alwaysShowTypedPassword) { mutableStateOf(alwaysShowTypedPassword) }

    val background = Color(0xFF121212)
    val cardDark = Color(0xFF202127)
    val surfaceDark = Color(0xFF292B32)
    val orange = Color(0xFFFF8A00)
    val textPrimary = Color(0xFFF5F5F5)
    val textSecondary = Color(0xFFAAAAAA)

    val passwordFocusRequester = remember {
        FocusRequester()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            TextButton(onClick = onBack) {
                Text(
                    "◀ Back",
                    color = orange,
                    fontSize = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(45.dp))

        Text(
            "🚗",
            fontSize = 55.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "CAR PARTS",
            color = orange,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            "Account Login",
            color = textPrimary,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "Sign in to your account",
            color = textSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(36.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = cardDark
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(
                    "Enter your details",
                    color = textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    /*Text(
                        "Email Address",
                        color = textSecondary,
                        fontSize = 13.sp
                    )*/

                    OutlinedTextField(
                        value = email,
                        label = { Text("Email")},
                        trailingIcon = {
                            if (email.isNotBlank()){
                                TextButton(
                                    onClick = {
                                        passwordFocusRequester.requestFocus()
                                    }
                                ) {
                                    Text("➡", color = orange, fontSize = 22.sp)
                                }
                            }
                        },
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("example@gmail.com")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = orange,
                            unfocusedBorderColor = Color(0xFF444650),
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            cursorColor = orange,
                            focusedContainerColor = surfaceDark,
                            unfocusedContainerColor = surfaceDark
                        )
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    /*Text(
                        "Password",
                        color = textSecondary,
                        fontSize = 13.sp
                    )*/

                    OutlinedTextField(
                        value = password,
                        label = { Text("Password")},
                        onValueChange = { password = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(passwordFocusRequester),
                        placeholder = {
                            Text("Enter your password")
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    passwordVisible = !passwordVisible
                                }
                            ) {
                                Text(
                                    if (passwordVisible) "HIDE" else "SHOW",
                                    color = orange,
                                    fontSize = 11.sp
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = orange,
                            unfocusedBorderColor = Color(0xFF444650),
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            cursorColor = orange,
                            focusedContainerColor = surfaceDark,
                            unfocusedContainerColor = surfaceDark
                        )
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFF7777),
                        fontSize = 13.sp
                    )
                }

                if (successMessage != null) {
                    Text(
                        text = successMessage,
                        color = Color(0xFF65D69A),
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        onLoginClick(email.trim(), password)
                    },
                    enabled = email.isNotBlank() &&
                            password.isNotBlank() &&
                            !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = orange,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF555555),
                        disabledContentColor = Color(0xFFAAAAAA)
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Sign In",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ){
                    Button(
                        onClick = {
                            /* dummy */
                        }, enabled = false
                    ) {
                        Text("Reset password")
                    }
                    Button(
                        onClick = {
                            /* dummy */
                        }, enabled = false
                    ) {
                        Text("Sign up")
                    }
                }
            }
        }
    }
}
