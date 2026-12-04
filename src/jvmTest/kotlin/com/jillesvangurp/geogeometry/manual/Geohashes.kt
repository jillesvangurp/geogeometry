package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoHashUtils
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.geohashes() {
    +"Use geohash prefixes to group locations by cell, or cover a search area with cells to narrow a database query before checking the original geometry."
    +"These examples use `com.jillesvangurp.geo.GeoHashUtils` and `com.jillesvangurp.geojson.*`."
    section("Encode a position and decode a cell") {
        +"""
            A geohash is a base-32 identifier for a rectangle. More characters identify a
            smaller cell and each prefix identifies a larger parent cell. Two nearby
            positions on opposite sides of a cell edge may have different prefixes.
            [Elasticsearch geohash grid reference](https://www.elastic.co/docs/reference/aggregations/search-aggregations-bucket-geohashgrid-aggregation)
        """
        val cell = example {
            val hash = GeoHashUtils.encode(
                latitude = 52.51627, longitude = 13.37770, length = 6,
            )
            val center = GeoHashUtils.decode(hash)
            val bounds = GeoHashUtils.decodeBbox(hash)

            println(hash)
            println(GeoHashUtils.contains(hash, latitude = 52.51627, longitude = 13.37770))
            listOf(bounds.toGeometry(), center.geometry()).asFeatureCollection()
        }
        output(cell)
        mapLink("Open the cell and its decoded center", requireNotNull(cell.result.getOrThrow()))
        +"""
            Encoding supports lengths from 1 to 12, and `decode` returns the cell center.
            The original coordinate is rounded to a cell and cannot be recovered from the
            hash. Use `north`, `south`, `east`, and `west` for neighbors, and `subHashes` for
            the 32 immediate children.
        """
        output(example {
            val north = GeoHashUtils.north("u33db2")
            println(north)
            println(GeoHashUtils.subHashes(north).size)
        })
    }
    section("Cover a search area") {
        +"""
            Use `geoHashesForPolygon`, `geoHashesForMultiPolygon`, or `geoHashesForCircle`
            to build candidate cells for an area search. `maxLength` caps the number of characters.
            The result may contain cells at different lengths. By default, the polygon cover
            favors cells that fit inside the shape. Set `includePartial = true` to include
            boundary cells found by the cover, then test matching positions against the
            original geometry. A cover is approximate, especially around holes and narrow regions.
        """
        val cover = example {
            val area = polygon(
                lonLat(13.36, 52.50), lonLat(13.40, 52.50),
                lonLat(13.40, 52.53), lonLat(13.36, 52.53),
            )
            val cells = GeoHashUtils.geoHashesForPolygon(
                coordinates = area, maxLength = 5, includePartial = true,
            )
            println(cells.sorted())
            FeatureCollection(
                cells.sorted().map { hash ->
                    GeoHashUtils.decodeBbox(hash).toGeometry().asFeatureWithProperties {
                        title(hash)
                    }
                } + area.polygonGeometry().asFeatureWithProperties { title("Search area") },
            )
        }
        output(cover)
        mapLink("Open the polygon and its covering cells", requireNotNull(cover.result.getOrThrow()))
        +"""
            `geoHashesForLine` and `geoHashesForPath` provide approximate covers for
            segments and waypoints. For lines, the `width` argument helps choose the
            geohash length. It is not a buffer radius. Increasing precision can quickly increase work and
            result size. Polygon coverage rejects vertices above 89.5° north or below
            89.5° south. Split dateline-crossing shapes into local pieces before covering them.
        """
    }
    section("Cover a radius") {
        +"Circle coverage first approximates the circle as a polygon. Its radius is in meters. Use the same cell conversion as for a polygon to draw the result."
        val cover = example {
            val cells = GeoHashUtils.geoHashesForCircle(
                maxLength = 6, latitude = 52.51627, longitude = 13.37770,
                radius = 150.0, includePartial = true, segments = 12,
            )
            val footprints = cells.sorted().map { hash ->
                GeoHashUtils.decodeBbox(hash).toGeometry()
            }
            val center = latLon(52.51627, 13.37770).geometry()
            (footprints + center).asFeatureCollection()
        }
        mapLink("Open the circle's covering cells", requireNotNull(cover.result.getOrThrow()))
    }
}
