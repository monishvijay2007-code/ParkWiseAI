package com.example.parkwiseai.ui.motion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.GeocodingResult
import com.example.parkwiseai.data.model.MapPlaceCategory
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.ui.theme.ParkWiseTheme

data class SearchCategoryOption(
    val category: MapPlaceCategory,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Module 4: Search Unroll Animation Interface.
 * - Expands smoothly on tap, transforms Search icon -> Back arrow, focuses input & opens keyboard.
 * - Reveals Search Categories (Parking, EV Charging, Petrol, Diesel, CNG, Vehicle Service, Saved Places),
 *   Recent Destinations, Saved Locations, and animated Geocoding Results.
 * - Collapses smoothly hiding keyboard while preserving map camera position.
 * - Strictly explicit submit to Nominatim (never sends keystroke autocomplete requests).
 */
@Composable
fun UnrollingSearchBar(
    query: String,
    expanded: Boolean,
    isSearching: Boolean,
    searchResults: List<GeocodingResult>,
    noResultsSubmitted: Boolean,
    recentSearches: List<String>,
    savedLocations: List<ParkingLocation>,
    onExpandedChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onSelectResult: (GeocodingResult) -> Unit,
    onSelectSavedLocation: (ParkingLocation) -> Unit,
    onSelectCategory: (MapPlaceCategory) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search places, EV chargers, fuel..."
) {
    val colors = ParkWiseTheme.colors
    val reducedMotion = rememberReducedMotion()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun collapse() {
        focusManager.clearFocus()
        keyboard?.hide()
        onExpandedChange(false)
    }

    BackHandler(enabled = expanded) {
        collapse()
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            try {
                focusRequester.requestFocus()
                keyboard?.show()
            } catch (_: Exception) {
            }
        }
    }

    val searchCategories = remember {
        listOf(
            SearchCategoryOption(MapPlaceCategory.PARKING, "Parking", Icons.Rounded.LocalParking, Color(0xFF22C55E)),
            SearchCategoryOption(MapPlaceCategory.EV_CHARGING, "EV Charging", Icons.Rounded.EvStation, Color(0xFFA855F7)),
            SearchCategoryOption(MapPlaceCategory.PETROL, "Petrol Stations", Icons.Rounded.LocalGasStation, Color(0xFFF97316)),
            SearchCategoryOption(MapPlaceCategory.DIESEL, "Diesel Stations", Icons.Rounded.LocalGasStation, Color(0xFFFB923C)),
            SearchCategoryOption(MapPlaceCategory.CNG, "CNG Stations", Icons.Rounded.PropaneTank, Color(0xFF06B6D4)),
            SearchCategoryOption(MapPlaceCategory.SERVICE, "Vehicle Service Centres", Icons.Rounded.Build, Color(0xFF94A3B8)),
            SearchCategoryOption(MapPlaceCategory.SAVED, "Saved Places", Icons.Rounded.Favorite, Color(0xFFEF4444))
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(ParkWiseMotion.gentleSpring(reducedMotion))
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.cardBackground.copy(alpha = 0.97f),
            border = BorderStroke(if (expanded) 1.5.dp else 1.dp, if (expanded) colors.primaryBlue else colors.border),
            shadowElevation = if (expanded) 12.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            if (!expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onExpandedChange(true) }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Open search", tint = colors.primaryBlue, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = query.ifBlank { placeholder },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (query.isBlank()) colors.secondaryText else colors.primaryText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = onClearSearch,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        IconButton(onClick = { collapse() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Collapse search", tint = colors.primaryText)
                        }
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accentLime)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            if (query.isNotEmpty()) {
                                IconButton(onClick = onClearSearch) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.secondaryText)
                                }
                            }
                            IconButton(
                                onClick = {
                                    keyboard?.hide()
                                    onSubmitSearch()
                                }
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Submit search", tint = colors.accentLimeOnSurface)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSubmitSearch()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText
                    )
                )
            }
        }

        // Unrolled Search Drawer (Categories, Recent, Saved, Animated Results)
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(ParkWiseMotion.BUTTON_MS)) + expandVertically(ParkWiseMotion.gentleSpring(reducedMotion)),
            exit = fadeOut(tween(ParkWiseMotion.MICRO_MS)) + shrinkVertically(ParkWiseMotion.buttonTween(reducedMotion))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 14.dp
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Search Categories Strip
                    Text("Browse Categories", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(searchCategories) { cat ->
                            OutlinedButton(
                                onClick = {
                                    collapse()
                                    onSelectCategory(cat.category)
                                },
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .heightIn(min = 44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(cat.icon, contentDescription = null, tint = cat.accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Search Results (when user has typed/submitted)
                    if (noResultsSubmitted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No places found for \"$query\". Try Phoenix Marketcity, Marina Beach, Anna Nagar, or Chennai Airport.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    } else if (searchResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Matching Places", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                            TextButton(
                                onClick = {
                                    keyboard?.hide()
                                    onSubmitSearch()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("Search OpenStreetMap", color = colors.accentLimeOnSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        searchResults.take(5).forEach { result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        collapse()
                                        onSelectResult(result)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Place, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(result.shortName, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(result.displayName, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(result.category, style = MaterialTheme.typography.labelSmall, color = colors.accentLimeOnSurface)
                            }
                        }
                    } else {
                        // Saved Locations + Recent Destinations when idle
                        if (savedLocations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Saved Locations", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(savedLocations.take(6)) { loc ->
                                    AssistChip(
                                        onClick = {
                                            collapse()
                                            onSelectSavedLocation(loc)
                                        },
                                        label = { Text(loc.name, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                        leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.error, modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (recentSearches.isNotEmpty()) "Recent Destinations" else "Quick Chennai Searches",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                            if (recentSearches.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearRecentSearches,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("Clear", color = colors.secondaryText, fontSize = 11.sp)
                                }
                            }
                        }
                        val recents = recentSearches.ifEmpty {
                            listOf("Phoenix Marketcity", "Marina Beach", "Chennai Central", "VR Chennai", "Anna Nagar", "Chennai Airport")
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recents.take(6)) { term ->
                                AssistChip(
                                    onClick = {
                                        onQueryChange(term)
                                        keyboard?.hide()
                                        onSubmitSearch()
                                    },
                                    label = { Text(term, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
