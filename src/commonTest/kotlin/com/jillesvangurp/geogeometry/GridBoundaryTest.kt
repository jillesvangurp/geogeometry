package com.jillesvangurp.geogeometry

import com.jillesvangurp.geo.*
import com.jillesvangurp.geojson.*
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class GridBoundaryTest {
    @Test
    fun zoneEdgesAndAntimeridian() {
        for (zone in 1..60) {
            val west = zone * 6.0 - 186.0
            latLon(0.0, west).toUtmCoordinate().longitudeZone shouldBe zone
            latLon(0.0, west + 5.999999).toUtmCoordinate().longitudeZone shouldBe zone
            latLon(0.0, west + 3.0).toUtmCoordinate().easting shouldBe 500000.0
        }
        for (latitude in listOf(-80.0, -20.0, 0.0, 78.0, 84.0)) {
            val west = latLon(latitude, -180.0).toUtmCoordinate()
            val east = latLon(latitude, 180.0).toUtmCoordinate()
            east shouldBe west
            east.toPointCoordinates() shouldBeNear latLon(latitude, 180.0)
        }
    }

    @Test
    fun widenedZoneBoundaries() {
        for ((longitude, zone) in listOf(0.0 to 31, 3.0 to 32, 12.0 to 33)) {
            for (lat in listOf(56.0, 63.999999)) {
                latLon(lat, longitude).toUtmCoordinate().longitudeZone shouldBe zone
                latLon(lat, longitude - 0.000001).toUtmCoordinate().longitudeZone shouldBe zone - 1
            }
        }
        latLon(55.999999, 3.0).toUtmCoordinate().longitudeZone shouldBe 31
        latLon(64.0, 3.0).toUtmCoordinate().longitudeZone shouldBe 31
        latLon(71.999999, 9.0).toUtmCoordinate().longitudeZone shouldBe 32
        for (lat in listOf(72.0, 78.0, 84.0)) {
            for ((lon, zone) in listOf(0.0 to 31, 9.0 to 33, 21.0 to 35, 33.0 to 37, 42.0 to 38)) {
                latLon(lat, lon).toUtmCoordinate().longitudeZone shouldBe zone
                val previous = when (zone) {
                    31 -> 30
                    38 -> 37
                    else -> zone - 2
                }
                latLon(lat, lon - 0.000001).toUtmCoordinate().longitudeZone shouldBe previous
            }
        }
    }

    @Test
    fun latitudeBandsAndGridSelection() {
        val bands = "CDEFGHJKLMNPQRSTUVWX"
        bands.forEachIndexed { index, band ->
            val start = -80.0 + index * 8
            val end = if (band == 'X') 84.0 else start + 8.0
            for (lat in listOf(start, end - 0.000001)) {
                val point = latLon(lat, 15.0)
                val grid = point.toUtmOrUps()
                grid.latitudeZoneLetter shouldBe band
                grid.isSouth shouldBe (lat < 0)
                grid.isUtm shouldBe true
                grid.toPointCoordinates() shouldBeNear point
                point.toMgrs().toPointCoordinate().distanceTo(point) shouldBeLessThan 2.0
            }
        }
        latLon(84.0, 15.0).toUtmOrUps().latitudeZoneLetter shouldBe 'X'
        latLon(84.000001, 15.0).toUtmOrUps().latitudeZoneLetter shouldBe 'Z'
        latLon(-80.000001, -15.0).toUtmOrUps().latitudeZoneLetter shouldBe 'A'
    }

    @Test
    fun polarAxesAndTextRoundTrips() {
        for (lat in listOf(-90.0, -89.999999, -80.000001, 84.000001, 89.999999, 90.0)) {
            for (lon in listOf(-180.0, -90.0, -15.0, 0.0, 15.0, 90.0, 180.0)) {
                val point = latLon(lat, lon)
                val grid = point.toUtmOrUps()
                withClue(point.stringify()) {
                    grid.isUps shouldBe true
                    grid.isSouth shouldBe (lat < 0)
                    grid.toPointCoordinates() shouldBeNear point
                    grid.toString().utmAsWgs84Coordinate!! shouldBeNear point
                    if (lat == 90.0 || lat == -90.0) {
                        grid.easting shouldBe 2000000.0
                        grid.northing shouldBe 2000000.0
                        grid.toPointCoordinates().longitude shouldBe 0.0
                    }
                }
            }
        }
    }

    // GeographicLib 2.5.2, WGS 84, one-meter MGRS. Force UTM at the library's inclusive 84° limit.
    @Test
    fun referenceCells() {
        val cases = listOf(
            latLon(0.0, 180.0) to "01NAA6602100000",
            latLon(0.0, 179.999999) to "60NZF3397800000",
            latLon(0.0, 3.0) to "31NEA0000000000",
            latLon(-0.000000001, 3.0) to "31MEV0000099999",
            latLon(-80.0, 15.0) to "33CWM0000018414",
            latLon(84.0, 15.0) to "33XWP0000028093",
            latLon(-33.8568, 151.2153) to "56HLH3490052288",
            latLon(-22.9519, -43.2105) to "23KPQ8347660687",
            // Northing 6987962.999138 rounds to 6987963.00 in the public UTM output.
            latLon(62.9, 3.15) to "32VKQ0297287962",
            latLon(84.5, 15.0) to "ZBB5815909740",
            latLon(85.0, -45.0) to "YUD0723207232",
            latLon(85.0, 45.0) to "ZFD9276707232",
            latLon(-85.0, -45.0) to "AUR0723292767",
            latLon(-85.0, 45.0) to "BFR9276792767",
            latLon(90.0, -90.0) to "ZAH0000000000",
            latLon(-90.0, -45.0) to "BAN0000000000",
            latLon(85.0, -180.0) to "ZAN0000055457",
            latLon(-85.0, 180.0) to "BAG0000044542",
        )
        for ((point, expected) in cases) {
            withClue(expected) {
                val grid = point.toMgrs()
                grid.mgrs() shouldBe expected
                if (point.toUtmOrUps().isUps) {
                    point.toUpsCoordinate().convertUPSToMGRS() shouldBe grid
                }
                for (precision in MgrsPrecision.entries) {
                    val compact = grid.mgrs(precision)
                    val spaced = grid.usng(precision)
                    val decoded = compact.parseMgrs()!!
                    spaced.parseMgrs() shouldBe decoded
                    decoded.mgrs(precision) shouldBe compact
                    decoded.toPointCoordinate().distanceTo(point) shouldBeLessThan 2.0 * precision.meters
                }
            }
        }
    }

    @Test
    fun gridSquareBoundariesAndRowCycles() {
        for (zone in 1..6) {
            val columns = listOf("ABCDEFGH", "JKLMNPQR", "STUVWXYZ")[(zone - 1) % 3]
            val rows = if (zone % 2 == 0) "FGHJKLMNPQRSTUVABCDE" else "ABCDEFGHJKLMNPQRSTUV"
            for ((i, column) in columns.withIndex()) {
                for (row in listOf(0, 1, 7, 8, 19, 20, 21, 39, 40)) {
                    val band = when (row) {
                        0, 1, 7, 8 -> 'N'
                        19, 20, 21 -> 'Q'
                        else -> 'S'
                    }
                    val grid = UtmCoordinate(zone, band, (i + 1) * 100000.0, row * 100000.0)
                    val cell = grid.toMgrs()
                    cell.firstLetter shouldBe column
                    cell.secondLetter shouldBe rows[row % 20]
                    cell.toUtm() shouldBe grid
                }
            }
        }
        val point = UtmCoordinate(31, 'N', 499999.999, 99999.999)
        point.toMgrs().mgrs() shouldBe "31NDA9999999999"
        point.copy(easting = 500000.0, northing = 100000.0).toMgrs().mgrs() shouldBe "31NEB0000000000"
    }

    @Test
    fun roundingAndEquator() {
        val nearLine = latLon(62.9, 3.15)
        nearLine.toUtmCoordinate().northing shouldBe 6987963.0
        nearLine.toMgrs().northing shouldBe 87962
        val south = latLon(-0.000000001, 3.0)
        south.toUtmCoordinate().northing shouldBe 10000000.0
        south.toUtmCoordinate().toMgrs().mgrs() shouldBe "31MEV0000099999"
        latLon(0.0, 3.0).toUtmCoordinate().toMgrs().mgrs() shouldBe "31NEA0000000000"
    }

    @Test
    fun utmTextAndInvalidDesignations() {
        val gate = "33u 389918 5819699"
        gate.parseUTM() shouldBe UtmCoordinate(33, 'U', 389918.0, 5819699.0)
        gate.utmAsWgs84Coordinate!! shouldBeNear latLon(52.51627, 13.37770)
        "133U 123 456, then $gate".findUTMCoordinates() shouldBe listOf(gate.parseUTM())
        "61U 389918 5819699".utmAsWgs84Coordinate shouldBe null
        "33I 389918 5819699".utmAsWgs84Coordinate shouldBe null
        "33U 389918 ${"9".repeat(400)}".parseUTM() shouldBe null
        "31 z 2158159.493062 1409740.736194".utmAsWgs84Coordinate!! shouldBeNear latLon(84.5, 15.0)
    }

    @Test
    fun parseGridReferencesInText() {
        val expected = "33UUU8991719698".parseMgrs()!!
        "1NEA0000000000".parseMgrs()!!.mgrs() shouldBe "01NEA0000000000"
        "GPS 33 U UU 89917 19698".parseMgrs() shouldBe expected
        "Here: 33U\tUU 89917\t19698.".parseMgrs() shouldBe expected
        "33UUU123 45678, then 33UUU8991719698".parseMgrs() shouldBe expected
        for (invalid in listOf(
            "", "0UUU12", "61UUU12", "123UUU12", "9999999999999UUU12", "33IUU12",
            "33UOU12", "33UUI12", "33UAA12", "33UUZ12", "32XJF12", "33ZBB12", "33 Z BB 1 2",
            "33UUU1", "33UUU123", "33UUU12345678901", "33U UU 1 234", "33U UU 123456 78",
            "ZIB12", "YAA12", "ZBA12345 678901", "31NEV0000000000",
        )) {
            withClue(invalid) { invalid.parseMgrs() shouldBe null }
        }
    }

    @Test
    fun parseOnlyCellsOverlappingTheirUtmZoneAndBand() {
        // At the equator the western edge of 31N is at easting 166021.443 m.
        "31NAA60".parseMgrs()!!.toUtm().easting shouldBe 160000.0
        "31NAA50".parseMgrs() shouldBe null
        "31NAA6000000000".parseMgrs() shouldBe null
        "31NAA6602000000".parseMgrs() shouldBe null
        "31NAA6602100000".parseMgrs()!!.mgrs() shouldBe "31NAA6602100000"
        // On the central meridian, 8°N crosses northing 884297.851 m.
        "31NEJ0000084298".parseMgrs() shouldBe null
        "31PEJ0000084296".parseMgrs() shouldBe null
        for (band in listOf('N', 'P')) {
            "31${band}EJ0000084297".parseMgrs()!!.latitudeZoneLetter shouldBe band
        }
        "31NAA50 then 33UUU8991719698".parseMgrs()!!.mgrs() shouldBe "33UUU8991719698"
    }

    @Test
    fun parseWidenedZonesAtTheirCorners() {
        // The southwest corner of 32V (56°N, 3°E) projects to 126049.971 E, 6222336.335 N.
        // The zone clips the east edge of the cell without containing any of its four corners.
        "32VJH2604922336".parseMgrs()!!.mgrs() shouldBe "32VJH2604922336"
        "32VJH2604822336".parseMgrs() shouldBe null
        "32VJH2604922337".parseMgrs() shouldBe null
        // In Norway zone 31 ends exactly on its own central meridian.
        "31VEG0000050000".parseMgrs() shouldBe null
        "31VDG9999950000".parseMgrs()!!.longitudeZone shouldBe 31
        "33XTV9336399233".parseMgrs()!!.longitudeZone shouldBe 33
        "33XTV0000099233".parseMgrs() shouldBe null
    }

    @Test
    fun polarCellsRespectTheCircularUpsLimits() {
        // The limits on the prime meridian are 1333272.296 m north and 3112951.137 m south.
        "ZAA0000033272".parseMgrs()!!.latitudeZoneLetter shouldBe 'Z'
        "ZAA0000033271".parseMgrs() shouldBe null
        "ZAA03".parseMgrs()!!.latitudeZoneLetter shouldBe 'Z'
        "ZAA02".parseMgrs() shouldBe null
        "BAZ0000012951".parseMgrs()!!.latitudeZoneLetter shouldBe 'B'
        "BAZ0000012952".parseMgrs() shouldBe null
        for (outside in listOf("YRA00", "ZJA90", "AJA00", "BRA90")) {
            outside.parseMgrs() shouldBe null
        }
    }

    @Test
    fun cellsAtGridTransitionsParseAtEveryPrecision() {
        for (lat in listOf(-80.000001, -80.0, -72.0, -0.000001, 0.0, 56.0, 64.0, 72.0, 84.0, 84.000001)) {
            for (lon in listOf(-180.0, -179.999999, -6.0, 0.0, 3.0, 9.0, 21.0, 33.0, 42.0, 179.999999, 180.0)) {
                val grid = latLon(lat, lon).toMgrs()
                for (precision in MgrsPrecision.entries) {
                    val text = grid.mgrs(precision)
                    withClue("$lat, $lon: $text") { text.parseMgrs()?.mgrs(precision) shouldBe text }
                }
            }
        }
    }

    @Test
    fun rejectInvalidInputs() {
        val invalidPoints = listOf(
            doubleArrayOf(), doubleArrayOf(0.0), doubleArrayOf(0.0, Double.NaN),
            doubleArrayOf(181.0, 0.0), doubleArrayOf(0.0, 91.0), doubleArrayOf(0.0, Double.NEGATIVE_INFINITY),
        )
        for (point in invalidPoints) {
            shouldThrow<IllegalArgumentException> { point.toUtmOrUps() }
            shouldThrow<IllegalArgumentException> { point.toMgrs() }
        }
        shouldThrow<IllegalArgumentException> { UtmCoordinate(31, 'N', Double.NaN, 0.0).toMgrs() }
        shouldThrow<IllegalArgumentException> { UtmCoordinate(31, 'Z', 0.0, 0.0).toMgrs() }
        shouldThrow<IllegalArgumentException> { latLon(10.0, 10.0).toUtmCoordinate().upsToPointCoordinates() }
        shouldThrow<IllegalArgumentException> { latLon(89.0, 0.0).toUpsCoordinate().utmToPointCoordinates() }
        shouldThrow<IllegalArgumentException> { MgrsCoordinate(31, 'U', 'I', 'A', 1, 1).toUtm() }
        shouldThrow<IllegalArgumentException> { MgrsCoordinate(31, 'U', 'D', 'A', -1, 1).toUtm() }
    }
}
