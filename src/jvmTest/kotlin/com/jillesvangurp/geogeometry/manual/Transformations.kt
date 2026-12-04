package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.transformations() {
    +"Move a footprint into place, rotate a floor plan to match a map, or resize a shape around its center. These operations are designed for local shapes."
    +"These examples use `com.jillesvangurp.geo.GeoGeometry` and `com.jillesvangurp.geojson.*`."
    section("Move a point in meters") {
        +"""
            For `GeoGeometry.translate(point, xMeters, yMeters)`, positive x moves east
            and positive y moves north. The point and geometry extensions take latitude
            distance first. Use named arguments to make the directions clear.
        """
        val translation = example {
            val original = lonLat(13.378, 52.516)
            val moved = GeoGeometry.translate(original, xMeters = 40.0, yMeters = 20.0)
            listOf(original, moved).toFeatureCollection()
        }
        mapLink("Open the original and moved point", requireNotNull(translation.result.getOrThrow()))
        +"Translation uses a spherical approximation. Use it for small offsets away from the poles. Check the returned longitude and latitude when an offset may cross ±180° or ±90°."
    }
    section("Scale, rotate, and move a footprint") {
        +"""
            `scaleX` changes the east–west extent and `scaleY` changes the north–south
            extent. Both take percentages, so 125.0 means 25% larger along that axis.
            `rotate` takes counterclockwise degrees. Pass `around` to give every part
            of a multi-geometry the same anchor.
        """
        val transformation = example {
            val footprint = polygon(
                lonLat(13.3780, 52.5160), lonLat(13.3790, 52.5160),
                lonLat(13.3790, 52.5164), lonLat(13.3780, 52.5164),
            ).polygonGeometry()
            val adjusted = footprint.scaleX(125.0).scaleY(80.0)
                .rotate(degrees = 25.0, around = footprint.centroid())
                .translate(latDistance = 35.0, lonDistance = 15.0)

            FeatureCollection(
                listOf(
                    footprint.asFeatureWithProperties { title("Original") },
                    adjusted.asFeatureWithProperties { title("Adjusted") },
                ),
            )
        }
        mapLink("Open the original and adjusted footprints", requireNotNull(transformation.result.getOrThrow()))
        +"""
            These operations work on individual vertices and suit small footprints.
            Scaling uses a center per coordinate sequence, so holes can move relative
            to the exterior. Transforms do not recompute any stored `bbox` fields,
            and point offsets return two-dimensional coordinates. Recalculate bounds
            and check ring validity before exporting transformed geometries.
        """
    }
}
