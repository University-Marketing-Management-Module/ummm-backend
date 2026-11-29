-- Sample roles and the fixed permission codes from shared/permissions/Permissions.java.
INSERT INTO permission (code, description) VALUES
                                               ('ENQUIRY_VIEW','View enquiries'),('ENQUIRY_CREATE_STAFF','Create enquiries for walk-ins'),
                                               ('ENQUIRY_EXPORT','Export enquiries'),('ENQUIRY_REJECT','Reject enquiries'),
                                               ('OFFER_ISSUE','Issue conditional offers'),('OFFER_TEMPLATE_MANAGE','Manage offer templates'),
                                               ('AUDIT_VIEW','View audit log'),('ROLE_MANAGE','Manage roles'),('STAFF_MANAGE','Manage staff accounts'),
                                               ('FORM_CONFIG','Configure forms'),('TEMPLATE_MANAGE','Manage message templates'),
                                               ('RETENTION_MANAGE','Manage retention and restore'),('LEAD_MANAGE','Manage leads'),
                                               ('MESSAGE_SEND','Send messages'),('CHAT_REVIEW','Review chatbot conversations'),
                                               ('REPORT_VIEW','View reports'),('APPLICATION_REVIEW','Review applications'),
                                               ('DOCUMENT_VERIFY','Verify documents'),('EVENT_MANAGE','Manage events'),
                                               ('CAMPAIGN_MANAGE','Manage campaigns'),('GROUP_MANAGE','Manage counsellor groups'),
                                               ('ASSIGN_OVERRIDE','Override assignments'),('WORKLOAD_VIEW','View workloads'),
                                               ('FLAG_REVIEW','Review shared-contact flags'),('COURSE_CONFIG_VIEW','View course configuration'),
                                               ('COURSE_CONFIG_EDIT','Edit course configuration'),('REGISTRATION_MANAGE','Manage registration');

INSERT INTO role (code, name) VALUES
                                  ('ADMIN','System Administrator'),
                                  ('MARKETING_HEAD','Marketing Head'),
                                  ('COUNSELLOR','Counsellor / Marketing Officer');

-- Admin gets every permission.
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r CROSS JOIN permission p WHERE r.code = 'ADMIN';

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN
                                                   ('ENQUIRY_VIEW','ENQUIRY_CREATE_STAFF','ENQUIRY_EXPORT','ENQUIRY_REJECT','LEAD_MANAGE','REPORT_VIEW',
                                                    'EVENT_MANAGE','CAMPAIGN_MANAGE','ASSIGN_OVERRIDE','WORKLOAD_VIEW','FLAG_REVIEW','GROUP_MANAGE','CHAT_REVIEW')
WHERE r.code = 'MARKETING_HEAD';

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN
                                                   ('ENQUIRY_VIEW','ENQUIRY_CREATE_STAFF','ENQUIRY_REJECT','LEAD_MANAGE','MESSAGE_SEND',
                                                    'OFFER_ISSUE','APPLICATION_REVIEW','DOCUMENT_VERIFY')
WHERE r.code = 'COUNSELLOR';