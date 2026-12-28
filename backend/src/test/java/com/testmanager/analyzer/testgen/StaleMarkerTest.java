package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import com.testmanager.analyzer.ontology.OntologyActions;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.testgen.service.StaleMarker;
import com.testmanager.analyzer.userflow.FlowConfirmedEvent;

class StaleMarkerTest {

    private final TestSpecMapper mapper = mock(TestSpecMapper.class);
    private final OntologyActions actions = mock(OntologyActions.class);
    private final StaleMarker marker = new StaleMarker(mapper, actions, mock(PlatformTransactionManager.class));
    private final FlowConfirmedEvent event = new FlowConfirmedEvent("sys", "hash", 7, 2, "userA");

    @Test
    void markedScenariosAreRecorded() {
        when(mapper.markStale("sys", "hash", 7)).thenReturn(2);
        marker.onConfirmed(event);
        verify(actions).record(eq("ACT-02"), eq("MARK_STALE"), eq("sys"), eq("userA"), any(), any(), anyString(), eq("SUCCESS"), any());
    }

    @Test
    void aFlowWithoutScenariosLeavesNoRecord() {
        marker.onConfirmed(event);
        verify(actions, never()).record(any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    /** The flow stays confirmed whatever happens here. */
    @Test
    void aFailureIsRecordedAndGoesNoFurther() {
        when(mapper.markStale(anyString(), anyString(), anyLong())).thenThrow(new IllegalStateException("x"));
        doThrow(new IllegalStateException("log")).when(actions).record(any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertThatCode(() -> marker.onConfirmed(event)).doesNotThrowAnyException();
        verify(actions).record(eq("ACT-02"), any(), any(), any(), any(), any(), any(), eq("FAILED"), any());
    }
}
