package com.srms;

import com.srms.enums.RequestStatus;
import com.srms.exception.BusinessRuleException;
import com.srms.validation.WorkflowTransitionValidator;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class WorkflowTransitionValidatorTest {

    private final WorkflowTransitionValidator validator = new WorkflowTransitionValidator();

    @Test
    void seedPasswordHashMatches() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        assertTrue(encoder.matches(
                "Password@123",
                "$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu"));
    }

    @Test
    void allowsExpectedLifecycleTransitions() {
        assertTrue(validator.isValidTransition(RequestStatus.NEW, RequestStatus.OPEN));
        assertTrue(validator.isValidTransition(RequestStatus.NEW, RequestStatus.ASSIGNED));
        assertTrue(validator.isValidTransition(RequestStatus.OPEN, RequestStatus.ASSIGNED));
        assertTrue(validator.isValidTransition(RequestStatus.ASSIGNED, RequestStatus.IN_PROGRESS));
        assertTrue(validator.isValidTransition(RequestStatus.IN_PROGRESS, RequestStatus.ON_HOLD));
        assertTrue(validator.isValidTransition(RequestStatus.ON_HOLD, RequestStatus.IN_PROGRESS));
        assertTrue(validator.isValidTransition(RequestStatus.IN_PROGRESS, RequestStatus.RESOLVED));
        assertTrue(validator.isValidTransition(RequestStatus.RESOLVED, RequestStatus.CLOSED));
        assertTrue(validator.isValidTransition(RequestStatus.RESOLVED, RequestStatus.IN_PROGRESS));
        assertTrue(validator.isValidTransition(RequestStatus.CLOSED, RequestStatus.ARCHIVED));
    }

    @Test
    void rejectsArbitraryInvalidTransitions() {
        assertFalse(validator.isValidTransition(RequestStatus.NEW, RequestStatus.CLOSED));
        assertFalse(validator.isValidTransition(RequestStatus.NEW, RequestStatus.RESOLVED));
        assertFalse(validator.isValidTransition(RequestStatus.OPEN, RequestStatus.RESOLVED));
        assertFalse(validator.isValidTransition(RequestStatus.ARCHIVED, RequestStatus.OPEN));
        assertFalse(validator.isValidTransition(RequestStatus.IN_PROGRESS, RequestStatus.IN_PROGRESS));

        assertThrows(BusinessRuleException.class,
                () -> validator.validateTransition(RequestStatus.NEW, RequestStatus.CLOSED));
    }
}
