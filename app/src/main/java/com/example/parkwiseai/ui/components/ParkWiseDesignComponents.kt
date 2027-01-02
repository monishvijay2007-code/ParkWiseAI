package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.navigation.DriverBottomNavigationBar
import com.example.parkwiseai.ui.theme.ParkWiseElevation
import com.example.parkwiseai.ui.theme.ParkWiseShapes
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Principle 5 ("Button on One Line") & Principle 12 ("No Side Scroll"):
 * Places paired buttons side-by-side at equal height when horizontal space permits,
 * and stacks them vertically on compact phones (< 340dp) or enlarged accessibility fonts (>= 1.25x)
 * so text never wraps vertically or clips.
 */
@Composable
fun AdaptiveButtonRow(
    primary: @Composable (Modifier) -> Unit,
    secondary: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    primaryWeight: Float = 1f,
    secondaryWeight: Float = 1f,
    primaryFirstWhenStacked: Boolean = true
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val stackVertically = maxWidth < 340.dp || fontScale >= 1.25f
        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (primaryFirstWhenStacked) {
                    primary(Modifier.fillMaxWidth())
                    secondary(Modifier.fillMaxWidth())
                } else {
                    secondary(Modifier.fillMaxWidth())
                    primary(Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                secondary(Modifier.weight(secondaryWeight))
                primary(Modifier.weight(primaryWeight))
            }
        }
    }
}

/**
 * Principle 17 ("Hang the Quotes"):
 * Places opening curly quotation marks visually outside the aligned body text margin
 * so quoted prose aligns cleanly with surrounding content. Keeps decorative quote glyph
 * separate from selectable/spoken text to prevent clipping and preserve accessibility.
 */
@Composable
fun HangingQuoteText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = ParkWiseTheme.colors.primaryText,
    quoteColor: Color = ParkWiseTheme.colors.accentLimeOnSurface
) {
    val clean = text.trim()
        .removePrefix("\"").removeSuffix("\"")
        .removePrefix("“").removeSuffix("”")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = clean
            },
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "“",
            color = quoteColor,
            fontSize = (style.fontSize.value + 6f).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = style.lineHeight,
            modifier = Modifier
                .width(14.dp)
                .offset(y = (-2).dp)
        )
        Text(
            text = "$clean”",
            style = style,
            color = color,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Standardized V5.0 Bottom Sheet wrapper with 28dp rounded top corners, 1dp #2D3B50 outline,
 * cool blue-grey surface, and safe navigation bar inset handling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkWiseBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ParkWiseTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText,
        shape = ParkWiseShapes.Sheet,
        tonalElevation = ParkWiseElevation.Dialog,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.border) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            content = content
        )
    }
}

// Section 19 Standardized Central Component Aliases
@Composable
fun ParkWiseStatusBadge(status: String, modifier: Modifier = Modifier) =
    StatusBadge(status = status, modifier = modifier)

@Composable
fun ParkWiseLoadingState(
    message: String = "Getting things ready...",
    modifier: Modifier = Modifier
) = LoadingIndicator(message = message, modifier = modifier)

@Composable
fun ParkWiseErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) = ErrorMessage(message = message, modifier = modifier, onRetry = onRetry)

@Composable
fun ParkWiseEmptyState(
    title: String,
    description: String,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) = EmptyState(
    title = title,
    description = description,
    icon = icon,
    actionLabel = actionLabel,
    onAction = onAction,
    modifier = modifier
)

@Composable
fun ParkWiseBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onHomeReselected: () -> Unit = {}
) = DriverBottomNavigationBar(
    currentRoute = currentRoute,
    onNavigate = onNavigate,
    onHomeReselected = onHomeReselected
)

/**
 * Helper outline surface for chips/banners enforcing V5.0 1dp #2D3B50 border standard.
 */
@Composable
fun OutlinedSurfaceCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ParkWiseTheme.colors.border,
    backgroundColor: Color = ParkWiseTheme.colors.cardBackground,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}
