@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.ay.muslimyou

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** The state every sheet uses: opens fully, no half-way stop. Same as Brief You (Material 3 1.5's replacement for skipPartiallyExpanded). */
@Composable
fun rememberFullSheetState(): SheetState =
    androidx.compose.material3.rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

/** The top corners every sheet shares: the Banner corner (32 dp), as in Brief You. */
val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
