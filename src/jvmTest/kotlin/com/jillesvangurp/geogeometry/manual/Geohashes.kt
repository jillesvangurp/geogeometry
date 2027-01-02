package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.GeoHashUtils
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.geohashes() {
    +"A geohash is a base-32 string that identifies a rectangular cell. You can use geohashes to group nearby locations or narrow a database search."
    imports(
        "com.jillesvangurp.geo.GeoHashUtils",
        "com.jillesvangurp.geojson.*",
    )
    section("Encode a position and decode a cell") {
        +"""
            Choose a length from 1 to 12 characters. Longer hashes identify
            smaller cells. Each shorter prefix identifies a larger cell containing
            the original one. Nearby points can have different prefixes if they
            fall on opposite sides of a cell boundary.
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
        +"`u33db2m` identifies the cell containing Brandenburg Gate. `decode` returns the center of that cell, so you lose the exact position. `decodeBbox` returns its bounds."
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
        +"Find adjacent cells with `north`, `south`, `east` and `west`. Each cell has 32 children, which you can list with `subHashes`."
        output(example {
            val north = GeoHashUtils.north("u33db2m")
            println(north)
            println(GeoHashUtils.subHashes(north).size)
        })
    }

    section("Find reports inside a polygon") {
        +"""
            Suppose you want reports along a bend in the Spree in Berlin.
            `geoHashesForPolygon` finds cells inside the search area.
            Set `includePartial = true` to include cells along the boundary as well.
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
        +"With `includePartial = true` the search covers 12 more cells along the boundary. On geojson.io, these extra cells appear in purple."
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
            `maxLength` limits the number of characters per hash. The result can
            include shorter hashes, so search for records whose geohashes **start with**
            any returned prefix. Then [test each position against the polygon](spatial-queries.md)
            to discard reports outside the boundary.
        """
        +"Coverage is approximate, especially around holes and narrow sections. Use `geoHashesForMultiPolygon` for separate regions. Split shapes at the antimeridian first. Polygon coverage rejects vertices beyond 89.5° north or south."
        +"For a line or a series of waypoints, use `geoHashesForLine` or `geoHashesForPath`. For lines, `width` helps choose the hash length. It does not set a search radius. Higher precision can produce many more cells."
        +"See also [Elasticsearch geohash grid aggregation](https://www.elastic.co/docs/reference/aggregations/search-aggregations-bucket-geohashgrid-aggregation)."
    }
    section("Find reports within a radius") {
        +"For a 400 m search near Alexanderplatz, use `geoHashesForCircle` to select candidate cells. Some extend outside the circle, so keep only reports where `site.distanceTo(reportLocation) <= radius`."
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
