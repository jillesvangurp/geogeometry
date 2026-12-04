package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.spatialQueries() {
    +"Use a bounding box to frame a map, a containment test to check whether a position is inside a geofence, or an intersection test to see whether a route crosses a boundary."
    +"These examples use `com.jillesvangurp.geo.GeoGeometry` and `com.jillesvangurp.geojson.*`."
    section("Bounds and center") {
        +"""
            `geometry.bbox()` returns `[west, south, east, north]` in degrees. Use `toGeometry()`
            to draw an ordinary bounding box as a polygon. `centroid()` gives a quick reference
            point for local shapes. For a line it returns the middle of its bounds, and for
            a polygon it uses the exterior ring. This point can fall outside a concave shape.
            Multipolygons and collections combine their members' center points without area weighting.
        """
        val bounds = example {
            val garden = polygon(
                lonLat(13.40, 52.50), lonLat(13.41, 52.50), lonLat(13.40, 52.51),
            ).polygonGeometry()
            val bounds = garden.bbox()
            val center = garden.centroid()
            println(bounds.contains(center))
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
        +"""
            `BoundingBox.contains` understands a box with west greater than east as crossing
            the antimeridian. Bounds derived from coordinates with `bbox()` use minimum and
            maximum longitude, which can span nearly the whole globe for a small shape at the
            dateline. Split crossing shapes before drawing them. [GeoJSON antimeridian guidance](https://www.rfc-editor.org/rfc/rfc7946#section-3.1.9)
        """
        output(example {
            val dateline = bbox(177.0, -20.0, -178.0, -16.0)
            println(dateline.contains(lonLat(179.0, -18.0)))
            println(dateline.contains(lonLat(-179.0, -18.0)))
            println(dateline.contains(lonLat(0.0, -18.0)))
        })
    }
    section("Containment and holes") {
        +"""
            `Geometry.Polygon.contains(point)` includes the exterior boundary and excludes
            holes, including their boundaries. `GeoGeometry.polygonContains` uses an
            even-odd ray test and considers only the outer ring. The current
            `Geometry.MultiPolygon.contains` also tests outer rings only. To take holes into
            account, test the individual polygons as `Geometry.Polygon` values.
            [Point-in-polygon algorithm](https://wrfranklin.org/Research/Short_Notes/pnpoly.html)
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
        mapLink("Open the point in the hole", requireNotNull(contains.result.getOrThrow()))
    }
    section("Intersection") {
        +"""
            Use `intersects` to ask whether two geometries share any point. Touching edges
            or vertices count. For a multi-geometry or collection, any intersecting member
            is enough. The implementation uses two-dimensional comparisons and normalizes
            longitudes in segment tests. Some polygon comparisons use only exterior rings.
            Check behavior with data that includes holes, spans the poles, or covers very large regions.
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
        mapLink("Open the intersecting lines", requireNotNull(crossing.result.getOrThrow()))
    }
}
