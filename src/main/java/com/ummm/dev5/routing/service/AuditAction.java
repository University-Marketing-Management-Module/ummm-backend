package com.ummm.dev5.routing.service;

/** Names of the actions written to the audit log by the routing module. One place, so a typo cannot create a new action. */
public final class AuditAction {
    private AuditAction() {}   // constants only: never instantiated

    public static final String ENQUIRY_AUTO_ASSIGNED = "ENQUIRY_AUTO_ASSIGNED";
    public static final String ENQUIRY_UNASSIGNED = "ENQUIRY_UNASSIGNED";
    public static final String ENQUIRY_MANUALLY_ASSIGNED = "ENQUIRY_MANUALLY_ASSIGNED";
    public static final String ENQUIRY_REASSIGNED = "ENQUIRY_REASSIGNED";
    public static final String FLAG_RAISED = "FLAG_RAISED";
    public static final String FLAG_REVIEWED = "FLAG_REVIEWED";
    public static final String GROUP_CREATED = "GROUP_CREATED";
    public static final String GROUP_UPDATED = "GROUP_UPDATED";
    public static final String GROUP_MEMBER_ADDED = "GROUP_MEMBER_ADDED";
    public static final String COURSE_GROUP_CREATED = "COURSE_GROUP_CREATED";
    public static final String COURSE_GROUP_UPDATED = "COURSE_GROUP_UPDATED";
    public static final String COURSE_GROUP_DELETED = "COURSE_GROUP_DELETED";
    public static final String ENQUIRY_REJECTED = "ENQUIRY_REJECTED";
    public static final String APPLICATION_REJECTED = "APPLICATION_REJECTED";
}