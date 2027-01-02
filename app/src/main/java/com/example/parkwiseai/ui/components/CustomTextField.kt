package com.example.parkwiseai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

@Composable
fun ParkWiseTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
    supportingText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    val focusBorder = if (colors.isDark) colors.accentLime else colors.primaryBlue

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) colors.error else colors.secondaryText
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = colors.mutedText,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            singleLine = singleLine,
            maxLines = maxLines,
            isError = isError,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = ParkWiseDimens.InputShape,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.secondaryBackground,
                unfocusedContainerColor = colors.secondaryBackground,
                focusedBorderColor = focusBorder,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.error,
                cursorColor = focusBorder,
                focusedTextColor = colors.primaryText,
                unfocusedTextColor = colors.primaryText
            )
        )
        if (!supportingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isError) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) colors.error else colors.mutedText
                )
            }
        }
    }
}

@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false
) = ParkWiseTextField(
    value = value,
    onValueChange = onValueChange,
    label = label,
    placeholder = placeholder,
    modifier = modifier,
    keyboardType = keyboardType,
    singleLine = singleLine,
    maxLines = maxLines,
    isError = isError
)

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "Enter password",
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null
) {
    val colors = ParkWiseTheme.colors
    val focusBorder = if (colors.isDark) colors.accentLime else colors.primaryBlue
    var visible by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) colors.error else colors.secondaryText
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = colors.mutedText,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            singleLine = true,
            isError = isError,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = colors.secondaryText
                    )
                }
            },
            shape = ParkWiseDimens.InputShape,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.secondaryBackground,
                unfocusedContainerColor = colors.secondaryBackground,
                focusedBorderColor = focusBorder,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.error,
                cursorColor = focusBorder,
                focusedTextColor = colors.primaryText,
                unfocusedTextColor = colors.primaryText
            )
        )
        if (!supportingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isError) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) colors.error else colors.mutedText
                )
            }
        }
    }
}
