package com.example.parkwiseai.data.maps

import com.example.parkwiseai.data.model.MapStyleOption

/**
 * Custom MapLibre GL v8 vector styles powered by OpenFreeMap's verified OpenMapTiles source
 * (`https://tiles.openfreemap.org/planet`).
 *
 * Key design choices:
 * - Zero noisy decorative business/fuel/EV POI layers so ParkWise markers own the visual hierarchy.
 * - Uses single-font glyph stacks (`["Noto Sans Regular"]` / `["Noto Sans Bold"]`) because OpenFreeMap
 *   returns 404 for comma-joined multi-font stacks.
 * - Dark style matches the exact ParkWise automotive navigation palette.
 * - Liberty URI (`https://tiles.openfreemap.org/styles/liberty`) remains available as fallback.
 */
object ParkWiseMapStyles {
    const val OPENFREEMAP_SOURCE_URL = "https://tiles.openfreemap.org/planet"
    const val OPENFREEMAP_GLYPHS_URL = "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf"
    const val LIBERTY_FALLBACK_URL = "https://tiles.openfreemap.org/styles/liberty"

    // Exact Dark Automotive Theme Palette
    const val DARK_LAND = "#0D1522"
    const val DARK_BUILDINGS = "#192638"
    const val DARK_SMALL_ROADS = "#29384D"
    const val DARK_MAIN_ROADS = "#40536B"
    const val DARK_HIGHWAYS = "#536983"
    const val DARK_WATER = "#102D49"
    const val DARK_PARKS = "#163B32"
    const val DARK_BORDERS = "#26364B"
    const val DARK_PRIMARY_LABELS = "#CBD5E1"
    const val DARK_SECONDARY_LABELS = "#8496AD"

    fun styleJsonFor(option: MapStyleOption): String? = when (option) {
        MapStyleOption.DARK -> darkAutomotiveStyleJson()
        MapStyleOption.LIGHT -> lightCleanStyleJson()
        MapStyleOption.MINIMAL -> minimalNavigationStyleJson()
        MapStyleOption.LIBERTY -> null // Uses remote Liberty URL fallback
    }

    fun darkAutomotiveStyleJson(): String = buildVectorStyleJson(
        name = "ParkWise Dark",
        land = DARK_LAND,
        residential = "#0F1928",
        parks = DARK_PARKS,
        water = DARK_WATER,
        waterway = "#143A5C",
        building = DARK_BUILDINGS,
        buildingOutline = "#1F2E44",
        roadCasing = "#0A101B",
        smallRoad = DARK_SMALL_ROADS,
        mainRoad = DARK_MAIN_ROADS,
        highway = DARK_HIGHWAYS,
        railway = "#243246",
        border = DARK_BORDERS,
        primaryLabel = DARK_PRIMARY_LABELS,
        secondaryLabel = DARK_SECONDARY_LABELS,
        labelHalo = "#0D1522",
        minimal = false
    )

    fun lightCleanStyleJson(): String = buildVectorStyleJson(
        name = "ParkWise Light",
        land = "#F4F6FA",
        residential = "#EDF1F7",
        parks = "#D6EAD9",
        water = "#B8D8F8",
        waterway = "#A6CCF2",
        building = "#E2E8F0",
        buildingOutline = "#CBD5E1",
        roadCasing = "#CBD5E1",
        smallRoad = "#E7ECF2",
        mainRoad = "#FFFFFF",
        highway = "#E9D8A6",
        railway = "#CBD5E1",
        border = "#CBD5E1",
        primaryLabel = "#1E293B",
        secondaryLabel = "#64748B",
        labelHalo = "#FFFFFF",
        minimal = false
    )

    fun minimalNavigationStyleJson(): String = buildVectorStyleJson(
        name = "ParkWise Minimal",
        land = "#0E1624",
        residential = "#0E1624",
        parks = "#132926",
        water = "#11283F",
        waterway = "#14314D",
        building = "#142031",
        buildingOutline = "#142031",
        roadCasing = "#0B121E",
        smallRoad = "#1C293B",
        mainRoad = "#2F4158",
        highway = "#465B75",
        railway = "#192434",
        border = "#1E2D40",
        primaryLabel = "#A9B8CC",
        secondaryLabel = "#6B7F97",
        labelHalo = "#0E1624",
        minimal = true
    )

    private fun buildVectorStyleJson(
        name: String,
        land: String,
        residential: String,
        parks: String,
        water: String,
        waterway: String,
        building: String,
        buildingOutline: String,
        roadCasing: String,
        smallRoad: String,
        mainRoad: String,
        highway: String,
        railway: String,
        border: String,
        primaryLabel: String,
        secondaryLabel: String,
        labelHalo: String,
        minimal: Boolean
    ): String {
        val nameExpr = """["coalesce",["get","name_en"],["get","name:latin"],["get","name"]]"""
        val buildingLayer = if (minimal) "" else """
            {
              "id": "parkwise_building",
              "type": "fill",
              "source": "openmaptiles",
              "source-layer": "building",
              "minzoom": 13,
              "paint": {
                "fill-color": "$building",
                "fill-outline-color": "$buildingOutline",
                "fill-opacity": ["interpolate",["linear"],["zoom"],13,0.45,15,0.92]
              }
            },
        """.trimIndent()

        val minorRoadLabels = if (minimal) "" else """
            {
              "id": "parkwise_highway_name_other",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "transportation_name",
              "minzoom": 13,
              "filter": ["all",["match",["geometry-type"],["LineString","MultiLineString"],true,false],["match",["get","class"],["primary","secondary","tertiary","trunk"],true,false]],
              "layout": {
                "symbol-placement": "line",
                "symbol-spacing": 380,
                "text-field": $nameExpr,
                "text-font": ["Noto Sans Regular"],
                "text-size": ["interpolate",["linear"],["zoom"],13,10,16,12],
                "text-max-angle": 30
              },
              "paint": {
                "text-color": "$secondaryLabel",
                "text-halo-color": "$labelHalo",
                "text-halo-width": 1.2
              }
            },
        """.trimIndent()

        val minorPlaceLabels = if (minimal) "" else """
            {
              "id": "parkwise_place_other",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "place",
              "minzoom": 13.5,
              "filter": ["all",["match",["geometry-type"],["Point","MultiPoint"],true,false],["match",["get","class"],["neighbourhood","quarter","isolated_dwelling"],true,false]],
              "layout": {
                "text-field": $nameExpr,
                "text-font": ["Noto Sans Regular"],
                "text-size": ["interpolate",["linear"],["zoom"],13.5,10,16,12],
                "text-max-width": 8
              },
              "paint": {
                "text-color": "$secondaryLabel",
                "text-halo-color": "$labelHalo",
                "text-halo-width": 1.1
              }
            },
        """.trimIndent()

        val waterLabels = if (minimal) "" else """
            {
              "id": "parkwise_water_name",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "water_name",
              "minzoom": 11,
              "layout": {
                "text-field": $nameExpr,
                "text-font": ["Noto Sans Regular"],
                "text-size": ["interpolate",["linear"],["zoom"],11,10,15,12],
                "text-max-width": 8
              },
              "paint": {
                "text-color": "$secondaryLabel",
                "text-halo-color": "$water",
                "text-halo-width": 1.1
              }
            },
        """.trimIndent()

        return """
        {
          "version": 8,
          "name": "$name",
          "sources": {
            "openmaptiles": {
              "type": "vector",
              "url": "$OPENFREEMAP_SOURCE_URL"
            }
          },
          "glyphs": "$OPENFREEMAP_GLYPHS_URL",
          "layers": [
            {
              "id": "parkwise_background",
              "type": "background",
              "paint": { "background-color": "$land" }
            },
            {
              "id": "parkwise_landuse_residential",
              "type": "fill",
              "source": "openmaptiles",
              "source-layer": "landuse",
              "filter": ["match",["get","class"],["residential","suburb","neighbourhood"],true,false],
              "paint": { "fill-color": "$residential", "fill-opacity": 0.7 }
            },
            {
              "id": "parkwise_landcover_wood",
              "type": "fill",
              "source": "openmaptiles",
              "source-layer": "landcover",
              "filter": ["match",["get","class"],["wood","grass","wetland"],true,false],
              "paint": { "fill-color": "$parks", "fill-opacity": 0.55 }
            },
            {
              "id": "parkwise_landuse_park",
              "type": "fill",
              "source": "openmaptiles",
              "source-layer": "landuse",
              "filter": ["match",["get","class"],["park","cemetery","stadium","pitch","recreation_ground"],true,false],
              "paint": { "fill-color": "$parks", "fill-opacity": 0.9 }
            },
            {
              "id": "parkwise_water",
              "type": "fill",
              "source": "openmaptiles",
              "source-layer": "water",
              "paint": { "fill-color": "$water" }
            },
            {
              "id": "parkwise_waterway",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "waterway",
              "layout": { "line-cap": "round", "line-join": "round" },
              "paint": {
                "line-color": "$waterway",
                "line-width": ["interpolate",["linear"],["zoom"],8,0.8,14,2.6,17,5.0]
              }
            },
            $buildingLayer
            {
              "id": "parkwise_aeroway_area",
              "type": "fill",
              "source": "openmaptiles",
              "source-layer": "aeroway",
              "filter": ["match",["get","class"],["runway","taxiway","apron"],true,false],
              "paint": { "fill-color": "$building", "fill-opacity": 0.7 }
            },
            {
              "id": "parkwise_railway",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "minzoom": 12,
              "filter": ["==",["get","class"],"rail"],
              "paint": {
                "line-color": "$railway",
                "line-width": ["interpolate",["linear"],["zoom"],12,0.7,16,1.8],
                "line-dasharray": [4, 3],
                "line-opacity": 0.7
              }
            },
            {
              "id": "parkwise_road_minor",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "minzoom": 12,
              "filter": ["match",["get","class"],["minor","service","street","street_limited","track"],true,false],
              "layout": { "line-cap": "round", "line-join": "round" },
              "paint": {
                "line-color": "$smallRoad",
                "line-width": ["interpolate",["exponential",1.5],["zoom"],12,0.6,14,1.6,16,4.2,18,8.5],
                "line-opacity": ["interpolate",["linear"],["zoom"],12,0.45,14,0.95]
              }
            },
            {
              "id": "parkwise_road_major_casing",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "minzoom": 9,
              "filter": ["match",["get","class"],["primary","secondary","tertiary","trunk"],true,false],
              "layout": { "line-cap": "round", "line-join": "round" },
              "paint": {
                "line-color": "$roadCasing",
                "line-width": ["interpolate",["exponential",1.5],["zoom"],9,1.2,12,3.4,15,8.0,18,16.0],
                "line-opacity": 0.85
              }
            },
            {
              "id": "parkwise_road_major_inner",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "minzoom": 8,
              "filter": ["match",["get","class"],["primary","secondary","tertiary","trunk"],true,false],
              "layout": { "line-cap": "round", "line-join": "round" },
              "paint": {
                "line-color": "$mainRoad",
                "line-width": ["interpolate",["exponential",1.5],["zoom"],8,0.6,12,2.2,15,6.2,18,13.5]
              }
            },
            {
              "id": "parkwise_highway_casing",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "minzoom": 6,
              "filter": ["match",["get","class"],["motorway","motorway_construction"],true,false],
              "layout": { "line-cap": "round", "line-join": "round" },
              "paint": {
                "line-color": "$roadCasing",
                "line-width": ["interpolate",["exponential",1.5],["zoom"],6,1.2,12,4.4,15,10.0,18,19.0]
              }
            },
            {
              "id": "parkwise_highway_inner",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "minzoom": 5,
              "filter": ["match",["get","class"],["motorway","motorway_construction"],true,false],
              "layout": { "line-cap": "round", "line-join": "round" },
              "paint": {
                "line-color": "$highway",
                "line-width": ["interpolate",["exponential",1.5],["zoom"],5,0.8,12,3.1,15,8.0,18,16.0]
              }
            },
            {
              "id": "parkwise_boundary_state",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "boundary",
              "filter": ["==",["get","admin_level"],4],
              "paint": {
                "line-color": "$border",
                "line-width": 1.0,
                "line-dasharray": [3, 2],
                "line-opacity": 0.75
              }
            },
            {
              "id": "parkwise_boundary_country",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "boundary",
              "filter": ["==",["get","admin_level"],2],
              "paint": {
                "line-color": "$border",
                "line-width": 1.4
              }
            },
            $waterLabels
            $minorRoadLabels
            {
              "id": "parkwise_highway_name_motorway",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "transportation_name",
              "minzoom": 10,
              "filter": ["all",["match",["geometry-type"],["LineString","MultiLineString"],true,false],["match",["get","class"],["motorway","trunk"],true,false]],
              "layout": {
                "symbol-placement": "line",
                "symbol-spacing": 420,
                "text-field": ["coalesce",["get","ref"],["get","name_en"],["get","name"]],
                "text-font": ["Noto Sans Bold"],
                "text-size": ["interpolate",["linear"],["zoom"],10,10,15,12]
              },
              "paint": {
                "text-color": "$primaryLabel",
                "text-halo-color": "$labelHalo",
                "text-halo-width": 1.5
              }
            },
            $minorPlaceLabels
            {
              "id": "parkwise_place_suburb",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "place",
              "minzoom": 11,
              "filter": ["all",["match",["geometry-type"],["Point","MultiPoint"],true,false],["==",["get","class"],"suburb"]],
              "layout": {
                "text-field": $nameExpr,
                "text-font": ["Noto Sans Regular"],
                "text-size": ["interpolate",["linear"],["zoom"],11,10.5,14,13,16,14],
                "text-transform": "uppercase",
                "text-letter-spacing": 0.06,
                "text-max-width": 8
              },
              "paint": {
                "text-color": "$secondaryLabel",
                "text-halo-color": "$labelHalo",
                "text-halo-width": 1.4
              }
            },
            {
              "id": "parkwise_place_town",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "place",
              "minzoom": 8,
              "filter": ["all",["match",["geometry-type"],["Point","MultiPoint"],true,false],["match",["get","class"],["town","village"],true,false]],
              "layout": {
                "text-field": $nameExpr,
                "text-font": ["Noto Sans Regular"],
                "text-size": ["interpolate",["linear"],["zoom"],8,10,12,13,15,15],
                "text-max-width": 8
              },
              "paint": {
                "text-color": "$primaryLabel",
                "text-halo-color": "$labelHalo",
                "text-halo-width": 1.5
              }
            },
            {
              "id": "parkwise_place_city",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "place",
              "minzoom": 4,
              "filter": ["all",["match",["geometry-type"],["Point","MultiPoint"],true,false],["==",["get","class"],"city"]],
              "layout": {
                "text-field": $nameExpr,
                "text-font": ["Noto Sans Bold"],
                "text-size": ["interpolate",["linear"],["zoom"],4,12,10,16,14,20],
                "text-max-width": 8
              },
              "paint": {
                "text-color": "$primaryLabel",
                "text-halo-color": "$labelHalo",
                "text-halo-width": 1.8
              }
            }
          ]
        }
        """.trimIndent()
    }
}
