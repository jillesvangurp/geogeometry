package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.spatialQueries() {
    +"A bounding box gives you a quick first check. To decide whether a point lies inside the actual shape, use `contains`. To compare two shapes, use `intersects`."
    imports(
        "com.jillesvangurp.geo.GeoGeometry",
        "com.jillesvangurp.geojson.*",
    )
    section("Bounds and center") {
        +"""
            `bbox()` returns `[west, south, east, north]` in degrees. `toGeometry()` turns the box into a polygon.
            Here the garden is triangular, but its bounding box is a rectangle.
        """
        val bounds = example {
            val garden = polygon(
                lonLat(13.40, 52.50), lonLat(13.41, 52.50), lonLat(13.40, 52.51),
            ).polygonGeometry()
            val bounds = garden.bbox()
            val center = garden.centroid()
            println(bounds.contentToString())
            println(center.map { GeoGeometry.roundToDecimals(it, 6) })
            FeatureCollection(
                listOf(
                    bounds.toGeometry().asFeatureWithProperties { title("Bounds") },
                    garden.asFeatureWithProperties { title("Garden") },
                    center.geometry().asFeatureWithProperties { title("Center of bounds") },
                ),
            )
        }
        output(bounds)
        mapLink("Open the bounds, garden, and center", requireNotNull(bounds.result.getOrThrow()))
        +"For a line or polygon, `centroid()` gives the center of the bounding box of the line or outer ring. This point can fall outside the shape. For multipolygons and collections, the calculation combines the centers of the parts without weighting them by area."
    }
    section("Check a box that crosses the antimeridian") {
        +"""
            A box from 177°E to 178°W includes both 179°E and 179°W.
            `BoundingBox.contains` recognizes this because the west longitude
            is greater than the east longitude.
        """
        output(example {
            val dateline = bbox(177.0, -20.0, -178.0, -16.0)
            println(dateline.contains(lonLat(179.0, -18.0)))
            println(dateline.contains(lonLat(-179.0, -18.0)))
            println(dateline.contains(lonLat(0.0, -18.0)))
        })
        +"`bbox()` uses minimum and maximum longitudes. For a small shape crossing ±180°, this can produce a box almost as wide as the world. [Split the shape at the antimeridian](https://www.rfc-editor.org/rfc/rfc7946#section-3.1.9) before computing its bounds."
    }
    section("Does a polygon contain a point in a hole?") {
        +"""
            The point below lies in the courtyard of a building. The courtyard
            is a hole in the polygon, so the point lies outside the building.
        """
        val contains = example {
            val hole = linearRingCoordinates(
                lonLat(13.401, 52.501), lonLat(13.401, 52.502),
                lonLat(13.402, 52.502), lonLat(13.402, 52.501),
            )
            val area = polygon(
                lonLat(13.400, 52.500), lonLat(13.403, 52.500),
                lonLat(13.403, 52.503), lonLat(13.400, 52.503),
                holes = arrayOf(hole),
            )
            val point = lonLat(13.4015, 52.5015)
            val shape = area.polygonGeometry()
            println(shape.contains(point))
            println(GeoGeometry.polygonContains(point, area))
            listOf(shape, point.geometry()).asFeatureCollection()
        }
        output(contains)
        +"`shape.contains(point)` returns `false` because a `Geometry.Polygon` excludes holes and their edges. Points on the outer edge count as inside."
        +"`GeoGeometry.polygonContains` returns `true` because its [point-in-polygon test](https://wrfranklin.org/Research/Short_Notes/pnpoly.html) checks only the outer ring. `Geometry.MultiPolygon.contains` also ignores holes. If holes matter, test each member as a `Geometry.Polygon`."
        mapLink("Open the point in the hole", requireNotNull(contains.result.getOrThrow()))
    }
    section("Intersection") {
        +"""
            `intersects` returns `true` when two lines cross or just touch at an
            endpoint. For collections, one intersecting pair is enough.
        """
        val crossing = example {
            val westToEast = lineString(
                lonLat(13.37, 52.51), lonLat(13.39, 52.51),
            ).lineStringGeometry()
            val southToNorth = lineString(
                lonLat(13.38, 52.50), lonLat(13.38, 52.52),
            ).lineStringGeometry()
            println(westToEast.intersects(southToNorth))
            listOf(westToEast, southToNorth).asFeatureCollection()
        }
        output(crossing)
        +"Intersection tests work in two dimensions. Some polygon comparisons check only the outer rings. Verify the results for shapes with holes, large regions and shapes near the poles."
        mapLink("Open the intersecting lines", requireNotNull(crossing.result.getOrThrow()))
    }
}
