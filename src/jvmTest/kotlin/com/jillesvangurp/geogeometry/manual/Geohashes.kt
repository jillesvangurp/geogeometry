package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.GeoHashUtils
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.geohashes() {
    +"Use geohash prefixes to group locations by cell, or cover a search area with cells to narrow a database query before checking the original geometry."
    +"These examples use `com.jillesvangurp.geo.GeoHashUtils` and `com.jillesvangurp.geojson.*`."
    +"The colors described on this page refer to geojson.io. GitHub renders the embedded maps in its default colors."
    section("Encode a position and decode a cell") {
        +"""
            A geohash is a base-32 identifier for a rectangle. More characters identify a
            smaller cell and each prefix identifies a larger parent cell. Two nearby
            positions on opposite sides of a cell edge may have different prefixes.
            [Elasticsearch geohash grid reference](https://www.elastic.co/docs/reference/aggregations/search-aggregations-bucket-geohashgrid-aggregation)
        """
        val cell = example {
            val gate = lonLat(13.37770, 52.51627)
            val hash = GeoHashUtils.encode(
                latitude = gate.latitude, longitude = gate.longitude, length = 7,
            )
            val center = GeoHashUtils.decode(hash)
            val bounds = GeoHashUtils.decodeBbox(hash)

            println(hash)
            println(GeoHashUtils.contains(hash, gate.latitude, gate.longitude))
            Triple(gate, center, bounds)
        }
        output(cell)
        val (gate, center, bounds) = requireNotNull(cell.result.getOrThrow())
        +"Orange marks Brandenburg Gate. Teal shows the cell that contains it and the center returned by `decode`."
        mapLink(
            "Open the input point and geohash cell",
            FeatureCollection(
                listOf(
                    bounds.toGeometry().mapShape("Geohash cell", resultColor, opacity = 0.16),
                    center.geometry().mapPoint("Decoded cell center", resultColor),
                    gate.geometry().mapPoint("Brandenburg Gate", inputColor),
                ),
            ),
        )
        +"""
            Encoding supports lengths from 1 to 12, and `decode` returns the cell center.
            The hash identifies the cell, so it cannot recover the original position.
            Use `north`, `south`, `east`, and `west` for neighbors, and `subHashes` for
            the 32 immediate children.
        """
        output(example {
            val hash = GeoHashUtils.encode(gate.latitude, gate.longitude, length = 7)
            val north = GeoHashUtils.north(hash)
            println(north)
            println(GeoHashUtils.subHashes(north).size)
        })
    }

    section("Cover an irregular search area") {
        +"""
            Suppose you want to find reports along a stretch of the Spree in Berlin. The
            search boundary follows the bend in the river and narrows at its western end.
            Compare the cells returned with the default settings against the cover that
            also includes cells along the boundary.
        """
        val cover = example {
            val surveyArea = polygon(
                lonLat(13.4552, 52.4986), lonLat(13.4617, 52.4973),
                lonLat(13.4689, 52.4989), lonLat(13.4759, 52.4968),
                lonLat(13.4833, 52.4927), lonLat(13.4801, 52.4895),
                lonLat(13.4746, 52.4915), lonLat(13.4735, 52.4934),
                lonLat(13.4685, 52.4945), lonLat(13.4641, 52.4937),
                lonLat(13.4574, 52.4952),
            )
            val defaultCover = GeoHashUtils.geoHashesForPolygon(surveyArea, maxLength = 7)
            val cover = GeoHashUtils.geoHashesForPolygon(
                surveyArea, maxLength = 7, includePartial = true,
            )
            val boundary = cover - defaultCover
            println("Default cover: ${defaultCover.size} cells")
            println("Additional cells: ${boundary.size}")
            Triple(surveyArea, defaultCover, boundary)
        }
        output(cover)
        val (surveyArea, defaultCover, boundary) = requireNotNull(cover.result.getOrThrow())
        check(defaultCover.isNotEmpty() && boundary.isNotEmpty())
        +"The orange line is the search boundary. Teal cells come from the default cover. Purple cells are added by `includePartial = true`."
        mapLink(
            "Open the search boundary and both sets of cells",
            FeatureCollection(
                listOf(
                    boundary.cellBoundaries().mapShape("Additional boundary cells", comparisonColor, opacity = 0.14),
                    defaultCover.cellBoundaries().mapShape("Default cover", resultColor, opacity = 0.30),
                    surveyArea.polygonGeometry().mapShape("Search boundary", inputColor, width = 3.0),
                ),
            ),
        )
        +"""
            Use the broader cover to look up candidate reports, then test each position
            against the original polygon. `maxLength` caps the number of characters.
            Results can contain hashes of different lengths, so use prefix matching if
            you index positions with full-length hashes. Polygon coverage is approximate,
            especially around holes and narrow regions. Use `geoHashesForMultiPolygon`
            when the search area has several separate parts.
        """
        +"""
            `geoHashesForLine` and `geoHashesForPath` provide approximate covers for
            segments and waypoints. For lines, the `width` argument helps choose the
            geohash length. It is not a buffer radius. Increasing precision can quickly
            increase work and result size. Polygon coverage rejects vertices above 89.5°
            north or below 89.5° south. Split dateline-crossing shapes into local pieces
            before covering them.
        """
    }
    section("Cover a radius") {
        +"To look up reports within 400 meters of a site near Alexanderplatz, cover the circle with candidate cells and check their reports by distance. The orange ring shows the circle approximation. Teal shows the cells returned by the cover."
        val cover = example {
            val site = lonLat(13.41834, 52.52151)
            val radius = 400.0
            val cells = GeoHashUtils.geoHashesForCircle(
                maxLength = 7, latitude = site.latitude, longitude = site.longitude,
                radius = radius, includePartial = true, segments = 20,
            )
            val footprints = cells.sorted().map { hash ->
                GeoHashUtils.decodeBbox(hash).toGeometry()
            }
            Triple(site, radius, footprints)
        }
        val (site, radius, footprints) = requireNotNull(cover.result.getOrThrow())
        check(footprints.size > 1)
        val circle = GeoGeometry.circle2polygon(20, site.latitude, site.longitude, radius)
        mapLink(
            "Open the radius and candidate cells",
            FeatureCollection(
                listOf(
                    Geometry.MultiPolygon(footprints.map { requireNotNull(it.coordinates) }.toTypedArray())
                        .mapShape("Candidate cells", resultColor, opacity = 0.16),
                    circle.polygonGeometry().mapShape("400 meter search radius", inputColor, width = 3.0),
                    site.geometry().mapPoint("Sample site near Alexanderplatz", inputColor),
                ),
            ),
        )
    }
}

private fun Set<String>.cellBoundaries() = Geometry.MultiPolygon(
    sorted().map { hash -> requireNotNull(GeoHashUtils.decodeBbox(hash).toGeometry().coordinates) }.toTypedArray(),
)
