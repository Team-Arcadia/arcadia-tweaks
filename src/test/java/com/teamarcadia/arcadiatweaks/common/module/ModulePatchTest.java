package com.teamarcadia.arcadiatweaks.common.module;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author vyrriox
 */
class ModulePatchTest {

    private static final ModulePatch PATCH = ModulePatch.CRABBERS_DELIGHT;

    private final List<LogEvent> logged = new ArrayList<>();
    private final Logger logger = (Logger) LogManager.getLogger(ArcadiaTweaks.LOGGER.getName());
    private final AbstractAppender appender = new AbstractAppender("module-patch-test", null, null, false, Property.EMPTY_ARRAY) {
        @Override
        public void append(LogEvent event) {
            logged.add(event.toImmutable());
        }
    };

    @BeforeEach
    void listen() {
        PATCH.resetFailure();
        PATCH.recognized();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void stopListening() {
        logger.removeAppender(appender);
        PATCH.resetFailure();
        PATCH.recognized();
    }

    @Test
    void aFailureTurnsThePatchOffAndIsLoggedOnceWithItsCause() {
        final IllegalStateException cause = new IllegalStateException("first");
        PATCH.fail("looking for tackle boxes", cause);
        PATCH.fail("looking for tackle boxes", new IllegalStateException("second"));

        assertTrue(PATCH.failed());
        assertFalse(PATCH.enabled());
        assertEquals(PatchState.FAILED, PATCH.state());
        assertEquals(1, logged.size());
        assertEquals(Level.ERROR, logged.getFirst().getLevel());
        assertSame(cause, logged.getFirst().getThrown());
    }

    @Test
    void anUnrecognizedModIsLoggedOnce() {
        PATCH.unrecognized(List.of("TackleBoxProximity.find"));
        PATCH.unrecognized(List.of("TackleBoxProximity.find"));

        assertFalse(PATCH.enabled());
        assertEquals(PatchState.UNRECOGNIZED, PATCH.state());
        assertEquals(1, logged.size());
        assertTrue(logged.getFirst().getMessage().getFormattedMessage().contains("TackleBoxProximity.find"));
    }

    @Test
    void aMissingModIsSilent() {
        PATCH.modAbsent();

        assertFalse(PATCH.enabled());
        assertEquals(PatchState.MOD_ABSENT, PATCH.state());
        assertEquals(List.of(), logged);
    }
}
