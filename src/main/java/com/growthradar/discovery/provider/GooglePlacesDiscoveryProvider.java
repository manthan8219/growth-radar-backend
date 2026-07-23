package com.growthradar.discovery.provider;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.configuration.properties.AppProperties;
import com.growthradar.discovery.dto.DiscoveredBusiness;
import com.growthradar.discovery.dto.DiscoveryRequest;
import com.growthradar.discovery.exception.DiscoveryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Discovers businesses via the Google Places API (New / v1).
 *
 * <h2>Strategy</h2>
 * <ol>
 *   <li><strong>Geocode</strong> the location string → lat/lng via Geocoding API.</li>
 *   <li>If geocoding succeeds → <strong>Text Search with locationBias</strong>
 *       ({@code POST /places:searchText}) — supports pagination beyond 20 results.</li>
 *   <li>If geocoding fails → <strong>Text Search</strong> without location constraint.</li>
 * </ol>
 *
 * <h2>APIs required (enable in Google Cloud Console)</h2>
 * <ul>
 *   <li>Places API (New) — Text Search v1</li>
 *   <li>Geocoding API — location string → lat/lng</li>
 * </ul>
 *
 * <h2>Why Text Search instead of Nearby Search</h2>
 * Nearby Search (New) does not support pagination — max 20 results per call.
 * Text Search (New) supports {@code nextPageToken} pagination with no hard cap.
 *
 * <h2>Website URI</h2>
 * The new API returns {@code websiteUri} in search results when requested via
 * the field mask — no separate Place Details call needed during discovery.
 */
@Slf4j
@Component
public class GooglePlacesDiscoveryProvider implements BusinessDiscoveryProvider {

    private static final String PLACES_V1_BASE  = "https://places.googleapis.com/v1";
    private static final String FIELD_MASK       =
            "places.id,places.displayName,places.formattedAddress," +
            "places.location,places.rating,places.userRatingCount," +
            "places.types,places.websiteUri,places.nationalPhoneNumber";
    private static final int    MAX_PER_PAGE      = 20;
    private static final int    DEFAULT_RADIUS_M  = 5_000;
    private static final int    MAX_BIAS_RADIUS_M = 50_000; // Places API v1 locationBias cap

    private final String     apiKey;
    private final RestClient mapsClient;     // geocoding: maps.googleapis.com/maps/api
    private final RestClient placesClient;  // new Places v1: places.googleapis.com/v1

    public GooglePlacesDiscoveryProvider(AppProperties appProperties) {
        this.apiKey      = appProperties.discovery().googlePlaces().apiKey();
        this.mapsClient  = RestClient.builder()
                .baseUrl(appProperties.discovery().googlePlaces().baseUrl())
                .build();
        this.placesClient = RestClient.builder()
                .baseUrl(PLACES_V1_BASE)
                .defaultHeader("X-Goog-Api-Key",    apiKey != null ? apiKey : "")
                .defaultHeader("X-Goog-FieldMask",  FIELD_MASK)
                .build();
    }

    @Override
    public DiscoveryProvider providerType() {
        return DiscoveryProvider.GOOGLE_PLACES;
    }

    @Override
    public boolean isAvailable() {
        return apiKey != null && !apiKey.isBlank();
    }

    // ── Main entry point ─────────────────────────────────────────────────────

    @Override
    public List<DiscoveredBusiness> discover(DiscoveryRequest request) {
        String location = request.locations().isEmpty() ? "" : request.locations().get(0);
        String category = String.join(" ", request.keywords());
        int    limit    = request.maxResults();
        String query    = category + " in " + location;

        LatLng coords = geocodeLocation(location);

        if (coords != null) {
            int radiusM = request.radiusKm() != null
                    ? Math.min(request.radiusKm() * 1000, MAX_BIAS_RADIUS_M)
                    : DEFAULT_RADIUS_M;
            log.info("[GOOGLE_PLACES] Text search (location bias): query='{}' coords={},{} radius={}m limit={}",
                    query, coords.lat(), coords.lng(), radiusM, limit);
            return textSearchWithBias(query, coords, radiusM, limit);
        } else {
            log.warn("[GOOGLE_PLACES] Geocoding failed for '{}', using plain text search", location);
            return textSearch(query, limit);
        }
    }

    // ── Geocoding ────────────────────────────────────────────────────────────

    private LatLng geocodeLocation(String location) {
        try {
            GeocodeResponse response = mapsClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/geocode/json")
                            .queryParam("address", location)
                            .queryParam("key", apiKey)
                            .build())
                    .retrieve()
                    .body(GeocodeResponse.class);

            if (response == null || !"OK".equals(response.status())
                    || response.results() == null || response.results().isEmpty()) {
                log.warn("[GOOGLE_PLACES] Geocode status={} for '{}'",
                        response != null ? response.status() : "null", location);
                return null;
            }

            GeocodeResult.Geometry.Location loc =
                    response.results().get(0).geometry().location();
            log.debug("[GOOGLE_PLACES] Geocoded '{}' → {},{}", location, loc.lat(), loc.lng());
            return new LatLng(loc.lat(), loc.lng());

        } catch (Exception e) {
            log.warn("[GOOGLE_PLACES] Geocoding exception for '{}': {}", location, e.getMessage());
            return null;
        }
    }

    // ── Text Search with location bias (paginated) ───────────────────────────

    private List<DiscoveredBusiness> textSearchWithBias(String query, LatLng coords,
                                                         int radiusM, int limit) {
        List<DiscoveredBusiness> results = new ArrayList<>();
        String pageToken = null;

        do {
            int pageSize = Math.min(MAX_PER_PAGE, limit - results.size());
            Object body  = buildTextSearchBody(query, pageSize, coords, radiusM, pageToken);

            PlacesV1Response response = callTextSearch(body);
            if (response == null || response.places() == null || response.places().isEmpty()) break;

            for (PlaceV1 place : response.places()) {
                if (results.size() >= limit) break;
                results.add(toDiscoveredBusiness(place));
            }

            pageToken = response.nextPageToken();
            log.debug("[GOOGLE_PLACES] Page done: got {} so far, nextPageToken={}",
                    results.size(), pageToken != null ? "present" : "null");

        } while (pageToken != null && results.size() < limit);

        log.info("[GOOGLE_PLACES] Text search (bias) found {} businesses", results.size());
        return results;
    }

    private List<DiscoveredBusiness> textSearch(String query, int limit) {
        List<DiscoveredBusiness> results = new ArrayList<>();
        String pageToken = null;

        log.info("[GOOGLE_PLACES] Plain text search: query='{}'", query);

        do {
            int pageSize = Math.min(MAX_PER_PAGE, limit - results.size());
            Object body  = buildTextSearchBody(query, pageSize, null, 0, pageToken);

            PlacesV1Response response = callTextSearch(body);
            if (response == null || response.places() == null || response.places().isEmpty()) break;

            for (PlaceV1 place : response.places()) {
                if (results.size() >= limit) break;
                results.add(toDiscoveredBusiness(place));
            }

            pageToken = response.nextPageToken();

        } while (pageToken != null && results.size() < limit);

        log.info("[GOOGLE_PLACES] Plain text search found {} businesses", results.size());
        return results;
    }

    /**
     * Builds the request body map for {@code POST /places:searchText}.
     * Uses {@link Map} so Jackson only serialises non-null entries.
     */
    private Object buildTextSearchBody(String query, int maxResultCount,
                                        LatLng coords, int radiusM, String pageToken) {
        var body = new java.util.LinkedHashMap<String, Object>();
        body.put("textQuery",       query);
        body.put("maxResultCount",  maxResultCount);
        if (coords != null) {
            body.put("locationBias", Map.of(
                "circle", Map.of(
                    "center", Map.of("latitude", coords.lat(), "longitude", coords.lng()),
                    "radius",  (double) radiusM
                )
            ));
        }
        if (pageToken != null) body.put("pageToken", pageToken);
        return body;
    }

    private PlacesV1Response callTextSearch(Object body) {
        try {
            return placesClient.post()
                    .uri("/places:searchText")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(PlacesV1Response.class);
        } catch (Exception e) {
            throw new DiscoveryException("Google Places Text Search (v1) failed: " + e.getMessage(), e);
        }
    }

    // ── Mapping ──────────────────────────────────────────────────────────────

    private DiscoveredBusiness toDiscoveredBusiness(PlaceV1 place) {
        String name    = place.displayName() != null ? place.displayName().text() : null;
        String type    = primaryType(place);
        Double lat     = place.location() != null ? place.location().latitude()  : null;
        Double lng     = place.location() != null ? place.location().longitude() : null;
        return new DiscoveredBusiness(
                place.id(),
                name,
                type,
                place.nationalPhoneNumber(),
                null,           // email — not available from Places API
                place.websiteUri(),
                place.formattedAddress(),
                null,           // city — parsed from address in audit phase
                null,           // state
                null,           // country
                null,           // postalCode
                lat,
                lng,
                place.rating(),
                place.userRatingCount(),
                DiscoveryProvider.GOOGLE_PLACES.name()
        );
    }

    private String primaryType(PlaceV1 place) {
        if (place.types() == null || place.types().isEmpty()) return null;
        return place.types().get(0).replace('_', ' ');
    }

    // ── Internal value types ─────────────────────────────────────────────────

    record LatLng(double lat, double lng) {}

    // ── Geocoding API response model ─────────────────────────────────────────

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeocodeResponse(List<GeocodeResult> results, String status) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeocodeResult(Geometry geometry) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        record Geometry(Location location) {
            @JsonIgnoreProperties(ignoreUnknown = true)
            record Location(double lat, double lng) {}
        }
    }

    // ── Places API v1 response model ─────────────────────────────────────────

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlacesV1Response(
            List<PlaceV1> places,
            @JsonProperty("nextPageToken") String nextPageToken
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlaceV1(
            String       id,
            DisplayName  displayName,
            String       formattedAddress,
            LocationV1   location,
            Double       rating,
            Integer      userRatingCount,
            List<String> types,
            String       websiteUri,
            String       nationalPhoneNumber
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record DisplayName(String text, String languageCode) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LocationV1(Double latitude, Double longitude) {}
}
