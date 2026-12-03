/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.interrupt

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scrolless.app.R
import com.scrolless.app.core.model.Alternative
import com.scrolless.app.core.repository.AlternativeStore
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlinx.coroutines.launch

/** The built-in [interrupter] as the user has it set: their saved change, or on every day if they never touched it. */
internal fun builtInAlternative(interrupter: Interrupter, alternatives: List<Alternative>): Alternative =
    alternatives.firstOrNull { it.builtin == interrupter.name } ?: Alternative(builtin = interrupter.name)

internal fun Alternative.withDay(day: DayOfWeek, on: Boolean): Alternative = copy(days = if (on) days + day else days - day)

/** Lets the user turn each thing on the wheel on or off, pick its days, and add their own. */
@Composable
internal fun InterrupterSettings(store: AlternativeStore, modifier: Modifier = Modifier) {
    val alternatives by store.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val tooFew = stringResource(R.string.interrupter_settings_too_few, MIN_ON_WHEEL)
    val tooMany = stringResource(R.string.interrupter_settings_too_many, MAX_ON_WHEEL)
    val listFull = stringResource(R.string.interrupter_settings_list_full, MAX_IN_LIST)

    /** Says so and returns false if the wheel would end up with too few or too many items. */
    val allowed: (List<Alternative>) -> Boolean = { after ->
        val refusal = wheelLimitRefusal(alternatives, after)
        if (refusal != null) {
            val message = when (refusal) {
                WheelLimit.TOO_FEW -> tooFew
                WheelLimit.TOO_MANY -> tooMany
                WheelLimit.LIST_FULL -> listFull
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
        refusal == null
    }
    val save: (Alternative) -> Boolean = { change ->
        allowed(alternatives.with(change)).also { if (it) scope.launch { store.save(change) } }
    }

    Column(modifier.padding(top = 28.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { open = !open }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.interrupter_settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.interrupter_settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CountPill(used = onCount(alternatives), limit = MAX_ON_WHEEL)
                Chevron(open)
            }
        }
        AnimatedVisibility(open) {
            Column {
                Text(
                    text = stringResource(R.string.interrupter_settings_on_count, onCount(alternatives), MAX_ON_WHEEL) +
                        " · " +
                        stringResource(R.string.interrupter_settings_list_count, listSize(alternatives), MAX_IN_LIST),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 8.dp),
                )
                InterrupterList(alternatives, expanded, { expanded = it }, save, allowed) { id -> scope.launch { store.remove(id) } }
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime))
            }
        }
    }
}

@Composable
private fun InterrupterList(
    alternatives: List<Alternative>,
    expanded: String?,
    onExpand: (String?) -> Unit,
    save: (Alternative) -> Boolean,
    allowed: (List<Alternative>) -> Boolean,
    remove: (Long) -> Unit,
) {
    Column {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            AddRow(onAdd = { save(Alternative(label = it)) })
            alternatives.filter { it.builtin == null }.sortedByDescending { it.id }.forEach { custom ->
                RowDivider()
                val key = custom.id.toString()
                AlternativeRow(
                    title = limitedLabel(custom.label),
                    alternative = custom,
                    expanded = expanded == key,
                    onToggleExpanded = { onExpand(if (expanded == key) null else key) },
                    onChange = { save(it) },
                    onRemove = { if (allowed(alternatives - custom)) remove(custom.id) },
                )
            }
            Interrupter.entries.forEach { interrupter ->
                RowDivider()
                AlternativeRow(
                    title = "${interrupter.emoji} ${stringResource(interrupter.textId)}",
                    alternative = builtInAlternative(interrupter, alternatives),
                    expanded = expanded == interrupter.name,
                    onToggleExpanded = { onExpand(if (expanded == interrupter.name) null else interrupter.name) },
                    onChange = { save(it) },
                    onRemove = null,
                )
            }
        }
    }
}

/** Holds what is being typed itself, so each keystroke redraws only this row and not the whole list. */
@Composable
private fun AddRow(onAdd: (String) -> Boolean) {
    var label by rememberSaveable { mutableStateOf("") }
    val add = {
        val new = newLabelOrNull(label)
        if (new != null && onAdd(new)) label = ""
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = label,
                onValueChange = { label = limitedLabel(it) },
                placeholder = { Text(stringResource(R.string.interrupter_settings_add_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                modifier = Modifier.weight(1f),
            )
            Button(enabled = newLabelOrNull(label) != null, onClick = add) {
                Text(stringResource(R.string.interrupter_settings_add))
            }
        }
        // Below the row, not inside the text box, so showing it never moves the box off the button.
        if (label.length >= MAX_LABEL_LENGTH) {
            Text(
                text = stringResource(R.string.interrupter_settings_label_limit, MAX_LABEL_LENGTH),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }
    }
}

/** How many items are switched on, out of the most that can be. Turns red when it is full. */
@Composable
private fun CountPill(used: Int, limit: Int) {
    val full = used >= limit
    Text(
        text = "$used/$limit",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = if (full) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (full) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** A down arrow in a round button that turns up when the section is open. */
@Composable
private fun Chevron(open: Boolean) {
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val color = MaterialTheme.colorScheme.onSecondaryContainer
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .size(12.dp)
                .rotate(turn),
        ) {
            val stroke = 2.dp.toPx()
            val bottom = Offset(size.width / 2, size.height * 0.7f)
            drawLine(color, Offset(0f, size.height * 0.3f), bottom, stroke, StrokeCap.Round)
            drawLine(color, bottom, Offset(size.width, size.height * 0.3f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    )
}

@Composable
private fun AlternativeRow(
    title: String,
    alternative: Alternative,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onChange: (Alternative) -> Unit,
    onRemove: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpanded)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = alternative.enabled, onCheckedChange = { onChange(alternative.copy(enabled = it)) })
        }
        if (expanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { day ->
                    DayToggle(day, day in alternative.days) { onChange(alternative.withDay(day, it)) }
                }
            }
            if (onRemove != null) {
                TextButton(onClick = onRemove) { Text(stringResource(R.string.interrupter_settings_remove)) }
            }
        }
    }
}

@Composable
private fun RowScope.DayToggle(day: DayOfWeek, selected: Boolean, onSelectedChange: (Boolean) -> Unit) {
    val locale = Locale.current.platformLocale
    val fullName = day.getDisplayName(TextStyle.FULL, locale)
    Box(
        modifier = Modifier
            .weight(1f)
            .widthIn(max = 40.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            .semantics { contentDescription = fullName }
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = onSelectedChange),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.getDisplayName(TextStyle.NARROW, locale),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
