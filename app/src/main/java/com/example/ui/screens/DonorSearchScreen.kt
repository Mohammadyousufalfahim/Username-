package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ALL_BLOOD_GROUPS
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BangladeshLocations
import com.example.data.DeviceAndImageUtils
import com.example.data.UserProfile
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.DonorAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SelectionDropdown
import com.example.ui.components.VerifiedBlueTick
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EligibleGreen
import com.example.ui.theme.EligibleGreenContainer
import com.example.ui.theme.VerifiedBlue
import com.example.viewmodel.MainViewModel

@Composable
fun DonorSearchScreen(
    viewModel: MainViewModel,
    strings: AppStrings,
    language: AppLanguage,
    blueTickDays: Int,
    nowMs: Long,
    onDonorClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filter by viewModel.donorFilter.collectAsStateWithLifecycle()
    val donors by viewModel.filteredDonors.collectAsStateWithLifecycle()

    val districts = BangladeshLocations.districtsFor(filter.division)
    val upazilas = BangladeshLocations.upazilasFor(filter.division, filter.district)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.searchDonorsTitle, style = MaterialTheme.typography.titleLarge)
                            Text(
                                strings.searchDonorsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { viewModel.resetDonorFilter() },
                            modifier = Modifier.testTag("reset_filters_button"),
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.resetFilters, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Name / area search input
                    OutlinedTextField(
                        value = filter.query,
                        onValueChange = { q -> viewModel.updateDonorFilter { it.copy(query = q) } },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text(strings.searchByNameHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("donor_search_input"),
                    )

                    // 8 Blood Group chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = filter.bloodGroup == null,
                                onClick = { viewModel.updateDonorFilter { it.copy(bloodGroup = null) } },
                                label = { Text(strings.allGroups) },
                            )
                        }
                        items(ALL_BLOOD_GROUPS) { bg ->
                            val selected = filter.bloodGroup == bg
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.updateDonorFilter {
                                        it.copy(bloodGroup = if (selected) null else bg)
                                    }
                                },
                                label = {
                                    Text(
                                        text = bg,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonPrimary,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier.testTag("blood_chip_$bg"),
                            )
                        }
                    }

                    // Cascading Division -> District -> Upazila filters
                    SelectionDropdown(
                        label = strings.division,
                        selectedText = filter.division?.let {
                            BangladeshLocations.displayDivision(it, language)
                        } ?: strings.allDivisions,
                        options = listOf(null to strings.allDivisions) + BangladeshLocations.divisions.map {
                            it.en to if (language == AppLanguage.BN) it.bn else it.en
                        },
                        onSelect = { newDiv ->
                            viewModel.updateDonorFilter {
                                it.copy(division = newDiv, district = null, upazila = null)
                            }
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SelectionDropdown(
                            label = strings.district,
                            selectedText = filter.district?.let {
                                BangladeshLocations.displayDistrict(filter.division, it, language)
                            } ?: strings.allDistricts,
                            options = listOf(null to strings.allDistricts) + districts.map {
                                it.en to if (language == AppLanguage.BN) it.bn else it.en
                            },
                            enabled = !filter.division.isNullOrBlank(),
                            onSelect = { newDist ->
                                viewModel.updateDonorFilter {
                                    it.copy(district = newDist, upazila = null)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SelectionDropdown(
                            label = strings.upazila,
                            selectedText = filter.upazila?.let {
                                BangladeshLocations.displayUpazila(filter.district, it, language)
                            } ?: strings.allUpazilas,
                            options = listOf(null to strings.allUpazilas) + upazilas.map {
                                it.en to if (language == AppLanguage.BN) it.bn else it.en
                            },
                            enabled = !filter.district.isNullOrBlank(),
                            onSelect = { newUpz ->
                                viewModel.updateDonorFilter { it.copy(upazila = newUpz) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Quick filter toggles
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filter.eligibleOnly,
                            onClick = { viewModel.updateDonorFilter { it.copy(eligibleOnly = !it.eligibleOnly) } },
                            leadingIcon = {
                                Icon(Icons.Filled.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(strings.eligibleOnly, style = MaterialTheme.typography.labelSmall) },
                        )
                        FilterChip(
                            selected = filter.blueTickOnly,
                            onClick = { viewModel.updateDonorFilter { it.copy(blueTickOnly = !it.blueTickOnly) } },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = if (filter.blueTickOnly) Color.White else VerifiedBlue,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(strings.blueTickOnly, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VerifiedBlue,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }
        }

        // Result count banner
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Icon(
                    Icons.Filled.Bloodtype,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${DeviceAndImageUtils.localizeDigits(donors.size.toString(), language)} ${strings.donorsFound}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (donors.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.Search,
                    title = strings.noDonorsFound,
                    subtitle = strings.searchDonorsSubtitle,
                )
            }
        } else {
            items(donors, key = { it.id.ifBlank { it.userId } }) { donor ->
                DonorSearchCard(
                    donor = donor,
                    blueTickDays = blueTickDays,
                    nowMs = nowMs,
                    strings = strings,
                    language = language,
                    onClick = { onDonorClick(donor.userId.ifBlank { donor.id }) },
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun DonorSearchCard(
    donor: UserProfile,
    blueTickDays: Int,
    nowMs: Long,
    strings: AppStrings,
    language: AppLanguage,
    onClick: () -> Unit,
) {
    val blueActive = DeviceAndImageUtils.isBlueTickActive(donor.lastDonationEpochMs, blueTickDays, nowMs)
    val eligible = DeviceAndImageUtils.isEligibleToDonate(donor.lastDonationEpochMs, nowMs)
    val liveElapsed = DeviceAndImageUtils.formatLiveElapsed(donor.lastDonationEpochMs, strings, language, nowMs)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("donor_card_${donor.userId}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DonorAvatar(photoBase64 = donor.profilePhotoBase64, name = donor.fullName, size = 54.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = donor.fullName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (blueActive) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBlueTick(strings.verifiedDonor, size = 16.dp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${BangladeshLocations.displayUpazila(donor.district, donor.upazila, language)}, " +
                            "${BangladeshLocations.displayDistrict(donor.division, donor.district, language)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${DeviceAndImageUtils.localizeDigits(donor.donationCount.toString(), language)} ${strings.timesWord} • $liveElapsed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (eligible) {
                    Surface(
                        color = EligibleGreenContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = strings.eligibleNow,
                            style = MaterialTheme.typography.labelSmall,
                            color = EligibleGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            BloodGroupBadge(bloodGroup = donor.bloodGroup)
        }
    }
}
