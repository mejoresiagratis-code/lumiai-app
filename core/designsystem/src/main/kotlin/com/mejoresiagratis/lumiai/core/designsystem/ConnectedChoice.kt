package com.mejoresiagratis.lumiai.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Grupo de opciones conectado EN UNA SOLA LÍNEA y columnas iguales (regla de docs/MODOS.md).
 * Nunca hace saltos de línea: si una etiqueta no cabe (idiomas largos, pantallas estrechas), primero
 * reduce la letra hasta 11 sp y solo entonces la acorta con elipsis.
 */
@Composable
fun ConnectedChoice(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { i, label ->
            SegmentedButton(
                selected = i == selected,
                onClick = { onSelect(i) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                icon = {},
                label = { FittedLabel(label) },
            )
        }
    }
}

@Composable
private fun FittedLabel(text: String) {
    val style = LocalTextStyle.current
    val max = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    BasicText(
        text = text,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = max, stepSize = 0.5.sp),
    )
}
