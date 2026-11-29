package com.srms.validation;

import com.srms.enums.RequestStatus;
import com.srms.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class WorkflowTransitionValidator {

    private static final Map<RequestStatus, Set<RequestStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(RequestStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(RequestStatus.NEW, EnumSet.of(
                RequestStatus.OPEN, RequestStatus.ASSIGNED, RequestStatus.IN_PROGRESS
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.OPEN, EnumSet.of(
                RequestStatus.ASSIGNED, RequestStatus.IN_PROGRESS, RequestStatus.ON_HOLD, RequestStatus.CLOSED
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.ASSIGNED, EnumSet.of(
                RequestStatus.OPEN, RequestStatus.IN_PROGRESS, RequestStatus.ON_HOLD, RequestStatus.RESOLVED
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.IN_PROGRESS, EnumSet.of(
                RequestStatus.ON_HOLD, RequestStatus.RESOLVED, RequestStatus.ASSIGNED
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.ON_HOLD, EnumSet.of(
                RequestStatus.IN_PROGRESS, RequestStatus.RESOLVED, RequestStatus.ASSIGNED
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.RESOLVED, EnumSet.of(
                RequestStatus.CLOSED, RequestStatus.IN_PROGRESS
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.CLOSED, EnumSet.of(
                RequestStatus.ARCHIVED
        ));
        ALLOWED_TRANSITIONS.put(RequestStatus.ARCHIVED, EnumSet.noneOf(RequestStatus.class));
    }

    public boolean isValidTransition(RequestStatus from, RequestStatus to) {
        if (from == null || to == null || from == to) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(RequestStatus.class)).contains(to);
    }

    public void validateTransition(RequestStatus from, RequestStatus to) {
        if (!isValidTransition(from, to)) {
            throw new BusinessRuleException(
                    "Invalid status transition from " + from + " to " + to);
        }
    }
}
