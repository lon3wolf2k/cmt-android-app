package com.cmt.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cmt.app.R
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.Ink
import com.cmt.app.ui.theme.PanelShape
import com.cmt.app.ui.theme.SosRed
import com.cmt.app.ui.theme.TorchYellow

/** SOS and flashlight, always visible under the list, so both are one tap away. */
@Composable
fun SosBar(showSos: Boolean, onClick: () -> Unit) {
    val torch = rememberTorch()
    if (!showSos && !torch.available) return
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showSos) {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = SosRed, contentColor = Color.White),
                shape = PanelShape,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.weight(1f).height(60.dp),
            ) { Text(stringResource(R.string.sos_button), style = MaterialTheme.typography.titleMedium, maxLines = 1) }
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (torch.available) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                TorchToggle(torch, CmtColors.tile, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                TorchModes(torch)
            }
        }
    }
}

/** The same two buttons in a column, for the live map. */
@Composable
fun SosMapButtons(showSos: Boolean, onSos: () -> Unit) {
    val torch = rememberTorch()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showSos) {
            val label = stringResource(R.string.sos_button)
            Button(
                onClick = onSos,
                colors = ButtonDefaults.buttonColors(containerColor = SosRed, contentColor = Color.White),
                shape = PanelShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(60.dp).semantics { contentDescription = label },
            ) { Text(stringResource(R.string.sos), style = MaterialTheme.typography.titleMedium, maxLines = 1) }
        }
        if (torch.available) TorchToggle(torch, CmtColors.control, PanelShape)
    }
}

@Composable
private fun torchColors(on: Boolean, off: Color) = if (on) {
    ButtonDefaults.buttonColors(containerColor = TorchYellow, contentColor = Ink)
} else {
    ButtonDefaults.buttonColors(containerColor = off, contentColor = MaterialTheme.colorScheme.onSurface)
}

/** Tap: steady light on, or any light off. */
@Composable
private fun TorchToggle(torch: TorchState, offColor: Color, shape: Shape) {
    val name = stringResource(R.string.flashlight)
    val state = stringResource(
        when (torch.mode) {
            TorchMode.OFF -> R.string.flashlight_state_off
            TorchMode.STEADY -> R.string.flashlight_state_on
            TorchMode.SOS -> R.string.flashlight_sos
            TorchMode.MOUNTAIN -> R.string.flashlight_mountain
        },
    )
    Button(
        onClick = { torch.set(if (torch.on) TorchMode.OFF else TorchMode.STEADY) },
        colors = torchColors(torch.on, offColor),
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(60.dp).semantics {
            contentDescription = name
            stateDescription = state
        },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.ic_flashlight), contentDescription = null)
            // Which distress signal is flashing.
            val short = when (torch.mode) {
                TorchMode.SOS -> stringResource(R.string.sos)
                TorchMode.MOUNTAIN -> stringResource(R.string.flashlight_mountain_short)
                else -> null
            }
            if (short != null) Text(short, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

/** The arrow beside the flashlight: the flashing distress signals, which keep going on every screen. */
@Composable
private fun TorchModes(torch: TorchState) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Button(
            onClick = { menu = true },
            colors = torchColors(torch.on, CmtColors.tile),
            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 14.dp, bottomEnd = 14.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.height(60.dp).width(44.dp),
        ) { Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.flashlight_modes)) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            listOf(
                TorchMode.STEADY to R.string.flashlight_steady,
                TorchMode.SOS to R.string.flashlight_sos,
                TorchMode.MOUNTAIN to R.string.flashlight_mountain,
            ).forEach { (m, text) ->
                DropdownMenuItem(
                    text = { Text(stringResource(text), fontWeight = if (m == torch.mode) FontWeight.Bold else FontWeight.Normal) },
                    onClick = {
                        menu = false
                        torch.set(m)
                    },
                )
            }
            if (torch.on) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.flashlight_turn_off)) },
                    onClick = {
                        menu = false
                        torch.set(TorchMode.OFF)
                    },
                )
            }
        }
    }
}
