package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.ObjectCategory

/**
 * High-contrast, color-coded visual symbols for each category so children,
 * non-readers, elderly, and low-vision users can recognize items by shape & color.
 */
data class CategoryVisual(
    val icon: ImageVector,
    val accentColor: Color,
    val containerColor: Color
)

fun ObjectCategory.visual(): CategoryVisual = when (this) {
    ObjectCategory.PEOPLE -> CategoryVisual(
        icon = Icons.Rounded.Person,
        accentColor = Color(0xFF34D399),
        containerColor = Color(0xFF064E3B)
    )
    ObjectCategory.VEHICLES_STREET -> CategoryVisual(
        icon = Icons.Rounded.DirectionsCar,
        accentColor = Color(0xFFFBBF24),
        containerColor = Color(0xFF451A03)
    )
    ObjectCategory.FURNITURE_HOME -> CategoryVisual(
        icon = Icons.Rounded.Chair,
        accentColor = Color(0xFF38BDF8),
        containerColor = Color(0xFF0C4A6E)
    )
    ObjectCategory.DAILY_PERSONAL -> CategoryVisual(
        icon = Icons.Rounded.Backpack,
        accentColor = Color(0xFFFB923C),
        containerColor = Color(0xFF431407)
    )
    ObjectCategory.FOOD_KITCHEN -> CategoryVisual(
        icon = Icons.Rounded.Restaurant,
        accentColor = Color(0xFFFB7185),
        containerColor = Color(0xFF4C0519)
    )
    ObjectCategory.ANIMALS_PLANTS -> CategoryVisual(
        icon = Icons.Rounded.Pets,
        accentColor = Color(0xFF4ADE80),
        containerColor = Color(0xFF14532D)
    )
    ObjectCategory.BUILDINGS_PLACES -> CategoryVisual(
        icon = Icons.Rounded.Apartment,
        accentColor = Color(0xFF818CF8),
        containerColor = Color(0xFF1E1B4B)
    )
    ObjectCategory.CUSTOM -> CategoryVisual(
        icon = Icons.Rounded.AutoAwesome,
        accentColor = Color(0xFFF472B6),
        containerColor = Color(0xFF500724)
    )
}
