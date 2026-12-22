package com.example.ui.prayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.core.prayer.City
import com.example.core.prayer.PrayerCities
import com.example.ui.components.GlassButton
import com.example.ui.components.HisaabSheet
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun CityPicker(
    currentCityKey: String?,
    onCitySelected: (City) -> Unit,
    onManualCoordsSelected: (lat: Double, lng: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    var query by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var coordError by remember { mutableStateOf<String?>(null) }

    val filteredCities = remember(query) {
        if (query.isBlank()) PrayerCities.all
        else {
            val q = query.trim().lowercase()
            PrayerCities.all.filter {
                it.en.lowercase().contains(q) || it.region.lowercase().contains(q)
            }
        }
    }

    val latVal = latText.toDoubleOrNull()
    val lngVal = lngText.toDoubleOrNull()

    HisaabSheet(
        title = stringResource(R.string.city_picker_title),
        onDismiss = onDismiss
    ) {
        Text(
            text = stringResource(R.string.city_distance_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )

        if (!showManual) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.city_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            TextButton(
                onClick = {
                    coordError = null
                    showManual = true
                },
                colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = Sizes.minTouch)
            ) {
                Text(stringResource(R.string.manual_coords_btn))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                filteredCities.forEach { city ->
                    val isSelected = city.key == currentCityKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .clickable { onCitySelected(city) }
                            .padding(vertical = Space.s, horizontal = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = city.en,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) colors.primary else colors.ink
                            )
                            Text(
                                text = city.region,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = colors.primary
                            )
                        }
                    }
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.35f))
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = {
                        latText = it
                        coordError = null
                    },
                    label = { Text(stringResource(R.string.latitude_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = coordError != null && (latVal == null || latVal !in -90.0..90.0),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = lngText,
                    onValueChange = {
                        lngText = it
                        coordError = null
                    },
                    label = { Text(stringResource(R.string.longitude_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = coordError != null && (lngVal == null || lngVal !in -180.0..180.0),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                InlineErrorText(error = coordError)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showManual = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.inkSecondary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                    ) {
                        Text("Back to city list")
                    }

                    GlassButton(
                        onClick = {
                            val lat = latVal
                            val lng = lngVal
                            if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                                onManualCoordsSelected(lat, lng)
                            } else {
                                coordError = "Enter valid latitude (-90..90) and longitude (-180..180)"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.save_coords_btn))
                    }
                }
            }
        }
    }
}

