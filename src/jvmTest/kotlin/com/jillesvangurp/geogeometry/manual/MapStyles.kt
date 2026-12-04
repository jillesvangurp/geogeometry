package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geojson.*
import kotlinx.serialization.json.put

internal const val inputColor = "#b45309"
internal const val resultColor = "#0f766e"
internal const val comparisonColor = "#6d28d9"

internal fun Geometry.mapShape(
    label: String,
    color: String,
    opacity: Double = 0.0,
    width: Double = 2.0,
) = asFeatureWithProperties {
    title(label)
    stroke(color)
    put("stroke-width", width)
    fill(color)
    fillOpacity(opacity)
}

internal fun Geometry.mapPoint(label: String, color: String, size: String = "small") =
    asFeatureWithProperties {
        title(label)
        markerColor(color)
        markerSize(size)
    }
