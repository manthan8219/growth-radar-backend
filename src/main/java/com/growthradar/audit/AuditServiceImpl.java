package com.growthradar.audit;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.growthradar.business.entity.Business;
import com.growthradar.configuration.properties.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.UnsupportedMimeTypeException;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Probes the business website via HTTP, extracts rich signals, and produces
 * an opportunity score via {@link WebsiteAuditAnalyzer} (LLM or heuristic).
 *
 * <p>When a business has no website URL but has a Google Place ID, a Place Details
 * call is made first to retrieve the website URL (and phone) before auditing.
 */
@Slf4j
@Service
public class AuditServiceImpl implements AuditService {

    private static final int     TIMEOUT_MS    = 8_000;
    private static final String  USER_AGENT    = "Mozilla/5.0 (compatible; GrowthRadar-Audit/1.0)";
    private static final Pattern EMAIL_REGEX   = Pattern.compile(
            "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_REGEX   = Pattern.compile(
            "(?:\\+?\\d[\\s\\-.]?){7,14}\\d");

    private final WebsiteAuditAnalyzer analyzer;
    private final String               googleApiKey;
    private final RestClient           mapsClient;

    public AuditServiceImpl(WebsiteAuditAnalyzer analyzer, AppProperties appProperties) {
        this.analyzer     = analyzer;
        AppProperties.Discovery.GooglePlaces gp = appProperties.discovery() != null
                ? appProperties.discovery().googlePlaces() : null;
        this.googleApiKey = gp != null ? gp.apiKey() : null;
        // New Places API v1 — Place Details: GET /places/{id}
        this.mapsClient   = RestClient.builder()
                .baseUrl("https://places.googleapis.com/v1")
                .defaultHeader("X-Goog-Api-Key", googleApiKey != null ? googleApiKey : "")
                .build();
    }

    @Override
    public AuditResult audit(Business business) {
        String url = business.getWebsiteUrl();

        // ── Enrich from Google Place Details if no website URL ────────────────
        String placeId = business.getGooglePlaceId() != null
                ? business.getGooglePlaceId() : business.getExternalId();
        if ((url == null || url.isBlank())
                && placeId != null
                && googleApiKey != null && !googleApiKey.isBlank()) {
            PlaceDetails details = fetchPlaceDetails(placeId);
            if (details != null) {
                if (details.website() != null && !details.website().isBlank()) {
                    url = details.website();
                    business.setWebsiteUrl(url);
                    log.info("[AUDIT] Enriched website URL from Place Details (placeId={}) for business {}: {}",
                            placeId, business.getId(), url);
                }
                if (business.getPhone() == null && details.phone() != null) {
                    business.setPhone(details.phone());
                }
            }
        }

        if (url == null || url.isBlank()) {
            log.debug("[AUDIT] Business {} has no website URL", business.getId());
            return AuditResult.noWebsite();
        }

        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        log.debug("[AUDIT] Probing {} for business {}", url, business.getId());

        try {
            Document doc = Jsoup.connect(url)
                    .userAgent(USER_AGENT)
                    .timeout(TIMEOUT_MS)
                    .followRedirects(true)
                    .ignoreHttpErrors(false)
                    .get();

            String finalUrl   = doc.location();
            String title      = doc.title();
            String email      = extractEmail(doc, business.getEmail());
            WebsiteSignals signals = extractSignals(doc, finalUrl);
            AuditScore score  = analyzer.analyze(business, "LIVE", signals);

            log.debug("[AUDIT] Business {} — LIVE, score={}, tier={}", business.getId(), score.score(), score.tier());
            return AuditResult.live(title, email, signals, score);

        } catch (UnsupportedMimeTypeException e) {
            log.debug("[AUDIT] Business {} — LIVE (non-HTML: {})", business.getId(), e.getMimeType());
            AuditScore score = analyzer.analyze(business, "LIVE",
                    new WebsiteSignals(url.startsWith("https"), false, false, false, false, false, List.of(), null, ""));
            return AuditResult.live(null, null,
                    new WebsiteSignals(url.startsWith("https"), false, false, false, false, false, List.of(), null, ""),
                    score);

        } catch (HttpStatusException e) {
            log.debug("[AUDIT] Business {} — DEAD (HTTP {})", business.getId(), e.getStatusCode());
            return AuditResult.dead();

        } catch (SocketTimeoutException e) {
            log.debug("[AUDIT] Business {} — TIMEOUT", business.getId());
            return AuditResult.timeout();

        } catch (IOException e) {
            log.debug("[AUDIT] Business {} — ERROR: {}", business.getId(), e.getMessage());
            return AuditResult.error();
        }
    }

    // ── Google Place Details ──────────────────────────────────────────────────

    private PlaceDetails fetchPlaceDetails(String placeId) {
        try {
            // New Places API v1: GET /places/{id} with X-Goog-FieldMask header
            PlaceDetails details = mapsClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/places/{id}").build(placeId))
                    .header("X-Goog-FieldMask", "websiteUri,nationalPhoneNumber")
                    .retrieve()
                    .body(PlaceDetails.class);

            if (details == null) {
                log.debug("[AUDIT] Place Details returned null for placeId={}", placeId);
                return null;
            }
            return details;
        } catch (Exception e) {
            log.warn("[AUDIT] Place Details call failed for placeId={}: {}", placeId, e.getMessage());
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlaceDetails(String websiteUri, String nationalPhoneNumber) {
        String website() { return websiteUri; }
        String phone()   { return nationalPhoneNumber; }
    }

    // ── Signal extraction ─────────────────────────────────────────────────────

    private WebsiteSignals extractSignals(Document doc, String finalUrl) {
        String html = doc.html();

        boolean https        = finalUrl != null && finalUrl.startsWith("https://");
        boolean metaDesc     = !doc.select("meta[name=description][content]").isEmpty()
                               && !doc.select("meta[name=description]").attr("content").isBlank();
        boolean hasH1        = !doc.select("h1").isEmpty();
        boolean hasPhone     = hasPhoneOnPage(doc);
        boolean hasForm      = hasContactForm(doc);
        boolean hasAnalytics = html.contains("gtag(") || html.contains("\"UA-") || html.contains("\"G-")
                               || html.contains("googletagmanager.com") || html.contains("_gaq");
        List<String> social  = extractSocialPlatforms(doc);
        String cms           = detectCms(doc, html);
        String excerpt       = doc.body() != null
                ? doc.body().text().replaceAll("\\s+", " ").trim() : "";
        if (excerpt.length() > 1500) excerpt = excerpt.substring(0, 1500);

        return new WebsiteSignals(https, metaDesc, hasH1, hasPhone, hasForm, hasAnalytics, social, cms, excerpt);
    }

    private boolean hasPhoneOnPage(Document doc) {
        if (!doc.select("a[href^=tel:]").isEmpty()) return true;
        String text = doc.body() != null ? doc.body().text() : "";
        return PHONE_REGEX.matcher(text).find();
    }

    private boolean hasContactForm(Document doc) {
        Elements forms = doc.select("form");
        for (Element form : forms) {
            if (!form.select("input[type=email], input[name*=email i], input[name*=contact i], textarea").isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private List<String> extractSocialPlatforms(Document doc) {
        List<String> found = new ArrayList<>();
        Elements links = doc.select("a[href]");
        String[] platforms = {"facebook", "instagram", "twitter", "x.com", "linkedin", "whatsapp", "youtube", "tiktok"};
        String[] labels    = {"Facebook", "Instagram", "Twitter", "Twitter", "LinkedIn", "WhatsApp", "YouTube", "TikTok"};
        for (Element link : links) {
            String href = link.attr("href").toLowerCase();
            for (int i = 0; i < platforms.length; i++) {
                if (href.contains(platforms[i]) && !found.contains(labels[i])) {
                    found.add(labels[i]);
                }
            }
        }
        return found;
    }

    private String detectCms(Document doc, String html) {
        String generator = doc.select("meta[name=generator]").attr("content");
        if (!generator.isBlank()) {
            if (generator.toLowerCase().contains("wordpress"))  return "WordPress";
            if (generator.toLowerCase().contains("joomla"))     return "Joomla";
            if (generator.toLowerCase().contains("drupal"))     return "Drupal";
            if (generator.toLowerCase().contains("wix"))        return "Wix";
            if (generator.toLowerCase().contains("squarespace")) return "Squarespace";
            return generator;
        }
        if (html.contains("wp-content/") || html.contains("wp-includes/")) return "WordPress";
        if (html.contains("cdn.shopify.com"))                               return "Shopify";
        if (html.contains("static.wixstatic.com"))                          return "Wix";
        if (html.contains("assets.squarespace.com"))                        return "Squarespace";
        if (html.contains("webflow.io") || html.contains("webflow.com"))    return "Webflow";
        if (html.contains("ghost.io") || html.contains("ghost-theme"))      return "Ghost";
        return null;
    }

    // ── Email extraction ──────────────────────────────────────────────────────

    private String extractEmail(Document doc, String existingEmail) {
        if (existingEmail != null && !existingEmail.isBlank()) return null;

        Elements mailtoLinks = doc.select("a[href^=mailto:]");
        if (!mailtoLinks.isEmpty()) {
            String href  = mailtoLinks.first().attr("href").replace("mailto:", "").trim();
            String email = href.split("[?&]")[0].trim();
            if (isValidEmail(email)) return email;
        }

        String bodyText = doc.body() != null ? doc.body().text() : "";
        var matcher = EMAIL_REGEX.matcher(bodyText);
        while (matcher.find()) {
            String candidate = matcher.group();
            if (isValidEmail(candidate)
                    && !candidate.matches(".*\\.(png|jpg|gif|svg|webp|woff)$")
                    && !candidate.contains("example.com")
                    && !candidate.contains("sentry.io")
                    && !candidate.contains("yourdomain")) {
                return candidate;
            }
        }
        return null;
    }

    private boolean isValidEmail(String s) {
        return s != null && s.contains("@") && s.contains(".") && s.length() <= 254;
    }
}
