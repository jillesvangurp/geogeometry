package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.tiles.Tile
import com.jillesvangurp.geo.tiles.parentAtZoom
import com.jillesvangurp.geo.tiles.parentTiles
import com.jillesvangurp.geo.tiles.tiles
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.tiles() {
    +"A map tile covers a rectangle at a particular zoom level. GeoGeometry identifies it by a `zoom/x/y` path or a quadkey. Both tell you which tile to request or cache."
    imports(
        "com.jillesvangurp.geo.tiles.*",
        "com.jillesvangurp.geojson.*",
    )
    section("Find the tile containing a point") {
        +"""
            `Tile` uses the [Web Mercator XYZ grid](https://learn.microsoft.com/en-us/bingmaps/articles/bing-maps-tile-system/).
            At zoom 0, one tile covers the map. Each step up in zoom divides
            every tile into four. GeoGeometry supports zoom levels 0 through 22.
        """
        +"`coordinateToTile` takes latitude first and longitude second. It clamps latitude to about ±85.05113° and treats 180° longitude as the western edge of the map."
        val tile = example {
            val gate = lonLat(13.3777, 52.51627)
            val tile = Tile.coordinateToTile(
                lat = gate.latitude, lon = gate.longitude, zoom = 13,
            )
            println(tile.path)
            listOf(tile.bbox.toGeometry(), gate.geometry()).asFeatureCollection()
        }
        output(tile)
        mapLink("Open the tile bounds and point", requireNotNull(tile.result.getOrThrow()))
        +"Brandenburg Gate falls in tile `13/4400/2686`. At zoom 13, that is column 4400 and row 2686. Columns increase eastward and rows increase southward."
        +"At zoom 0, `Tile.bbox` reverses the north and south limits. For that tile, use `[-180, -85.05113, 180, 85.05113]` as the approximate bounds."
    }
    section("Navigate the tile hierarchy") {
        +"""
            `Tile.fromPath` reads a `zoom/x/y` path. Call `parentAtZoom` for
            one ancestor or `parentTiles` for all of them. Neighbor properties
            such as `east` and `northWest` wrap horizontally and stop at the
            northernmost or southernmost row.
        """
        +"A quadkey records the path from the world tile, one digit per zoom level. Removing the last digit gives the parent’s key. When storing a numeric key, save the zoom too so you can restore leading zeros."
        output(example {
            val tile = Tile.fromPath("4/8/5")
            val key = tile.toQuadKey()
            val parent = tile.parentAtZoom(3)
            println("Quadkey: $key")
            println("Parent: ${parent.path} (quadkey ${parent.toQuadKey()})")
            println("Ancestors: ${tile.parentTiles().map { it.path }}")
            println("East: ${tile.east.path}")
            check(Tile.fromQuadKey(key) == tile)
            check(Tile.fromQuadKeyLong(tile.toQuadKeyLong(), tile.zoom) == tile)
        })
    }
    section("Find the tiles for a viewport") {
        +"""
            `BoundingBox.tiles(zoom)` lists the tiles needed to fill a map view.
            This Berlin viewport spans two tiles at zoom 13. At higher zoom levels
            the same view can require many more tiles.
        """
        val tiles = example {
            val viewport = bbox(13.35, 52.51, 13.37, 52.53)
            val tiles = viewport.tiles(zoom = 13).sortedBy { it.path }
            println(tiles.map { it.path })
            tiles.map { it.bbox.toGeometry() }.asFeatureCollection()
        }
        output(tiles)
        +"If the view crosses the antimeridian, split it at ±180° and combine the two sets of tiles. Use a longitude just below +180° for the eastern edge of the first box to avoid wrapping back to column 0."
        mapLink("Open the viewport tiles", requireNotNull(tiles.result.getOrThrow()))
    }
}
