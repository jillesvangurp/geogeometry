package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.*
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.coordinateGrids() {
    +"Use `toUtmOrUps()` for grid coordinates in meters. To share a grid square as a short text reference, use `toMgrs()`."
    imports(
        "com.jillesvangurp.geo.*",
        "com.jillesvangurp.geojson.*",
        "kotlin.math.roundToInt",
    )
    +"""
        `toUtmOrUps()` selects the grid by latitude. From 80°S through 84°N it uses
        Universal Transverse Mercator (UTM). Closer to either pole it uses
        Universal Polar Stereographic (UPS).
    """
    +"The **easting** measures distance east along the grid and the **northing** measures distance north. Both are in meters. Keep the grid designation with these numbers so you can convert them back to longitude and latitude."
    section("Compare two positions in the same UTM zone") {
        +"""
            In Berlin, Brandenburg Gate and Alexanderplatz are both in UTM zone 33
            and latitude band U. Subtract the gate's easting and northing from
            those of Alexanderplatz to get the offset along each grid axis.
        """
        val berlin = example {
            val gate = latLon(52.51627, 13.37770).toUtmOrUps()
            val alex = latLon(52.52198, 13.41320).toUtmOrUps()

            println("Gate: ${gate.longitudeZone}${gate.latitudeZoneLetter}")
            println("${gate.easting.roundToInt()} m E, ${gate.northing.roundToInt()} m N")
            println("From Brandenburg Gate to Alexanderplatz:")
            println("East: ${(alex.easting - gate.easting).roundToInt()} m")
            println("North: ${(alex.northing - gate.northing).roundToInt()} m")
            gate.toPointCoordinates() to alex.toPointCoordinates()
        }
        output(berlin)
        val (gate, alex) = requireNotNull(berlin.result.getOrThrow())
        +"""
            In this grid, Alexanderplatz is 2,423 m east and 582 m north of the gate.
            `toPointCoordinates()` converts each position back to WGS 84 in GeoJSON
            order, `[longitude, latitude]`.
        """
        mapLink(
            "Open both Berlin landmarks",
            FeatureCollection(
                listOf(
                    gate.geometry().mapPoint("Brandenburg Gate · UTM 33U", inputColor),
                    alex.geometry().mapPoint("Alexanderplatz · UTM 33U", resultColor),
                ),
            ),
        )
    }
    section("When does the grid switch to UPS?") {
        +"""
            At 78.22°N, Svalbard Museum in Longyearbyen uses UTM grid 33X.
            A point in the Arctic Ocean at 84.5°N is half a degree beyond the UTM
            limit, in UPS band Z. The grids have different origins, so you cannot
            measure the distance between these points by subtracting their coordinates.
        """
        val polar = example {
            val museum = latLon(78.222378, 15.652313).toUtmOrUps()
            val offshore = latLon(84.5, 15.0).toUtmOrUps()

            fun gridName(grid: UtmCoordinate) = if (grid.isUps) {
                "UPS ${grid.latitudeZoneLetter}"
            } else {
                "UTM ${grid.longitudeZone}${grid.latitudeZoneLetter}"
            }
            println("Museum: ${gridName(museum)}")
            println("Offshore: ${gridName(offshore)}")
            val east = offshore.easting.roundToInt()
            println("$east m E, ${offshore.northing.roundToInt()} m N")
            val point = offshore.toPointCoordinates()
            println(point.map { GeoGeometry.roundToDecimals(it, 6) })
            museum.toPointCoordinates() to point
        }
        output(polar)
        val (museum, offshore) = requireNotNull(polar.result.getOrThrow())
        +"""
            Both results are `UtmCoordinate` values. `isUps` tells you which grid
            each uses. For the offshore point, `toPointCoordinates()` recovers the
            original longitude and latitude, `[15.0, 84.5]`.
        """
        mapLink(
            "Open Svalbard, the UTM limit and the UPS position",
            FeatureCollection(
                listOf(
                    lineString(latLon(84.0, 0.0), latLon(84.0, 30.0)).lineStringGeometry()
                        .mapShape("Northern UTM limit · 84°N", comparisonColor),
                    museum.geometry().mapPoint("Svalbard Museum · UTM 33X", inputColor),
                    offshore.geometry().mapPoint("Arctic Ocean · UPS Z", resultColor),
                ),
            ),
        )
        +"If you already know the grid, call `toUtmCoordinate()` or `toUpsCoordinate()` directly. See [GeographicLib’s guide to UTM and UPS](https://geographiclib.sourceforge.io/C++/doc/classGeographicLib_1_1UTMUPS.html) for the projection details."
    }
    section("Parse a UTM reference") {
        +"""
            In `33 U 389918 5819699`, the four fields are zone, latitude band,
            easting and northing. `parseUTM()` checks the format of the entire
            string and returns `null` on a mismatch. You still need to check that
            the zone, band and distances are valid for your location.
        """
        output(example {
            val utm = "33 U 389918 5819699".parseUTM()
            val point = requireNotNull(utm).toPointCoordinates()
            println(point.map { GeoGeometry.roundToDecimals(it, 6) })
        })
        +"Rounding to whole meters shifts the decoded position slightly from the original `[13.37770, 52.51627]`."
    }
    section("Write a grid reference and read it back") {
        +"""
            `mgrs()` formats a Military Grid Reference System (MGRS) reference.
            `usng()` adds spaces in the [U.S. National Grid (USNG) format](https://www.fgdc.gov/standards/projects/usng/fgdc_std_011_2001_usng.pdf/view).
            Both identify the same square. `MgrsPrecision` sets the side length
            from 10 km down to 1 m.
        """
        val references = example {
            val gate = latLon(52.51627, 13.37770)
            val grid = gate.toMgrs()
            val precision = MgrsPrecision.ONE_KM
            val spaced = grid.usng(precision)
            val decoded = requireNotNull(spaced.parseMgrs())

            println(grid.mgrs(precision))
            println(spaced)
            println(decoded.toPointCoordinate().map { GeoGeometry.roundToDecimals(it, 6) })
            Triple(gate, decoded.toUtm(), precision.meters)
        }
        output(references)
        val (original, corner, size) = requireNotNull(references.result.getOrThrow())
        val west = corner.easting
        val south = corner.northing
        fun vertex(east: Double, north: Double) =
            corner.copy(easting = east, northing = north).toPointCoordinates()
        val cell = polygon(
            vertex(west, south), vertex(west + size, south),
            vertex(west + size, south + size), vertex(west, south + size),
        ).polygonGeometry()
        check(cell.contains(original))
        +"""
            `33UUU8919` and `33U UU 89 19` identify the same 1 km square.
            Brandenburg Gate is near its eastern edge. Decoding the reference
            gives the **southwest corner** of the square, which explains the
            difference from the original point. Use `MgrsPrecision.TEN_M` to
            narrow the location to a 10 m square.
        """
        mapLink(
            "Open Brandenburg Gate and its grid square",
            FeatureCollection(
                listOf(
                    cell.mapShape("1 km grid square", resultColor, opacity = 0.12),
                    original.geometry().mapPoint("Brandenburg Gate", inputColor),
                    corner.toPointCoordinates().geometry().mapPoint("Decoded southwest corner", resultColor),
                ),
            ),
        )
        +"""
            Call `toMgrs()` directly on the point. Converting to UTM first
            rounds the coordinates to centimeters, which can move a point
            across a grid line.
        """
    }
    section("Read a polar MGRS reference") {
        +"Polar references start with a band letter and omit the zone number. In `ZBB5815909740`, `Z` is the UPS band and `BB` identifies the 100 km square. The remaining digits locate a 1 m square within it."
        output(example {
            val arctic = latLon(84.5, 15.0)
            val reference = arctic.toMgrs().mgrs()
            val corner = requireNotNull(reference.parseMgrs()).toPointCoordinate()
            println(reference)
            val distanceCm = (arctic.distanceTo(corner) * 100).roundToInt()
            println("Distance to southwest corner: $distanceCm cm")
        })
    }
    section("Which references does the parser accept?") {
        +"""
            `parseMgrs()` searches text for the first valid reference and returns
            `null` if it finds none. Use uppercase letters and one to five digits
            per axis, with the same number of digits for each. Spaces are optional.
        """
        +"In UTM, longitudes +180° and −180° both use zone 01. The formatter pads zones 1 to 9 with a zero. The parser accepts either spelling."
        +"""
            A square must overlap its UTM zone and latitude band or its UPS region.
            The southwest corner can lie outside that region.
        """
        +"""
            At the equator, the western edge of zone 31 has an easting of about
            166,021 m. The 10 km cell `31NAA60` spans eastings from 160,000 to
            170,000 m, so part of it falls in zone 31. The adjacent cell `31NAA50` ends
            at 160,000 m, entirely outside the zone.
        """
        output(example {
            println("31NAA60".parseMgrs() != null)
            println("31NAA50".parseMgrs() != null)
        })
    }
}
