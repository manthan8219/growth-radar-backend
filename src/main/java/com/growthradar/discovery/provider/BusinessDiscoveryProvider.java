package com.growthradar.discovery.provider;

import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.discovery.dto.DiscoveredBusiness;
import com.growthradar.discovery.dto.DiscoveryRequest;

import java.util.List;

/**
 * SPI (service-provider interface) for business discovery providers.
 *
 * <h2>Adding a new provider</h2>
 * <ol>
 *   <li>Add a value to {@link DiscoveryProvider} enum.</li>
 *   <li>Create a class in this package that implements {@code BusinessDiscoveryProvider}.</li>
 *   <li>Annotate it with {@code @Component} — Spring will auto-register it.</li>
 *   <li>Implement {@link #isAvailable()} to gate on config (API keys, files, etc.).</li>
 *   <li>Implement {@link #discover(DiscoveryRequest)} to return the discovered businesses.</li>
 * </ol>
 *
 * <p>The {@link com.growthradar.discovery.service.DiscoveryServiceImpl} collects all
 * {@code @Component} implementations via Spring's dependency injection and runs every
 * available provider in parallel for each campaign.
 */
public interface BusinessDiscoveryProvider {

    /**
     * The enum value this provider corresponds to.
     * Used for logging and result attribution.
     */
    DiscoveryProvider providerType();

    /**
     * Returns {@code true} if this provider is ready to run.
     *
     * <p>Typical gates:
     * <ul>
     *   <li>API key is configured (Google Places)</li>
     *   <li>Base directory exists (CSV)</li>
     *   <li>Always true (Mock)</li>
     * </ul>
     */
    boolean isAvailable();

    /**
     * Runs discovery and returns the list of discovered businesses.
     *
     * <p>Implementations should:
     * <ul>
     *   <li>Honour {@code request.maxResults()} — do not return more than asked</li>
     *   <li>Set {@link DiscoveredBusiness#externalId()} to a stable, unique ID
     *       so the service layer can deduplicate across providers</li>
     *   <li>Set {@link DiscoveredBusiness#sourceProvider()} to {@link #providerType()}.name()</li>
     *   <li>Throw {@link com.growthradar.discovery.exception.DiscoveryException} on
     *       unrecoverable errors — other providers will still run</li>
     * </ul>
     *
     * @param request discovery parameters built from the campaign's criteria
     * @return list of discovered businesses; never null, may be empty
     */
    List<DiscoveredBusiness> discover(DiscoveryRequest request);
}
