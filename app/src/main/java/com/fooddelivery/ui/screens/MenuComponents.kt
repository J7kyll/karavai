package com.fooddelivery.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fooddelivery.data.model.FoodDto
import com.fooddelivery.ui.theme.Linen
import com.fooddelivery.ui.theme.Stitch
import com.fooddelivery.ui.theme.Wine
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val RestaurantName = "Каравай"

internal fun formatPrice(value: Double): String = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru"))
    .apply { maximumFractionDigits = 2 }
    .format(value) + " ₽"

internal fun FoodDto.portion(): String =
    if (category?.name == "Напитки") "$weightGrams мл" else "$weightGrams г"

@Composable
internal fun BrandMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        drawCircle(Wine, radius)
        drawCircle(Stitch, radius * .79f, style = Stroke(radius * .032f))
        rosette(center, radius * .66f, Linen)
    }
}

@Composable
internal fun Embroidery(modifier: Modifier = Modifier, color: Color = Stitch) {
    Canvas(modifier) {
        val step = size.height * 1.45f
        if (step == 0f) return@Canvas
        drawLine(color.copy(alpha = .5f), Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()))
        drawLine(color.copy(alpha = .5f), Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()))
        val count = (size.width / step).toInt()
        repeat(count) { index ->
            val x = size.width / 2f + (index - (count - 1) / 2f) * step
            rosette(Offset(x, center.y), size.height * .33f, color, 4)
            drawCircle(color.copy(alpha = .55f), size.height * .042f, Offset(x + step / 2f, center.y))
        }
    }
}

@Composable
internal fun PlateIllustration(modifier: Modifier = Modifier, color: Color = Stitch, ornate: Boolean = false) {
    Canvas(modifier) {
        val radius = size.minDimension * .39f
        listOf(.98f, .89f, .65f).forEach { ring ->
            drawCircle(color.copy(alpha = if (ring == .98f) .75f else .42f), radius * ring, style = Stroke(1.dp.toPx()))
        }
        val count = if (ornate) 20 else 12
        repeat(count) { index ->
            val angle = index * 2 * PI / count
            val position = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (radius * .77f)
            rosette(position, radius * .079f, color.copy(alpha = .75f), 4)
        }
        rosette(center, radius * if (ornate) .50f else .43f, color)
    }
}

private fun DrawScope.rosette(origin: Offset, radius: Float, color: Color, petals: Int = 8) {
    repeat(petals) { index ->
        val angle = index * 2 * PI / petals
        val axis = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        val perpendicular = Offset(-axis.y, axis.x)
        val inner = origin + axis * (radius * .24f)
        val outer = origin + axis * radius
        val side = origin + axis * (radius * .58f)
        val left = side + perpendicular * (radius * .16f)
        val right = side - perpendicular * (radius * .16f)
        drawPath(Path().apply {
            moveTo(inner.x, inner.y)
            lineTo(left.x, left.y)
            lineTo(outer.x, outer.y)
            lineTo(right.x, right.y)
            close()
        }, color)
    }
    drawCircle(color, radius * .11f, origin)
}

@Composable
internal fun DishArtwork(food: FoodDto, modifier: Modifier = Modifier, corner: Int = 14) {
    val (background, ornament) = when (food.category?.name) {
        "Супы" -> Color(0xFFEBD1CE) to Color(0xFF963D53)
        "Горячее" -> Color(0xFFDCE4CE) to Color(0xFF566C4D)
        "Выпечка" -> Color(0xFFF1DABB) to Color(0xFF965B36)
        "Сладкое" -> Color(0xFFE6D6E5) to Color(0xFF80506E)
        else -> Color(0xFFDDE5E0) to Color(0xFF527068)
    }
    Box(modifier.clip(RoundedCornerShape(corner.dp)).background(background), contentAlignment = Alignment.Center) {
        PlateIllustration(Modifier.fillMaxSize(), ornament)
        if (!food.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = food.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
internal fun DishMenuRow(food: FoodDto, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(19.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DishArtwork(food, Modifier.size(width = 90.dp, height = 96.dp), 12)
            Column(Modifier.weight(1f).padding(vertical = 3.dp)) {
                Text(food.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    food.description,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatPrice(food.price), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(food.portion(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.Default.ArrowOutward, contentDescription = null, modifier = Modifier.padding(end = 4.dp).size(16.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun PageHeading(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            OutlinedIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
        }
        Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun MenuMessage(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = Icons.Default.RestaurantMenu,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(17.dp).size(31.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
internal fun FullAction(label: String, onClick: () -> Unit, enabled: Boolean = true, loading: Boolean = false) {
    Button(
        onClick = onClick, enabled = enabled && !loading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        else Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
