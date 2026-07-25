package com.appblish.filora.core.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Grid density tokens — controls `GridCells.Adaptive(minSize)` across Filora grids.
 *
 * Lower minSize → more columns. No device tiering; all grids use `GridCells.Adaptive` with
 * vector-icon tiles (zero bitmap decode cost), so a single global value is safe on all devices.
 * See APP-644 measurement notes for the decision rationale.
 *
 * - [media]: photo/video category grids — ~3 cols on a typical 360dp-wide phone.
 * - [browser]: file-browser grid — slightly wider tiles to keep filename readable.
 */
object FiloraGridDensity {
    val media = 120.dp
    val browser = 112.dp
}
