package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.calculateConcaveHull
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.shapeBuilding() {
    +"Use a circle for a search radius, a hull to outline a set of points, or simplification to remove small bends from a track."
    imports(
        "com.jillesvangurp.geo.GeoGeometry",
        "com.jillesvangurp.geo.calculateConcaveHull",
        "com.jillesvangurp.geojson.*",
    )
    section("Draw a circle and a rectangle") {
        +"""
            GeoJSON has no circle type. `circle2polygon` approximates one with
            straight edges. Here, 16 edges form a circle with a radius of 150 m.
            Use at least three edges. More edges give a smoother outline.
        """
        +"`rectangleAroundCentroid` takes the full height and width in meters. The rectangle below is 360 m tall and 420 m wide, so the circle fits inside it."
        val shapes = example {
            val circle = GeoGeometry.circle2polygon(
                segments = 16, centerLat = 52.516, centerLon = 13.378, radius = 150.0,
            ).polygonGeometry()
            val rectangle = GeoGeometry.rectangleAroundCentroid(
                latitude = 52.516, longitude = 13.378,
                latitudinalMeters = 360.0, longitudinalMeters = 420.0,
            ).toGeometry()
            rectangle to circle
        }
        val (rectangle, circle) = requireNotNull(shapes.result.getOrThrow())
        +"The circle approximation works best for small radii away from the poles."
        mapLink(
            "Open the circle and rectangle",
            FeatureCollection(
                listOf(
                    rectangle.mapShape("Rectangle", comparisonColor),
                    circle.mapShape("Circle", resultColor, opacity = 0.15),
                ),
            ),
        )
    }
    section("Compare convex and concave hulls") {
        +"""
            The survey points trace a site with an inlet on its eastern side.
            A **convex hull** stretches across the mouth of the inlet. A
            **concave hull** can follow the shoreline into it.
        """
        +"""
            `polygonForPoints` uses [Andrew’s monotone chain algorithm](https://doi.org/10.1016/0020-0190(79)90072-3).
            Give it at least three distinct points that do not all lie on one line.
            It treats longitude and latitude as flat coordinates, so use local
            data away from the poles and the antimeridian.
        """
        +"""
            `calculateConcaveHull` starts by considering the `k`
            [nearest neighbors](https://hdl.handle.net/1822/6429) of each point.
            It can increase `k` or fall back to another outline. Check that the
            result forms a valid ring and encloses all your points.
        """
        val survey = example {
            val observations = listOf(
                lonLat(13.4687, 52.4959), lonLat(13.4701, 52.4951),
                lonLat(13.4736, 52.4950), lonLat(13.4773, 52.4959),
                lonLat(13.4779, 52.4972), lonLat(13.4756, 52.4971),
                lonLat(13.4731, 52.4972), lonLat(13.4718, 52.4981),
                lonLat(13.4727, 52.4993), lonLat(13.4745, 52.5000),
                lonLat(13.4770, 52.5005), lonLat(13.4766, 52.5020),
                lonLat(13.4744, 52.5026), lonLat(13.4715, 52.5020),
                lonLat(13.4693, 52.5008), lonLat(13.4686, 52.4986),
            )
            val convexRing = GeoGeometry.polygonForPoints(observations.toTypedArray())
            val concaveRing = calculateConcaveHull(observations, k = 3).toTypedArray()
            val convex = polygon(*convexRing)
            val concave = polygon(*concaveRing)
            Triple(observations, convex, concave)
        }
        val (observations, convex, concave) = requireNotNull(survey.result.getOrThrow())
        check(GeoGeometry.area(concave) < GeoGeometry.area(convex) * 0.90)
        check(observations.all { concave.contains(it) })
        val convexShape = convex.polygonGeometry().ensureFollowsRightHandSideRule()
        val concaveShape = concave.polygonGeometry().ensureFollowsRightHandSideRule()
        +"Here the concave hull encloses every observation and covers over 10% less area. On geojson.io, compare the teal concave hull with the purple convex hull."
        mapLink(
            "Open the survey observations and compare both hulls",
            FeatureCollection(
                listOf(
                    convexShape.mapShape("Convex hull", comparisonColor, opacity = 0.10, width = 4.0),
                    concaveShape.mapShape("Concave hull", resultColor, opacity = 0.20),
                    Geometry.MultiPoint(observations.toTypedArray()).mapPoint("Survey observations", inputColor),
                ),
            ),
        )
        +"`expandPolygon` builds a convex hull around offset copies of the vertices. Adding about 25 m around the survey site also fills in the inlet. Any holes disappear."
        val expanded = example {
            val padded = GeoGeometry.expandPolygon(meters = 25.0, points = concave)
            padded.polygonGeometry().ensureFollowsRightHandSideRule()
        }
        mapLink(
            "Open the original survey outline and the padded hull",
            FeatureCollection(
                listOf(
                    requireNotNull(expanded.result.getOrThrow())
                        .mapShape("Padded hull", resultColor, opacity = 0.15),
                    concaveShape.mapShape("Original survey outline", inputColor, width = 3.0),
                ),
            ),
        )
    }
    section("Simplify a line or polygon") {
        +"""
            `simplifyLine` removes small bends using a tolerance in meters.
            The same [Douglas–Peucker approach](https://www2.ipcku.kansai-u.ac.jp/~yasumuro/M_InfoMedia/paper/Douglas73.pdf)
            is available for polygons with `simplifyPolygon` and `simplifyMultiPolygon`.
        """
        val simplification = example {
            val path = lineString(
                lonLat(13.3658, 52.51160), lonLat(13.3669, 52.51178),
                lonLat(13.3680, 52.51170), lonLat(13.3692, 52.51194),
                lonLat(13.3703, 52.51184), lonLat(13.3715, 52.51202),
                lonLat(13.3724, 52.51194), lonLat(13.3733, 52.51200),
            )
            val simplified = GeoGeometry.simplifyLine(path, tolerance = 20.0)
            println("${path.size} vertices became ${simplified.size}")
            path.lineStringGeometry() to simplified.lineStringGeometry()
        }
        output(simplification)
        val (original, simplified) = requireNotNull(simplification.result.getOrThrow())
        +"At a tolerance of 20 m, this track becomes a single straight segment. Check the result before using it for routing or containment. Simplification can drop endpoints or collapse a polygon ring."
        mapLink(
            "Open the original and simplified route",
            FeatureCollection(
                listOf(
                    original.mapShape("Original route", inputColor, width = 5.0),
                    simplified.mapShape("Simplified route", resultColor),
                ),
            ),
        )
    }
}
