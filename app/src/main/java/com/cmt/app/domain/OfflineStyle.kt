package com.cmt.app.domain

/**
 * MapLibre style JSON for the Corfu .pmtiles file saved on the phone.
 *
 * Raster archives (png/jpg/webp) are shown as they are. Vector archives (mvt)
 * get a plain style without labels, so no font files are needed offline. It
 * covers the layer names of the two common free schemas: OpenMapTiles (e.g.
 * Planetiler output) and Protomaps basemaps. Layers missing from the file
 * simply draw nothing.
 */
object OfflineStyle {

    fun build(path: String, raster: Boolean, minZoom: Int, maxZoom: Int): String {
        val url = "pmtiles://file://$path"
        return if (raster) rasterStyle(url, minZoom, maxZoom) else vectorStyle(url)
    }

    private fun rasterStyle(url: String, minZoom: Int, maxZoom: Int) = """
        {"version":8,"name":"CMT offline",
         "sources":{"offline":{"type":"raster","url":"$url","tileSize":256,"minzoom":$minZoom,"maxzoom":$maxZoom}},
         "layers":[
          {"id":"bg","type":"background","paint":{"background-color":"#E4EBDD"}},
          {"id":"offline","type":"raster","source":"offline"}
         ]}
    """.trimIndent()

    private fun fill(id: String, layer: String, color: String, filter: String? = null) =
        """{"id":"$id","type":"fill","source":"o","source-layer":"$layer",""" +
            (if (filter != null) """"filter":$filter,""" else "") +
            """"paint":{"fill-color":"$color"}}"""

    private fun line(id: String, layer: String, color: String, width: String, filter: String? = null) =
        """{"id":"$id","type":"line","source":"o","source-layer":"$layer",""" +
            (if (filter != null) """"filter":$filter,""" else "") +
            """"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$color","line-width":$width}}"""

    private fun vectorStyle(url: String): String {
        val roadWidth = """["interpolate",["linear"],["zoom"],8,0.5,12,1.5,16,4]"""
        val trailWidth = """["interpolate",["linear"],["zoom"],12,0.8,16,2]"""
        val layers = listOf(
            """{"id":"bg","type":"background","paint":{"background-color":"#B9D3E6"}}""",
            // Protomaps: land is the "earth" layer; OpenMapTiles draws land as background.
            fill("pm-earth", "earth", "#EEF1E6"),
            fill("omt-landcover", "landcover", "#D9E6CF"),
            fill("pm-landuse", "landuse", "#DCE8D2"),
            fill("omt-park", "park", "#CFE2C3"),
            fill("water", "water", "#B9D3E6"),
            line("omt-waterway", "waterway", "#9CC0DC", "1"),
            fill("building", "building", "#D8D2C8"),
            fill("pm-buildings", "buildings", "#D8D2C8"),
            line("omt-paths", "transportation", "#8A6A4A", trailWidth, """["in",["get","class"],["literal",["path","track"]]]"""),
            line("omt-roads", "transportation", "#FFFFFF", roadWidth, """["!",["in",["get","class"],["literal",["path","track"]]]]"""),
            line("pm-paths", "roads", "#8A6A4A", trailWidth, """["in",["get","kind"],["literal",["path","track"]]]"""),
            line("pm-roads", "roads", "#FFFFFF", roadWidth, """["!",["in",["get","kind"],["literal",["path","track"]]]]"""),
        )
        return """{"version":8,"name":"CMT offline","sources":{"o":{"type":"vector","url":"$url"}},"layers":[${layers.joinToString(",")}]}"""
    }
}
