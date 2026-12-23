package com.ummm.dev5.routing.service;

/** What kind of thing an audit row is about (audit_log.entity_type). */
public final class AuditEntity {
    private AuditEntity() {}

    public static final String ENQUIRY = "ENQUIRY";
    public static final String COURSE_GROUP = "COURSE_GROUP";
    public static final String COUNSELLOR_GROUP = "COUNSELLOR_GROUP";
}