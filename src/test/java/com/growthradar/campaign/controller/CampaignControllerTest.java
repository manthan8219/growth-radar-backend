package com.growthradar.campaign.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growthradar.campaign.application.CampaignService;
import com.growthradar.campaign.domain.CampaignStatus;
import com.growthradar.campaign.dto.CampaignCriteriaDto;
import com.growthradar.campaign.dto.CampaignResponse;
import com.growthradar.campaign.dto.CreateCampaignRequest;
import com.growthradar.campaign.dto.UpdateCampaignRequest;
import com.growthradar.campaign.exception.CampaignNotFoundException;
import com.growthradar.campaign.exception.InvalidCampaignStateException;
import com.growthradar.configuration.SecurityConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Slice test for {@link CampaignController}.
 *
 * <p>Uses {@code @WebMvcTest} to load only the web layer — no Spring Data,
 * no Temporal, no database. {@link CampaignService} is fully mocked.
 *
 * <p>Verifies: HTTP status codes, response structure, validation errors.
 */
@WebMvcTest(CampaignController.class)
@Import(SecurityConfiguration.class)  // loads permitAll() chain; avoids HTTP-Basic 401
@DisplayName("CampaignController")
class CampaignControllerTest {

    @Autowired MockMvc       mockMvc;
    @Autowired ObjectMapper  objectMapper;

    @MockBean CampaignService campaignService;

    // ── POST /campaigns ───────────────────────────────────────────

    @Test
    @DisplayName("POST /campaigns → 201 with valid request")
    void createCampaign_shouldReturn201() throws Exception {
        var request  = validCreateRequest();
        var response = buildResponse();

        when(campaignService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/campaigns")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("DRAFT"));
    }

    @Test
    @DisplayName("POST /campaigns → 400 when name is blank")
    void createCampaign_shouldReturn400WhenNameBlank() throws Exception {
        var request = new CreateCampaignRequest("", null, "Dentist", "Pune", 20, 500, null, null);

        mockMvc.perform(post("/api/v1/campaigns")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /campaigns → 400 when category is blank")
    void createCampaign_shouldReturn400WhenCategoryBlank() throws Exception {
        var request = new CreateCampaignRequest("Pune Dentist", null, "", "Pune", 20, 500, null, null);

        mockMvc.perform(post("/api/v1/campaigns")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    // ── GET /campaigns/{id} ───────────────────────────────────────

    @Test
    @DisplayName("GET /campaigns/{id} → 200 when found")
    void getCampaign_shouldReturn200() throws Exception {
        var response = buildResponse();
        when(campaignService.get(response.id())).thenReturn(response);

        mockMvc.perform(get("/api/v1/campaigns/{id}", response.id()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(response.id().toString()));
    }

    @Test
    @DisplayName("GET /campaigns/{id} → 404 when not found")
    void getCampaign_shouldReturn404WhenNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(campaignService.get(id)).thenThrow(new CampaignNotFoundException(id));

        mockMvc.perform(get("/api/v1/campaigns/{id}", id))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false));
    }

    // ── GET /campaigns ────────────────────────────────────────────

    @Test
    @DisplayName("GET /campaigns → 200 with list")
    void getAllCampaigns_shouldReturn200() throws Exception {
        when(campaignService.getAllSummaries()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/campaigns"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray());
    }

    // ── PUT /campaigns/{id} ───────────────────────────────────────

    @Test
    @DisplayName("PUT /campaigns/{id} → 200 when valid update")
    void updateCampaign_shouldReturn200() throws Exception {
        var response = buildResponse();
        var request  = new UpdateCampaignRequest("New Name", null, null, null, null, null, null);

        when(campaignService.update(any(), any())).thenReturn(response);

        mockMvc.perform(put("/api/v1/campaigns/{id}", response.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("PUT /campaigns/{id} → 409 when campaign not in DRAFT state")
    void updateCampaign_shouldReturn409WhenNotDraft() throws Exception {
        UUID id      = UUID.randomUUID();
        var  request = new UpdateCampaignRequest("New Name", null, null, null, null, null, null);

        when(campaignService.update(any(), any()))
            .thenThrow(new InvalidCampaignStateException(CampaignStatus.RUNNING, "update name"));

        mockMvc.perform(put("/api/v1/campaigns/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("PUT /campaigns/{id} → 400 when name too short")
    void updateCampaign_shouldReturn400WhenNameTooShort() throws Exception {
        UUID id      = UUID.randomUUID();
        var  request = new UpdateCampaignRequest("X", null, null, null, null, null, null);

        mockMvc.perform(put("/api/v1/campaigns/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    // ── POST /campaigns/{id}/start ────────────────────────────────

    @Test
    @DisplayName("POST /campaigns/{id}/start → 204 on success")
    void startCampaign_shouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(campaignService).start(id);

        mockMvc.perform(post("/api/v1/campaigns/{id}/start", id))
            .andExpect(status().isNoContent());
    }

    // ── POST /campaigns/{id}/pause ────────────────────────────────

    @Test
    @DisplayName("POST /campaigns/{id}/pause → 204 on success")
    void pauseCampaign_shouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(campaignService).pause(id);

        mockMvc.perform(post("/api/v1/campaigns/{id}/pause", id))
            .andExpect(status().isNoContent());
    }

    // ── POST /campaigns/{id}/cancel ───────────────────────────────

    @Test
    @DisplayName("POST /campaigns/{id}/cancel → 204 on success")
    void cancelCampaign_shouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(campaignService).cancel(id);

        mockMvc.perform(post("/api/v1/campaigns/{id}/cancel", id))
            .andExpect(status().isNoContent());
    }

    // ── Helpers ───────────────────────────────────────────────────

    private CreateCampaignRequest validCreateRequest() {
        return new CreateCampaignRequest(
            "Pune Dentist Discovery", "Test", "Dentist", "Pune", 20, 500, null, null);
    }

    private CampaignResponse buildResponse() {
        return new CampaignResponse(
            UUID.randomUUID(),
            "Pune Dentist Discovery",
            "Test",
            CampaignStatus.DRAFT,
            new CampaignCriteriaDto("Dentist", "Pune", 20, 500, null),
            null,
            0, 0, 0,
            null, null,
            Instant.now(), Instant.now()
        );
    }
}
