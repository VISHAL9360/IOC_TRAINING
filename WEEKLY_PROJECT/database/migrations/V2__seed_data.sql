-- Flyway Migration V2: Default SLA Policies, Categories, Subcategories, and Development Seed Data
-- Default dev password for all seeded accounts: Password@123
-- BCrypt ($2a$10$) hash for "Password@123" (verified via Spring Security BCryptPasswordEncoder in tests)

INSERT INTO sla_policies (id, priority, response_time_minutes, resolution_time_minutes, active) VALUES
(1, 'CRITICAL', 15, 240, TRUE),
(2, 'HIGH', 60, 480, TRUE),
(3, 'MEDIUM', 240, 1440, TRUE),
(4, 'LOW', 480, 4320, TRUE);

INSERT INTO categories (id, name, description, active, default_sla_policy_id) VALUES
(1, 'IT & Infrastructure', 'Network connectivity, VPN, hardware, workstations, and server incidents.', TRUE, 2),
(2, 'Software & Access', 'Enterprise application errors, license provisioning, SSO, and permissions.', TRUE, 3),
(3, 'Facilities & Workplace', 'Office maintenance, badge access, HVAC, and meeting room equipment.', TRUE, 4),
(4, 'Security & Compliance', 'Phishing reports, data access audits, endpoint alerts, and policy exceptions.', TRUE, 1),
(5, 'HR & Onboarding', 'New hire equipment kits, payroll portal inquiries, and employee offboarding.', TRUE, 3);

INSERT INTO subcategories (id, category_id, name, description, active) VALUES
(1, 1, 'VPN & Remote Access', 'Corporate VPN connectivity and tunnel drops', TRUE),
(2, 1, 'Hardware & Peripherals', 'Laptops, monitors, docking stations, and printers', TRUE),
(3, 2, 'Account & SSO Access', 'Okta/SAML login, MFA resets, and role provisioning', TRUE),
(4, 2, 'ERP & CRM Issues', 'Application bugs and workflow errors in business tools', TRUE),
(5, 3, 'Badge & Physical Access', 'Building keycards and restricted floor access', TRUE),
(6, 4, 'Suspicious Email / Phishing', 'Potential phishing or malicious attachments', TRUE),
(7, 5, 'New Hire Setup', 'Onboarding workstation and account readiness', TRUE);

-- Sample Development Accounts (password: Password@123)
INSERT INTO users (id, full_name, email, password, phone, role, account_status) VALUES
(1, 'Elena Vance (Admin)', 'admin@srms.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-555-0100', 'ADMIN', 'ACTIVE'),
(2, 'Marcus Chen (Support Agent)', 'agent1@srms.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-555-0101', 'SUPPORT_AGENT', 'ACTIVE'),
(3, 'Priya Nair (Support Agent)', 'agent2@srms.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-555-0102', 'SUPPORT_AGENT', 'ACTIVE'),
(4, 'Jordan Blake (Customer)', 'customer1@srms.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-555-0201', 'CUSTOMER', 'ACTIVE'),
(5, 'Sophia Reyes (Customer)', 'customer2@srms.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-555-0202', 'CUSTOMER', 'ACTIVE');

-- Sample Service Requests across statuses
INSERT INTO service_requests (
    id, request_number, title, description, customer_id, assigned_agent_id, category_id, subcategory_id,
    priority, status, location, additional_info, resolution_notes, reopen_count, escalated,
    sla_deadline, response_sla_deadline, first_response_at, resolved_at, closed_at, created_at, updated_at
) VALUES
(1, 'SR-2026-00001', 'Corporate VPN disconnects every 10 minutes on macOS',
 'Since yesterday morning, my WireGuard/Cisco VPN client drops connection after roughly 10 minutes while on home fiber.',
 4, 2, 1, 1, 'HIGH', 'IN_PROGRESS', 'Remote - Austin, TX', 'macOS 15.2, client v5.1.4', NULL, 0, FALSE,
 DATE_ADD(NOW(6), INTERVAL 5 HOUR), DATE_ADD(NOW(6), INTERVAL 30 MINUTE), DATE_SUB(NOW(6), INTERVAL 2 HOUR), NULL, NULL,
 DATE_SUB(NOW(6), INTERVAL 3 HOUR), DATE_SUB(NOW(6), INTERVAL 1 HOUR)),

(2, 'SR-2026-00002', 'Suspicious invoice phishing email targeting finance inbox',
 'Received an external email claiming urgent wire transfer approval with an HTML attachment.',
 5, 3, 4, 6, 'CRITICAL', 'ASSIGNED', 'HQ - Floor 4', 'Sender domain spoofed corp-billing-portal.com', NULL, 0, TRUE,
 DATE_ADD(NOW(6), INTERVAL 2 HOUR), DATE_SUB(NOW(6), INTERVAL 10 MINUTE), NULL, NULL, NULL,
 DATE_SUB(NOW(6), INTERVAL 2 HOUR), DATE_SUB(NOW(6), INTERVAL 90 MINUTE)),

(3, 'SR-2026-00003', 'Request access to Production Analytics Read-Only role',
 'Need read-only BI access for Q4 executive reporting dashboard.',
 4, NULL, 2, 3, 'MEDIUM', 'OPEN', 'HQ - Floor 2', 'Manager approval ID: APR-8841', NULL, 0, FALSE,
 DATE_ADD(NOW(6), INTERVAL 18 HOUR), DATE_ADD(NOW(6), INTERVAL 2 HOUR), NULL, NULL, NULL,
 DATE_SUB(NOW(6), INTERVAL 6 HOUR), DATE_SUB(NOW(6), INTERVAL 5 HOUR)),

(4, 'SR-2026-00004', 'Conference Room 4B Polycom audio echo issue',
 'Microphone array produces heavy echo during hybrid client calls.',
 5, 2, 3, NULL, 'LOW', 'RESOLVED', 'HQ - Floor 4, Room 4B', 'Happens on Teams and Zoom', 'Updated DSP firmware and recalibrated ceiling mic array.', 0, FALSE,
 DATE_ADD(NOW(6), INTERVAL 40 HOUR), DATE_ADD(NOW(6), INTERVAL 4 HOUR), DATE_SUB(NOW(6), INTERVAL 20 HOUR), DATE_SUB(NOW(6), INTERVAL 4 HOUR), NULL,
 DATE_SUB(NOW(6), INTERVAL 24 HOUR), DATE_SUB(NOW(6), INTERVAL 4 HOUR)),

(5, 'SR-2026-00005', 'New hire laptop provisioning for Marketing Associate',
 'Standard developer/analytics laptop kit needed prior to Monday orientation.',
 4, 3, 5, 7, 'MEDIUM', 'CLOSED', 'HQ - Floor 1', 'Start date next Monday 09:00 AM', 'MacBook Pro provisioned, enrolled in MDM, and handed to HR desk.', 0, FALSE,
 DATE_SUB(NOW(6), INTERVAL 10 HOUR), DATE_SUB(NOW(6), INTERVAL 30 HOUR), DATE_SUB(NOW(6), INTERVAL 32 HOUR), DATE_SUB(NOW(6), INTERVAL 14 HOUR), DATE_SUB(NOW(6), INTERVAL 12 HOUR),
 DATE_SUB(NOW(6), INTERVAL 36 HOUR), DATE_SUB(NOW(6), INTERVAL 12 HOUR)),

(6, 'SR-2026-00006', 'ERP purchase order export throws 502 gateway timeout',
 'Exporting Q3 PO ledger (>5000 rows) fails after 60 seconds with 502 error.',
 5, 2, 2, 4, 'HIGH', 'ON_HOLD', 'Remote - Seattle, WA', 'Browser: Chrome 130, Tenant: US-WEST', NULL, 0, FALSE,
 DATE_SUB(NOW(6), INTERVAL 1 HOUR), DATE_SUB(NOW(6), INTERVAL 8 HOUR), DATE_SUB(NOW(6), INTERVAL 7 HOUR), NULL, NULL,
 DATE_SUB(NOW(6), INTERVAL 9 HOUR), DATE_SUB(NOW(6), INTERVAL 2 HOUR));

INSERT INTO request_status_history (request_id, old_status, new_status, changed_by, remarks, changed_at) VALUES
(1, NULL, 'NEW', 4, 'Request submitted by customer', DATE_SUB(NOW(6), INTERVAL 3 HOUR)),
(1, 'NEW', 'OPEN', 1, 'Triaged under IT & Infrastructure', DATE_SUB(NOW(6), INTERVAL 170 MINUTE)),
(1, 'OPEN', 'ASSIGNED', 1, 'Assigned to Marcus Chen', DATE_SUB(NOW(6), INTERVAL 160 MINUTE)),
(1, 'ASSIGNED', 'IN_PROGRESS', 2, 'Investigating VPN gateway logs', DATE_SUB(NOW(6), INTERVAL 120 MINUTE)),
(2, NULL, 'NEW', 5, 'Request submitted by customer', DATE_SUB(NOW(6), INTERVAL 2 HOUR)),
(2, 'NEW', 'ASSIGNED', 1, 'Escalated to Security Operations', DATE_SUB(NOW(6), INTERVAL 90 MINUTE)),
(3, NULL, 'NEW', 4, 'Request submitted by customer', DATE_SUB(NOW(6), INTERVAL 6 HOUR)),
(3, 'NEW', 'OPEN', 1, 'Verified manager approval reference', DATE_SUB(NOW(6), INTERVAL 5 HOUR)),
(4, NULL, 'NEW', 5, 'Request submitted by customer', DATE_SUB(NOW(6), INTERVAL 24 HOUR)),
(4, 'NEW', 'ASSIGNED', 1, 'Assigned to Marcus Chen', DATE_SUB(NOW(6), INTERVAL 22 HOUR)),
(4, 'ASSIGNED', 'IN_PROGRESS', 2, 'Testing Room 4B AV unit', DATE_SUB(NOW(6), INTERVAL 20 HOUR)),
(4, 'IN_PROGRESS', 'RESOLVED', 2, 'Firmware updated and verified', DATE_SUB(NOW(6), INTERVAL 4 HOUR)),
(5, NULL, 'NEW', 4, 'Request submitted by customer', DATE_SUB(NOW(6), INTERVAL 36 HOUR)),
(5, 'NEW', 'IN_PROGRESS', 3, 'Preparing hardware kit', DATE_SUB(NOW(6), INTERVAL 32 HOUR)),
(5, 'IN_PROGRESS', 'RESOLVED', 3, 'Delivered to HR desk', DATE_SUB(NOW(6), INTERVAL 14 HOUR)),
(5, 'RESOLVED', 'CLOSED', 1, 'Confirmed receipt with HR', DATE_SUB(NOW(6), INTERVAL 12 HOUR)),
(6, NULL, 'NEW', 5, 'Request submitted by customer', DATE_SUB(NOW(6), INTERVAL 9 HOUR)),
(6, 'NEW', 'ASSIGNED', 1, 'Assigned to Marcus Chen', DATE_SUB(NOW(6), INTERVAL 8 HOUR)),
(6, 'ASSIGNED', 'IN_PROGRESS', 2, 'Reproducing timeout on staging', DATE_SUB(NOW(6), INTERVAL 7 HOUR)),
(6, 'IN_PROGRESS', 'ON_HOLD', 2, 'Waiting for customer sample PO filter criteria', DATE_SUB(NOW(6), INTERVAL 2 HOUR));

INSERT INTO request_comments (request_id, user_id, comment, internal_note, created_at) VALUES
(1, 2, 'Hi Jordan, I am checking the VPN concentrator session timeout policy for macOS 15. Could you confirm if split-tunneling is enabled?', FALSE, DATE_SUB(NOW(6), INTERVAL 110 MINUTE)),
(1, 2, 'Internal check: Gateway logs show IKEv2 rekey failure on node us-east-vpn-02.', TRUE, DATE_SUB(NOW(6), INTERVAL 100 MINUTE)),
(1, 4, 'Split-tunneling is disabled on my profile. Let me know if you need the diagnostic bundle.', FALSE, DATE_SUB(NOW(6), INTERVAL 60 MINUTE)),
(4, 2, 'Room 4B DSP firmware has been upgraded to v3.8.2 and echo cancellation verified.', FALSE, DATE_SUB(NOW(6), INTERVAL 4 HOUR)),
(6, 2, 'Placed on hold pending exact date-range parameters used during the 502 export.', FALSE, DATE_SUB(NOW(6), INTERVAL 2 HOUR));

INSERT INTO feedback (request_id, customer_id, rating, comments, created_at) VALUES
(5, 4, 5, 'Smooth onboarding hardware delivery ahead of schedule!', DATE_SUB(NOW(6), INTERVAL 11 HOUR));

INSERT INTO notifications (user_id, title, message, notification_type, related_request_id, is_read, created_at) VALUES
(2, 'Request Assigned: SR-2026-00001', 'You have been assigned to "Corporate VPN disconnects every 10 minutes on macOS".', 'REQUEST_ASSIGNED', 1, FALSE, DATE_SUB(NOW(6), INTERVAL 160 MINUTE)),
(4, 'Agent Replied on SR-2026-00001', 'Marcus Chen posted a public update on your request.', 'COMMENT_ADDED', 1, FALSE, DATE_SUB(NOW(6), INTERVAL 110 MINUTE)),
(5, 'Request Resolved: SR-2026-00004', 'Your request "Conference Room 4B Polycom audio echo issue" has been marked RESOLVED.', 'REQUEST_RESOLVED', 4, FALSE, DATE_SUB(NOW(6), INTERVAL 4 HOUR)),
(2, 'SLA Overdue: SR-2026-00006', 'Request SR-2026-00006 has exceeded its SLA resolution deadline.', 'SLA_OVERDUE', 6, FALSE, DATE_SUB(NOW(6), INTERVAL 30 MINUTE));

INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, created_at) VALUES
(1, 'REQUEST_ASSIGNED', 'SERVICE_REQUEST', 1, 'Assigned SR-2026-00001 to agentId=2', DATE_SUB(NOW(6), INTERVAL 160 MINUTE)),
(1, 'REQUEST_ESCALATED', 'SERVICE_REQUEST', 2, 'Marked SR-2026-00002 as escalated due to CRITICAL security priority', DATE_SUB(NOW(6), INTERVAL 90 MINUTE)),
(2, 'REQUEST_RESOLVED', 'SERVICE_REQUEST', 4, 'Resolved SR-2026-00004', DATE_SUB(NOW(6), INTERVAL 4 HOUR));
