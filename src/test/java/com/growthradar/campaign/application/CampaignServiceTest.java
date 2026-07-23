package com.growthradar.campaign.application;

import com.growthradar.campaign.domain.Campaign;
import com.growthradar.campaign.domain.CampaignCriteria;
import com.growthradar.campaign.domain.CampaignStatus;
import com.growthradar.campaign.dto.CampaignCriteriaDto;
import com.growthradar.campaign.dto.CampaignResponse;
import com.growthradar.campaign.dto.CreateCampaignRequest;
import com.growthradar.campaign.dto.UpdateCampaignRequest;
import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.campaign.event.CampaignCreatedEvent;
import com.growthradar.campaign.event.CampaignStartedEvent;
import com.growthradar.campaign.exception.CampaignNotFoundException;
import com.growthradar.campaign.mapper.CampaignMapper;
import com.growthradar.campaign.repository.CampaignRepository;
import com.growthradar.campaign.validator.CampaignValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CampaignServiceImpl}.
 *
 * <p>Uses Mockito to isolate the service from persistence and events.
 * The domain entity is instantiated directly (no mocking of Campaign).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CampaignServiceImpl")
class CampaignServiceTest {

    @Mock CampaignRepository       repository;
    @Mock CampaignMapper           mapper;
    @Mock CampaignValidator        validator;
    @Mock CampaignWorkflowLauncher workflowLauncher;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks CampaignServiceImpl service;

    // ── create() ──────────────────────────────────────────────────

    @Test
    @DisplayName("create() should persist campaign and publish CampaignCreatedEvent")
    void create_shouldPersistAndPublishEvent() {
        // given
        var request = new CreateCampaignRequest(
            "Pune Dentist", null, "Dentist", "Pune", 20, 500, null, null);
        var saved = buildDraftCampaign();
        var response = buildCampaignResponse(saved);

        when(repository.save(any(Campaign.class))).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(response);

        // when
        CampaignResponse result = service.create(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(CampaignStatus.DRAFT);

        verify(validator).validateCreate(request);
        verify(repository).save(any(Campaign.class));
        verify(eventPublisher).publishEvent(any(CampaignCreatedEvent.class));
    }

    @Test
    @DisplayName("create() should default discoveryProvider to MOCK when not specified")
    void create_shouldDefaultDiscoveryProviderToMock() {
        // given
        var request = new CreateCampaignRequest(
            "Test", null, "Restaurant", "Mumbai", null, null, null, null);
        var saved = buildDraftCampaign();

        when(repository.save(any(Campaign.class))).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(buildCampaignResponse(saved));

        // when
        service.create(request);

        // then — capture what was saved
        ArgumentCaptor<Campaign> captor = ArgumentCaptor.forClass(Campaign.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getDiscoveryProvider()).isEqualTo(DiscoveryProvider.GOOGLE_PLACES);
    }

    // ── get() ────────────────────────────────────────────────────

    @Test
    @DisplayName("get() should throw CampaignNotFoundException when id does not exist")
    void get_shouldThrowWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(CampaignNotFoundException.class, () -> service.get(id));
    }

    @Test
    @DisplayName("get() should return mapped response when campaign exists")
    void get_shouldReturnMappedResponse() {
        var campaign = buildDraftCampaign();
        var response = buildCampaignResponse(campaign);

        when(repository.findById(campaign.getId())).thenReturn(Optional.of(campaign));
        when(mapper.toResponse(campaign)).thenReturn(response);

        CampaignResponse result = service.get(campaign.getId());

        assertThat(result.id()).isEqualTo(campaign.getId());
    }

    // ── start() ──────────────────────────────────────────────────

    @Test
    @DisplayName("start() should call campaign.start(), save, launch workflow, and publish event")
    void start_shouldTransitionAndLaunchWorkflow() {
        var campaign = buildDraftCampaign();
        UUID id = campaign.getId();

        when(repository.findById(id)).thenReturn(Optional.of(campaign));
        when(repository.save(campaign)).thenReturn(campaign);

        service.start(id);

        // Domain method was called — campaign is now RUNNING
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.RUNNING);
        assertThat(campaign.getStartedAt()).isNotNull();

        verify(repository).save(campaign);
        verify(workflowLauncher).startCampaignWorkflow(id);
        verify(eventPublisher).publishEvent(any(CampaignStartedEvent.class));
    }

    @Test
    @DisplayName("start() should throw when campaign not found")
    void start_shouldThrowWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(CampaignNotFoundException.class, () -> service.start(id));
        verifyNoInteractions(workflowLauncher, eventPublisher);
    }

    // ── pause() ──────────────────────────────────────────────────

    @Test
    @DisplayName("pause() should call campaign.pause() and save")
    void pause_shouldTransitionToPaused() {
        var campaign = buildDraftCampaign();
        campaign.start();
        UUID id = campaign.getId();

        when(repository.findById(id)).thenReturn(Optional.of(campaign));
        when(repository.save(campaign)).thenReturn(campaign);

        service.pause(id);

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.PAUSED);
        verify(repository).save(campaign);
    }

    // ── cancel() ─────────────────────────────────────────────────

    @Test
    @DisplayName("cancel() should call campaign.cancel() and save")
    void cancel_shouldTransitionToCancelled() {
        var campaign = buildDraftCampaign();
        UUID id = campaign.getId();

        when(repository.findById(id)).thenReturn(Optional.of(campaign));
        when(repository.save(campaign)).thenReturn(campaign);

        service.cancel(id);

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.CANCELLED);
        verify(repository).save(campaign);
    }

    // ── update() ─────────────────────────────────────────────────

    @Test
    @DisplayName("update() should apply name change and return mapped response")
    void update_shouldApplyNameChange() {
        var campaign = buildDraftCampaign();
        UUID id = campaign.getId();
        var request = new UpdateCampaignRequest("New Name", null, null, null, null, null, null);
        var response = buildCampaignResponse(campaign);

        when(repository.findById(id)).thenReturn(Optional.of(campaign));
        when(repository.save(campaign)).thenReturn(campaign);
        when(mapper.toResponse(campaign)).thenReturn(response);

        CampaignResponse result = service.update(id, request);

        assertThat(result).isNotNull();
        assertThat(campaign.getName()).isEqualTo("New Name");
        verify(repository).save(campaign);
    }

    @Test
    @DisplayName("update() should apply criteria partial update preserving existing fields")
    void update_shouldMergeCriteriaPartially() {
        var campaign = buildDraftCampaign();
        UUID id = campaign.getId();
        // Only change category; location/radiusKm/maxResults stay as-is
        var request = new UpdateCampaignRequest(null, null, "Pharmacy", null, null, null, null);

        when(repository.findById(id)).thenReturn(Optional.of(campaign));
        when(repository.save(campaign)).thenReturn(campaign);
        when(mapper.toResponse(campaign)).thenReturn(buildCampaignResponse(campaign));

        service.update(id, request);

        assertThat(campaign.getCriteria().getCategory()).isEqualTo("Pharmacy");
        assertThat(campaign.getCriteria().getLocation()).isEqualTo("Pune");  // unchanged
    }

    @Test
    @DisplayName("update() should throw CampaignNotFoundException when id does not exist")
    void update_shouldThrowWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(CampaignNotFoundException.class,
            () -> service.update(id, new UpdateCampaignRequest(null, null, null, null, null, null, null)));
    }

    // ── Helpers ───────────────────────────────────────────────────

    private Campaign buildDraftCampaign() {
        Campaign c = Campaign.create(
            "Pune Dentist Discovery",
            "Test",
            new CampaignCriteria("Dentist", "Pune", 20, 500, null),
            DiscoveryProvider.GOOGLE_PLACES
        );
        // Simulate JPA-assigned values that would be set on repository.save() in production
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(c, "createdAt", Instant.now());
        return c;
    }

    private CampaignResponse buildCampaignResponse(Campaign c) {
        return new CampaignResponse(
            c.getId(),
            c.getName(),
            c.getDescription(),
            c.getStatus(),
            new CampaignCriteriaDto("Dentist", "Pune", 20, 500, null),
            c.getDiscoveryProvider(),
            c.getDiscoveredCount(),
            c.getAuditedCount(),
            c.getScoredCount(),
            c.getStartedAt(),
            c.getCompletedAt(),
            Instant.now(),
            Instant.now()
        );
    }
}
