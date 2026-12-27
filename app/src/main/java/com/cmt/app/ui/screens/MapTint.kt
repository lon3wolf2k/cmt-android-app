package com.cmt.app.ui.screens

import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer

/**
 * Recolours the online dark map (OpenFreeMap, OpenMapTiles layer names) in the app's greens.
 * Layers it does not know keep their own colours, so a change on their side breaks nothing.
 */
internal object MapTint {
    fun forest(style: Style) {
        for (layer in style.layers) {
            when (layer) {
                is BackgroundLayer -> layer.setProperties(PropertyFactory.backgroundColor("#16281F"))
                is FillLayer -> when (layer.sourceLayer) {
                    "water" -> "#0B1712"
                    "landcover", "landuse" -> "#1B3127"
                    "park" -> "#213A2E"
                    "building" -> "#2B4C3D"
                    "aeroway" -> "#24402F"
                    else -> null
                }?.let { layer.setProperties(PropertyFactory.fillColor(it)) }
                is LineLayer -> when (layer.sourceLayer) {
                    "transportation" -> "#3B6651"
                    "aeroway" -> "#2B4C3D"
                    "waterway" -> "#24505A"
                    else -> null
                }?.let { layer.setProperties(PropertyFactory.lineColor(it)) }
                is SymbolLayer -> layer.setProperties(
                    PropertyFactory.textColor("#C3D0C4"),
                    PropertyFactory.textHaloColor("#14271E"),
                )
                else -> Unit
            }
        }
    }
}
