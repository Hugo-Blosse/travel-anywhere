package com.sabre.profilesui.qa;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


public final class UiMockData {

    private UiMockData() {
    }

    public static final String UNKNOWN_CATEGORY = "UNKNOWN";

    private static final Map<String, String> GEO_BODIES = Map.of(
            "HOTEL", """
                    {"GeoSearchRS":{"GeoSearchResults":{"GeoSearchResult":[
                      {"Id":"H1","Name":"Grand Hotel","Distance":1.2,"Street":"Rynek 1","City":"Krakow","Country":"PL","Latitude":50.06,"Longitude":19.91}
                    ]}}}""",
            "AIR", """
                    {"GeoSearchRS":{"GeoSearchResults":{"GeoSearchResult":[
                      {"Id":"A1","Name":"Krakow Airport","Distance":11.5,"Street":"Kapitana Medweckiego 1","City":"Balice","Country":"PL","Latitude":50.07,"Longitude":19.78}
                    ]}}}""",
            "RAIL", """
                    {"GeoSearchRS":{"GeoSearchResults":{"GeoSearchResult":[
                      {"Id":"R1","Name":"Krakow Glowny","Distance":2.0,"Street":"Pawia 5","City":"Krakow","Country":"PL","Latitude":50.06,"Longitude":19.94}
                    ]}}}""",
            "CAR", """
                    {"GeoSearchRS":{"GeoSearchResults":{"GeoSearchResult":[
                      {"Id":"C1","Name":"Fast Car Rental","Distance":0.8,"Street":"Krakowska 10","City":"Krakow","Country":"PL","Latitude":50.05,"Longitude":19.93}
                    ]}}}"""
    );

    public static final String EMPTY_GEO_BODY =
            "{\"GeoSearchRS\":{\"GeoSearchResults\":{\"GeoSearchResult\":[]}}}";

    public static final String HOTEL_DESCRIPTIVE_INFO = """
            {"GetHotelDescriptiveInfoRS":{"HotelDescriptiveInfos":{"HotelDescriptiveInfo":{
              "HotelInfo":{"HotelName":"Mocked Hotel"},
              "LocationInfo":{"Address":{"CityName":{"value":"Krakow"},"AddressLine1":"Main 1"},"Contact":{"Phone":"123456789"}},
              "Descriptions":{"Description":[{"Text":{"value":"Nice hotel"}}]},
              "Amenities":{"Amenity":[{"Code":"1","Description":"WiFi"}]}
            }}}}""";

    public static final String UNAUTHORIZED_BODY = "{\"error\":\"Unauthorized\"}";
    public static final String INTERNAL_ERROR_BODY = "{\"message\":\"Internal Server Error\"}";

    public static String geoBodyFor(String category) {
        return GEO_BODIES.get(category);
    }

    public static String categoryFrom(String postData) {
        if (postData == null || postData.isBlank()) {
            return UNKNOWN_CATEGORY;
        }
        try {
            String found = findCategory(JsonParser.parseString(postData));
            return found != null && GEO_BODIES.containsKey(found) ? found : UNKNOWN_CATEGORY;
        } catch (RuntimeException e) {
            return UNKNOWN_CATEGORY;
        }
    }

    public static List<String> primitiveValues(String postData) {
        List<String> values = new ArrayList<>();
        if (postData == null || postData.isBlank()) {
            return values;
        }
        try {
            collectPrimitives(JsonParser.parseString(postData), values);
        } catch (RuntimeException e) {
            values.clear();
        }
        return values;
    }

    private static void collectPrimitives(JsonElement element, List<String> out) {
        if (element.isJsonPrimitive()) {
            out.add(element.getAsString());
        } else if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                collectPrimitives(entry.getValue(), out);
            }
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                collectPrimitives(item, out);
            }
        }
    }

    private static String findCategory(JsonElement element) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("Category") && object.get("Category").isJsonPrimitive()) {
                return object.get("Category").getAsString();
            }
            for (var entry : object.entrySet()) {
                String nested = findCategory(entry.getValue());
                if (nested != null) {
                    return nested;
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                String nested = findCategory(item);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }
}

