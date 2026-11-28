package com.ummm.dev5.routing.api;

/** Owner: Dev5 (routing). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface AssignmentApi {
    Long autoAssign(String refNo, String programmeCode);
    Long getAssignee(String refNo);
}
