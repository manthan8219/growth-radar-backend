package com.growthradar.campaign.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * Value object that encapsulates the discovery search criteria for a Campaign.
 *
 * <p>Immutable after creation. JPA maps this directly into the {@code campaign} table
 * via {@code @Embedded} — no separate table required.
 *
 * <p>Example: category="Dentist", location="Pune", radiusKm=20, maxResults=500
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // required by JPA; not for business use
public class CampaignCriteria {

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "location", nullable = false, length = 255)
    private String location;

    /**
     * Search radius in kilometres. Optional — providers that do not support
     * radius-based search may ignore this value.
     */
    @Column(name = "radius_km")
    private Integer radiusKm;

    /**
     * Maximum number of businesses to discover. Maps to the {@code max_businesses}
     * column in the campaign table.
     */
    @Column(name = "max_businesses")
    private Integer maxResults;

    /**
     * Optional free-text keyword to narrow the search within the category.
     * Example: category="IT Services", searchQuery="React developers"
     */
    @Column(name = "search_query", length = 255)
    private String searchQuery;

    /**
     * Creates a new {@code CampaignCriteria}.
     *
     * @param category    business category to search for (e.g. "Dentist")
     * @param location    city, region, or address to search within (e.g. "Pune")
     * @param radiusKm    optional search radius in kilometres
     * @param maxResults  optional cap on the number of results
     * @param searchQuery optional keyword to narrow the search (e.g. "React developers")
     */
    public CampaignCriteria(String category, String location, Integer radiusKm, Integer maxResults, String searchQuery) {
        this.category    = Objects.requireNonNull(category, "CampaignCriteria.category must not be null");
        this.location    = Objects.requireNonNull(location, "CampaignCriteria.location must not be null");
        this.radiusKm    = radiusKm;
        this.maxResults  = maxResults;
        this.searchQuery = searchQuery;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CampaignCriteria other)) return false;
        return Objects.equals(category, other.category)
            && Objects.equals(location, other.location)
            && Objects.equals(radiusKm, other.radiusKm)
            && Objects.equals(maxResults, other.maxResults)
            && Objects.equals(searchQuery, other.searchQuery);
    }

    @Override
    public int hashCode() {
        return Objects.hash(category, location, radiusKm, maxResults, searchQuery);
    }

    @Override
    public String toString() {
        return "CampaignCriteria{category='%s', location='%s', radiusKm=%d, maxResults=%d, searchQuery='%s'}"
            .formatted(category, location, radiusKm, maxResults, searchQuery);
    }
}
