package com.jillesvangurp.geogeometry

import com.jillesvangurp.geo.*
import com.jillesvangurp.geo.GeoGeometry.Companion.roundDecimals
import com.jillesvangurp.geojson.*
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.assertions.withClue
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.doubles.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import com.jillesvangurp.geojson.lonLat
import kotlin.math.absoluteValue
import kotlin.random.Random
import kotlin.test.Test

data class TestCase(
    val name: String,
    val point: PointCoordinates,
    val utmString: String,
    val notes: String = "",
    val include: Boolean = true,
)

val TestCase.utm get() = utmString.parseUTM() ?: error("$utmString does not parse as UTM")

val testCasses = listOf(
    // I used https://coordinates-converter.com to verify all of these
    // convenient but not clear what implementation they use or how that has been validated
    TestCase(
        name = "Svalbard Museum",
        point = lonLat(15.652313, 78.222378),
        utmString = "33X 514863.281 8683270.114",
    ),
    TestCase(
        "Oslo, City Hall",
        lonLat(10.733866394995035, 59.912415229244004),
        "32V 596959.207 6642926.686"
    ),
    TestCase(
        name = "Brandenburgertor",
        point = brandenBurgerGate,
        utmString = "33U 389880.937 5819700.412"
    ),
    TestCase(
        name = "North Cape",
        lonLat(25.783432, 71.169817),
        "35W 456177.242 7896776.959"
    ),
    // the widened Svalbard zones, values from GeographicLib GeoConvert and PROJ
    TestCase(
        name = "Fram Strait, zone 31X",
        point = lonLat(4.0, 79.0),
        utmString = "31X 521300.075 8770156.482",
    ),
    TestCase(
        name = "Barents Sea, zone 37X",
        point = lonLat(40.0, 75.0),
        utmString = "37X 528889.175 8323850.335",
    )
)

class UTMTest {

    // Independent WGS 84 reference values from PROJ (proj +proj=utm +zone=... or +proj=ups).
    // Check both directions separately since matching projection errors can cancel on a round trip.
    @Test
    fun gridReferencePositions() {
        val cases = listOf(
            latLon(52.51627, 13.37770) to UtmCoordinate(33, 'U', 389917.757648, 5819698.582432),
            // The seventh-order easting term is most visible at the edges of widened zones.
            latLon(72.0, 9.0) to UtmCoordinate(33, 'X', 293363.504110, 7999233.637230),
            latLon(56.0, 3.0) to UtmCoordinate(32, 'V', 126049.970713, 6222336.335317),
            latLon(84.5, 15.0) to UtmCoordinate(31, 'Z', 2158159.493062, 1409740.736194),
            latLon(-81.0, 15.0) to UtmCoordinate(31, 'B', 2259127.274148, 2967076.152747),
        )
        assertSoftly {
            cases.forEach { (point, reference) ->
                withClue(reference) {
                    val grid = point.toUtmOrUps()
                    grid.longitudeZone shouldBe reference.longitudeZone
                    grid.latitudeZoneLetter shouldBe reference.latitudeZoneLetter
                    (grid.easting - reference.easting).absoluteValue shouldBeLessThan 0.01
                    (grid.northing - reference.northing).absoluteValue shouldBeLessThan 0.01
                    reference.toPointCoordinates().distanceTo(point) shouldBeLessThan 0.01
                }
            }
        }
    }

    @Test
    fun upsRoundTripNearWestAxis() {
        // Recovering the radius by dividing by cos(longitude) loses precision near 90°W.
        for (latitude in listOf(84.5, -81.0)) {
            for (longitude in listOf(-90.0, -90.000000001, -89.999999999)) {
                val point = latLon(latitude, longitude)
                withClue(point.stringify()) {
                    point.toUtmOrUps().toPointCoordinates().distanceTo(point) shouldBeLessThan 0.01
                }
            }
        }
    }

    @Test
    fun shouldConvertCoordinates() {
        val utmBbg = "33 U 389880.94 5819700.41"
        brandenBurgerGate.toUtmCoordinate().toString() shouldBe utmBbg
        val utmAsWgs84 = utmBbg.utmAsWgs84Coordinate
        println(utmAsWgs84?.stringify())
        utmAsWgs84!! shouldBeNear brandenBurgerGate
    }

    @Test
    fun shouldDetectUtmCoordinatesInStrings() {
        val utmCoordinateStrings = listOf(
            "33 U 389880.94 5819700.4 bla bla",
            "bla bla 33\tU\t\t389880.94\t\t5819700.4",
            "33U 3898 5819"
        )
        utmCoordinateStrings.forEach { str ->
            str.findUTMCoordinates().size shouldBe 1
        }

        utmCoordinateStrings.joinToString(" ").findUTMCoordinates().size shouldBe utmCoordinateStrings.size
    }


    @Test
    fun shouldParseUtmCoordinates() {
        listOf(
            "33    U   3898.111111      5819",
            "33U 3898 5819",
            "33 U 389880.94 5819700.4"
        ).forEach { str ->
            str.parseUTM() shouldNotBe null
        }
    }

    @Test
    fun parseValidUtmString() {
        val utmString = "17 T 630084 4833438"
        val expected = UtmCoordinate(17, 'T', 630084.0, 4833438.0)
        val result = utmString.parseUTM()
        result shouldBe expected
    }

    @Test
    fun parseInvalidUtmString() {
        val utmString = "invalid"
        val result = utmString.parseUTM()
        result shouldBe null
    }

    @Test
    fun findMultipleCoordinates() {
        val textWithUtm = "Here are two UTM coordinates: 17 T 630084 4833438 and 18 S 233445 1948392."
        val expected = listOf(
            UtmCoordinate(17, 'T', 630084.0, 4833438.0),
            UtmCoordinate(18, 'S', 233445.0, 1948392.0)
        )
        val result = textWithUtm.findUTMCoordinates()
        result shouldBe expected
    }

    @Test
    fun noCoordinates() {
        val textWithoutUtm = "This text has no UTM coordinates."
        val result = textWithoutUtm.findUTMCoordinates()
        result shouldBe emptyList()
    }

    @Test
    fun edgeCases() {
        val testCoordinates = listOf(
            lonLat(0.0, 0.0), // Null Island
            lonLat(-0.0014, 51.4778), // Greenwich Observatory
            lonLat(0.0, 84.0), // max supported north lat
            lonLat(0.0, -80.0), // max supported south lat
            // Add more test coordinates as needed
        )
        val marginOfError = 1.0 // meters, adjust as per the precision requirement

        assertSoftly {
            testCoordinates.forEach { original ->
                withClue(original) {
                    val utm = original.toUtmCoordinate()
                    val converted = utm.utmToPointCoordinates()
                    val distance =
                        GeoGeometry.distance(original.latitude, original.longitude, converted[1], converted[0])

                    distance shouldBeLessThanOrEqual marginOfError
                }
            }
        }
    }

    @Test
    fun testLotsOfUtmCoordinates() {
        // important test that verifies that we can convert our own utm coordinates back consistently
        // it might still be wrong but at least we're being consistent :-)
        fun Random.supportedUtmCoordinate(): DoubleArray {
            return lonLat(
                nextDouble(-180.0, 180.0).roundDecimals(4),
                nextDouble(-80.0, 84.0).roundDecimals(4)
            )
        }

        assertSoftly {
            repeat(100000) {
                Random.supportedUtmCoordinate().let { p ->
                    val toUTM = p.toUtmCoordinate()

                    runCatching {
                        val convertedBack = toUTM.utmToPointCoordinates()
                        withClue("${p.stringify()} -> ${convertedBack.stringify()} - $toUTM") {
                            convertedBack.distanceTo(p) shouldBeLessThan 1.0
                        }
                    }

                    val toMgrs = toUTM.toMgrs()
                    withClue("${p.latitude},${p.longitude} $toMgrs") {
                        MgrsPrecision.entries.forEach {precision ->
                            withClue(precision) {
                                toMgrs.usng(precision).parseMgrs()!!.toPointCoordinate().distanceTo(p) shouldBeLessThan 2.0 * precision.meters
                            }
                        }
                    }

                    val newUtm = toMgrs.toUtm()
                    withClue("${p.latitude},${p.longitude} $toUTM | $toMgrs | $newUtm") {
                        // rounding errors can add up to 2 meters but close enough
                        newUtm.toPointCoordinates().distanceTo(p) shouldBeLessThan 2.0
                    }
                }
            }
        }
    }

    @Test
    fun testLotsOfUpsCoordinates() {
        // important test that verifies that we can convert our own utm coordinates back consistently
        // it might still be wrong but at least we're being consistent :-)
        fun Random.supportedUpsCoordinate(): DoubleArray {
            return lonLat(
                nextDouble(-180.0, 180.0).roundDecimals(4),
                if (nextBoolean()) nextDouble(-90.0, -80.001).roundDecimals(4) else nextDouble(
                    84.001,
                    90.0
                ).roundDecimals(4)
            )
        }

        val letters = mutableSetOf<Char>()
        assertSoftly {
            repeat(100000) {
                Random.supportedUpsCoordinate().let { p ->
                    val toUTM = p.toUpsCoordinate()
                    letters.add(toUTM.latitudeZoneLetter)
                    runCatching {
                        val convertedBack = toUTM.upsToPointCoordinates()
                        withClue("${p.stringify()} -> ${convertedBack.stringify()} - $toUTM") {
                            convertedBack.distanceTo(p) shouldBeLessThan 1.0
                        }
                    }
                }
            }
        }
        println(letters)
    }

    @Test
    fun testLotsOfCoordinates() {
        // double check we are consistent across the utm and ups coordinate systems
        fun Random.supportedUpsCoordinate(): DoubleArray {
            return lonLat(
                nextDouble(-180.0, 180.0).roundDecimals(4),
                nextDouble(-90.0, 90.0).roundDecimals(4)
            )
        }

        assertSoftly {
            repeat(100000) {
                Random.supportedUpsCoordinate().let { p ->
                    val toUTM = p.toUtmOrUps()
                    runCatching {
                        val convertedBack = toUTM.toPointCoordinates()
                        withClue("${p.stringify()} -> ${convertedBack.stringify()} - $toUTM") {
                            convertedBack.let { out ->
                                out.distanceTo(p) shouldBeLessThan 1.0
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun unSupportedCoordinates() {
        val testCoordinates = listOf(
            lonLat(0.0, 90.0), // North Pole
            lonLat(0.0, -90.0), // South Pole
            lonLat(10.0, -80.01), // outside supported range
            lonLat(10.0, 84.01), // outside supported range
        )

        assertSoftly {
            testCoordinates.forEach { point ->
                withClue(point) {
                    shouldThrowAny {
                        point.toUtmCoordinate()
                    }
                }
            }
        }
    }

    @Test
    fun shouldKeepZoneCentralMeridianInWidenedSvalbardZones() {
        // 31X and 37X are wider than 6 degrees but keep the central meridians of zones 31 and 37.
        // The expected values are from GeographicLib GeoConvert and PROJ.
        val framStrait = lonLat(4.0, 79.0)
        val barentsSea = lonLat(40.0, 75.0)
        assertSoftly {
            "31 X 521300.075 8770156.482".utmAsWgs84Coordinate!! shouldBeNear framStrait
            "37 X 528889.175 8323850.335".utmAsWgs84Coordinate!! shouldBeNear barentsSea

            framStrait.toMgrs().mgrs() shouldBe "31XEH2130070156"
            barentsSea.toMgrs().mgrs() shouldBe "37XED2888923850"
            "31XEH2130070156".parseMgrs()!!.toPointCoordinate().distanceTo(framStrait) shouldBeLessThan 2.0
            "37XED2888923850".parseMgrs()!!.toPointCoordinate().distanceTo(barentsSea) shouldBeLessThan 2.0
        }
    }

    @Test
    fun checkSvalbardAndNorwayExceptions() {
        assertSoftly {
            testCasses.forEach { testCase ->
                if(testCase.include) {
                    withClue(testCase.name) {
                        val utmCalculated = testCase.point.toUtmOrUps()
                        utmCalculated.longitudeZone shouldBe testCase.utm.longitudeZone
                        utmCalculated.latitudeZoneLetter shouldBe testCase.utm.latitudeZoneLetter
                        // allow for 10m wiggle room
                        assertSoftly {
                            withClue("easting") {
                                (utmCalculated.easting - testCase.utm.easting).absoluteValue shouldBeLessThan 10.0
                            }
                            withClue("northing") {
                                (utmCalculated.northing - testCase.utm.northing).absoluteValue shouldBeLessThan 10.0
                            }
                        }

                        println("${testCase.name} ${testCase.point.latitude},${testCase.point.longitude} -> ${utmCalculated.toMgrs()}")
                    }
                } else {
                    // reserve for test cases that aren't working
                    println("skipping ${testCase.name} because ${testCase.notes}")
                }
            }
        }
    }
}
