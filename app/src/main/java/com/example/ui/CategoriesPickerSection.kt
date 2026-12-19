package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ObjectCategory
import com.example.model.UserPreferences
import com.example.service.PersianLabelDictionary
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CategoriesPickerSection(
    preferences: UserPreferences,
    onToggleCategory: (ObjectCategory) -> Unit,
    onEnableAllCategories: () -> Unit,
    onToggleIndividualLabel: (ObjectCategory, String) -> Unit,
    onSetCategoryIndividualLabels: (ObjectCategory, Boolean) -> Unit
) {
    var expandedCategory by remember { mutableStateOf<ObjectCategory?>(null) }

    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Category,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "دسته‌ها و اشیاء تکی (یک‌به‌یک)",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedButton(
                    onClick = onEnableAllCategories,
                    border = BorderStroke(1.dp, SafeGreen),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "فعال کردن تمام دسته‌ها و همه اشیاء تکی"
                        }
                        .testTag("btn_enable_all_categories")
                ) {
                    Text("همه فعال", color = SafeGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            // One-by-one category rows with expandable individual items inside each category
            ObjectCategory.entries.filter { it != ObjectCategory.CUSTOM }.forEach { category ->
                val catEnabled = category in preferences.enabledCategories
                val allItems = remember(category) {
                    PersianLabelDictionary.getDistinctLabelsByCategory(category)
                }
                val activeCount = if (catEnabled) {
                    allItems.count { it !in preferences.disabledIndividualLabels }
                } else {
                    0
                }
                val isExpanded = expandedCategory == category

                val catVisual = category.visual()
                Surface(
                    color = if (catEnabled) catVisual.containerColor.copy(alpha = 0.65f) else SurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (catEnabled) catVisual.accentColor else SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clickable {
                                        expandedCategory = if (isExpanded) null else category
                                    }
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Button
                                        stateDescription = if (isExpanded) "فهرست اشیاء تکی باز" else "فهرست اشیاء تکی بسته"
                                        contentDescription = "${category.titleFa}، $activeCount از ${allItems.size} مورد روشن. برای باز کردن ضربه بزنید"
                                    }
                                    .testTag("expand_cat_${category.id}")
                            ) {
                                Surface(
                                    color = catVisual.containerColor,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, catVisual.accentColor),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = catVisual.icon,
                                            contentDescription = null,
                                            tint = catVisual.accentColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.shortTitleFa,
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = if (catEnabled) "$activeCount از ${allItems.size} روشن"
                                        else "خاموش",
                                        color = if (catEnabled) catVisual.accentColor else TextSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = RadarCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Switch(
                                checked = catEnabled,
                                onCheckedChange = { onToggleCategory(category) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = SafeGreen
                                ),
                                modifier = Modifier
                                    .semantics {
                                        role = Role.Switch
                                        stateDescription = if (catEnabled) "فعال" else "غیرفعال"
                                        contentDescription = "فعال یا غیرفعال کردن کل دسته ${category.titleFa}"
                                    }
                                    .testTag("setting_cat_${category.id}")
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = SurfaceBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onSetCategoryIndividualLabels(category, true) },
                                        border = BorderStroke(1.dp, SafeGreen),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .semantics {
                                                contentDescription = "فعال کردن همه ${allItems.size} شیء در دسته ${category.titleFa}"
                                            }
                                    ) {
                                        Text("همه موارد فعال", color = SafeGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onSetCategoryIndividualLabels(category, false) },
                                        border = BorderStroke(1.dp, DangerRed),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .semantics {
                                                contentDescription = "غیرفعال کردن همه موارد تکی در دسته ${category.titleFa}"
                                            }
                                    ) {
                                        Text("همه غیرفعال", color = DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                allItems.forEach { labelFa ->
                                    val itemEnabled = catEnabled && (labelFa !in preferences.disabledIndividualLabels)
                                    Surface(
                                        color = SurfaceElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (itemEnabled) SafeGreen.copy(alpha = 0.45f) else SurfaceBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clickable { onToggleIndividualLabel(category, labelFa) }
                                            .semantics(mergeDescendants = true) {
                                                role = Role.Switch
                                                stateDescription = if (itemEnabled) "فعال" else "غیرفعال"
                                                contentDescription = "شیء $labelFa، از دسته ${category.titleFa}، وضعیت: ${if (itemEnabled) "فعال" else "غیرفعال"}"
                                            }
                                            .testTag("item_toggle_${category.id}_$labelFa")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = labelFa,
                                                color = if (itemEnabled) TextPrimary else TextSecondary,
                                                fontSize = 13.sp,
                                                fontWeight = if (itemEnabled) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Switch(
                                                checked = itemEnabled,
                                                onCheckedChange = null,
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.Black,
                                                    checkedTrackColor = SafeGreen
                                                ),
                                                modifier = Modifier.clearAndSetSemantics {}
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
