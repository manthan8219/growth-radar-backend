package com.growthradar.campaign.domain;

import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.campaign.exception.InvalidCampaignStateException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for the Campaign aggregate root.
 *
 * <p>These tests verify domain behaviour in isolation — no Spring context,
 * no database, no mocks. Just pure Java object behaviour.
 */
@DisplayName("Campaign domain aggregate")
class CampaignTest {

    private Campaign campaign;

    @BeforeEach
    void setUp() {
        CampaignCriteria criteria = new CampaignCriteria("Dentist", "Pune", 20, 500, null);
        campaign = Campaign.create("Pune Dentist Discovery", "Test campaign", criteria, DiscoveryProvider.GOOGLE_PLACES);
    }

    // ── Factory / creation ─────────────────────────────────────────

    @Test
    @DisplayName("create() should initialise campaign in DRAFT status")
    void create_shouldInitialiseToDraft() {
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }

    @Test
    @DisplayName("create() should set name and criteria correctly")
    void create_shouldSetNameAndCriteria() {
        assertThat(campaign.getName()).isEqualTo("Pune Dentist Discovery");
        assertThat(campaign.getCriteria().getCategory()).isEqualTo("Dentist");
        assertThat(campaign.getCriteria().getLocation()).isEqualTo("Pune");
    }

    @Test
    @DisplayName("create() should initialise counters to zero")
    void create_shouldInitialiseCountersToZero() {
        assertThat(campaign.getDiscoveredCount()).isZero();
        assertThat(campaign.getAuditedCount()).isZero();
        assertThat(campaign.getScoredCount()).isZero();
    }

    @Test
    @DisplayName("create() should require non-null criteria")
    void create_shouldRejectNullCriteria() {
        assertThatNullPointerException()
            .isThrownBy(() -> Campaign.create("Test", null, null, DiscoveryProvider.GOOGLE_PLACES));
    }

    // ── start() ───────────────────────────────────────────────────

    @Test
    @DisplayName("start() should transition DRAFT → RUNNING")
    void start_shouldTransitionToRunning() {
        campaign.start();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.RUNNING);
    }

    @Test
    @DisplayName("start() should set startedAt timestamp")
    void start_shouldSetStartedAt() {
        campaign.start();

        assertThat(campaign.getStartedAt()).isNotNull();
    }

    @Test
    @DisplayName("start() should throw when campaign is already RUNNING")
    void start_shouldThrowWhenAlreadyRunning() {
        campaign.start();

        assertThrows(InvalidCampaignStateException.class, campaign::start);
    }

    @Test
    @DisplayName("start() should throw when campaign is COMPLETED")
    void start_shouldThrowWhenCompleted() {
        campaign.start();
        campaign.complete();

        assertThrows(InvalidCampaignStateException.class, campaign::start);
    }

    // ── pause() ───────────────────────────────────────────────────

    @Test
    @DisplayName("pause() should transition RUNNING → PAUSED")
    void pause_shouldTransitionToPaused() {
        campaign.start();
        campaign.pause();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.PAUSED);
    }

    @Test
    @DisplayName("pause() should throw when campaign is in DRAFT")
    void pause_shouldThrowWhenDraft() {
        assertThrows(InvalidCampaignStateException.class, campaign::pause);
    }

    // ── resume() ──────────────────────────────────────────────────

    @Test
    @DisplayName("resume() should transition PAUSED → RUNNING")
    void resume_shouldTransitionToRunning() {
        campaign.start();
        campaign.pause();
        campaign.resume();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.RUNNING);
    }

    // ── complete() ────────────────────────────────────────────────

    @Test
    @DisplayName("complete() should transition RUNNING → COMPLETED and set completedAt")
    void complete_shouldTransitionToCompleted() {
        campaign.start();
        campaign.complete();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.COMPLETED);
        assertThat(campaign.getCompletedAt()).isNotNull();
    }

    @Test
    @DisplayName("complete() should throw when campaign is in DRAFT")
    void complete_shouldThrowWhenDraft() {
        assertThrows(InvalidCampaignStateException.class, campaign::complete);
    }

    // ── cancel() ──────────────────────────────────────────────────

    @Test
    @DisplayName("cancel() should transition DRAFT → CANCELLED")
    void cancel_shouldTransitionFromDraft() {
        campaign.cancel();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.CANCELLED);
    }

    @Test
    @DisplayName("cancel() should transition RUNNING → CANCELLED")
    void cancel_shouldTransitionFromRunning() {
        campaign.start();
        campaign.cancel();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.CANCELLED);
        assertThat(campaign.getCompletedAt()).isNotNull();
    }

    @Test
    @DisplayName("cancel() should throw when campaign is already COMPLETED")
    void cancel_shouldThrowWhenCompleted() {
        campaign.start();
        campaign.complete();

        assertThrows(InvalidCampaignStateException.class, campaign::cancel);
    }

    // ── fail() ────────────────────────────────────────────────────

    @Test
    @DisplayName("fail() should transition RUNNING → FAILED")
    void fail_shouldTransitionToFailed() {
        campaign.start();
        campaign.fail();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.FAILED);
    }

    // ── Counters ──────────────────────────────────────────────────

    @Test
    @DisplayName("incrementDiscovered() should increase discoveredCount by 1")
    void incrementDiscovered_shouldIncreaseCount() {
        campaign.incrementDiscovered();
        campaign.incrementDiscovered();

        assertThat(campaign.getDiscoveredCount()).isEqualTo(2);
    }

    // ── Helper methods ────────────────────────────────────────────

    @Test
    @DisplayName("isEditable() should return true only in DRAFT state")
    void isEditable_shouldBeTrueOnlyInDraft() {
        assertThat(campaign.isEditable()).isTrue();

        campaign.start();
        assertThat(campaign.isEditable()).isFalse();
    }

    @Test
    @DisplayName("isActive() should return true when RUNNING or PAUSED")
    void isActive_shouldBeTrueWhenRunningOrPaused() {
        assertThat(campaign.isActive()).isFalse();

        campaign.start();
        assertThat(campaign.isActive()).isTrue();

        campaign.pause();
        assertThat(campaign.isActive()).isTrue();
    }
}
