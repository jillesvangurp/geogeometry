package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.transformations() {
    +"Use these operations for small shapes such as building footprints. They approximate local distances on a sphere."
    imports(
        "com.jillesvangurp.geo.GeoGeometry",
        "com.jillesvangurp.geojson.*",
    )
    section("Move a point in meters") {
        +"""
            To move 40 m east and 20 m north, pass `xMeters = 40.0` and
            `yMeters = 20.0` to `GeoGeometry.translate`. Negative values move
            the point west or south.
        """
        val translation = example {
            val original = lonLat(13.378, 52.516)
            val moved = GeoGeometry.translate(original, xMeters = 40.0, yMeters = 20.0)
            println(moved.map { GeoGeometry.roundToDecimals(it, 6) })
            listOf(original, moved).toFeatureCollection()
        }
        output(translation)
        mapLink("Open the original and moved point", requireNotNull(translation.result.getOrThrow()))
        +"The point and geometry extensions take the offsets in the opposite order. The equivalent call is `original.translate(latDistance = 20.0, lonDistance = 40.0)`. Check the result if an offset could cross the antimeridian or a pole."
    }
    section("Scale, rotate, and move a footprint") {
        +"""
            `scaleX` and `scaleY` take percentages of the original width and
            height. This example makes the footprint 25% wider and 20% shorter,
            rotates it 25° counterclockwise about its center, then moves it
            35 m north and 15 m east.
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
            Pass the same `around` point to rotate several shapes together.
            Scaling uses a separate center for each ring, so holes can shift
            relative to the exterior. Check the rings before exporting the result.
        """
        +"Recalculate any stored `bbox` after transforming a geometry. Point offsets return two coordinates, so preserve altitude separately if you need it."
    }
}
