--
-- PostgreSQL database dump
--

\restrict WzCUkELpQhoK02VGgn5lCloffDaIxklitDDNY0WqkaDtzvW776bEi7aK21qfSgz

-- Dumped from database version 16.13 (Ubuntu 16.13-0ubuntu0.24.04.1)
-- Dumped by pg_dump version 16.13 (Ubuntu 16.13-0ubuntu0.24.04.1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: admin_audit_events; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.admin_audit_events (
    event_id bigint NOT NULL,
    user_id character varying(255) NOT NULL,
    action character varying(128) NOT NULL,
    event_timestamp timestamp with time zone NOT NULL,
    actor character varying(64) NOT NULL,
    admin_user_id character varying(64)
);


ALTER TABLE public.admin_audit_events OWNER TO postgres;

--
-- Name: admin_audit_events_event_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.admin_audit_events_event_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.admin_audit_events_event_id_seq OWNER TO postgres;

--
-- Name: admin_audit_events_event_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.admin_audit_events_event_id_seq OWNED BY public.admin_audit_events.event_id;


--
-- Name: admin_users; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.admin_users (
    user_id character varying(64) NOT NULL,
    email character varying(255) NOT NULL,
    display_name character varying(255) NOT NULL,
    roles_csv character varying(512) NOT NULL,
    mfa_required boolean NOT NULL,
    status character varying(32) NOT NULL,
    tenant_id character varying(64),
    created_at timestamp with time zone NOT NULL,
    password_hash character varying(255) NOT NULL,
    failed_login_attempts integer NOT NULL,
    locked_until timestamp with time zone
);


ALTER TABLE public.admin_users OWNER TO postgres;

--
-- Name: approval_actions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.approval_actions (
    action_id bigint NOT NULL,
    workflow_id character varying(64) NOT NULL,
    approver character varying(255) NOT NULL,
    role character varying(128) NOT NULL,
    approved_at timestamp with time zone NOT NULL,
    comment character varying(1024)
);


ALTER TABLE public.approval_actions OWNER TO postgres;

--
-- Name: approval_actions_action_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.approval_actions_action_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.approval_actions_action_id_seq OWNER TO postgres;

--
-- Name: approval_actions_action_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.approval_actions_action_id_seq OWNED BY public.approval_actions.action_id;


--
-- Name: approval_workflows; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.approval_workflows (
    workflow_id character varying(64) NOT NULL,
    resource_type character varying(128) NOT NULL,
    resource_id character varying(255) NOT NULL,
    operation character varying(128) NOT NULL,
    required_approvals integer NOT NULL,
    approver_roles_csv character varying(512) NOT NULL,
    status character varying(32) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    sla_at timestamp with time zone NOT NULL,
    completed_at timestamp with time zone,
    rejected_by character varying(255),
    rejection_reason character varying(1024)
);


ALTER TABLE public.approval_workflows OWNER TO postgres;

--
-- Name: audit_records; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.audit_records (
    record_id bigint NOT NULL,
    event_timestamp timestamp with time zone NOT NULL,
    actor character varying(128) NOT NULL,
    action character varying(128) NOT NULL,
    resource_type character varying(128) NOT NULL,
    resource_id character varying(255) NOT NULL,
    details character varying(2048) NOT NULL,
    previous_hash character varying(128) NOT NULL,
    event_hash character varying(128) NOT NULL
);


ALTER TABLE public.audit_records OWNER TO postgres;

--
-- Name: audit_records_record_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.audit_records_record_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.audit_records_record_id_seq OWNER TO postgres;

--
-- Name: audit_records_record_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.audit_records_record_id_seq OWNED BY public.audit_records.record_id;


--
-- Name: certificate_authorities; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.certificate_authorities (
    ca_id character varying(64) NOT NULL,
    type character varying(32) NOT NULL,
    name character varying(255) NOT NULL,
    region character varying(64) NOT NULL,
    status character varying(64) NOT NULL,
    chain_status character varying(64) NOT NULL,
    hsm_key_label character varying(255) NOT NULL,
    parent_ca_id character varying(64),
    hierarchy_path character varying(1024) NOT NULL,
    workflow_id character varying(64),
    csr_pem character varying(4096),
    subject_dn_json character varying(2048) NOT NULL,
    last_action character varying(128) NOT NULL,
    last_action_at timestamp with time zone NOT NULL,
    created_at timestamp with time zone NOT NULL
);


ALTER TABLE public.certificate_authorities OWNER TO postgres;

--
-- Name: certificate_profiles; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.certificate_profiles (
    profile_id character varying(64) NOT NULL,
    name character varying(255) NOT NULL,
    usage character varying(32) NOT NULL,
    key_algorithm character varying(64) NOT NULL,
    validity_days integer NOT NULL,
    version integer NOT NULL,
    status character varying(32) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    eku_json character varying(2048) NOT NULL,
    extensions_json character varying(4096) NOT NULL
);


ALTER TABLE public.certificate_profiles OWNER TO postgres;

--
-- Name: certificates; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.certificates (
    certificate_serial character varying(128) NOT NULL,
    device_id character varying(255) NOT NULL,
    request_id character varying(64) NOT NULL,
    status character varying(64) NOT NULL,
    previous_status character varying(64),
    issued_at timestamp with time zone NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    last_operation character varying(128) NOT NULL,
    last_operation_at timestamp with time zone NOT NULL,
    kms_key_id character varying(128) NOT NULL,
    certificate_pem character varying(8192) NOT NULL
);


ALTER TABLE public.certificates OWNER TO postgres;

--
-- Name: enrollment_requests; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.enrollment_requests (
    request_id character varying(64) NOT NULL,
    device_id character varying(255) NOT NULL,
    profile_id character varying(128) NOT NULL,
    requester character varying(255) NOT NULL,
    kms_key_id character varying(128) NOT NULL,
    csr_pem character varying(4096) NOT NULL,
    proof_challenge character varying(512) NOT NULL,
    proof_signature character varying(1024) NOT NULL,
    state character varying(64) NOT NULL,
    certificate_serial character varying(128),
    created_at timestamp with time zone NOT NULL,
    approved_at timestamp with time zone,
    workflow_id character varying(64)
);


ALTER TABLE public.enrollment_requests OWNER TO postgres;

--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


ALTER TABLE public.flyway_schema_history OWNER TO postgres;

--
-- Name: generated_reports; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.generated_reports (
    report_id character varying(64) NOT NULL,
    report_type character varying(128) NOT NULL,
    export_format character varying(16) NOT NULL,
    generated_at timestamp with time zone NOT NULL,
    rows_json character varying(32768) NOT NULL,
    content bytea NOT NULL
);


ALTER TABLE public.generated_reports OWNER TO postgres;

--
-- Name: kms_crypto_operations; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.kms_crypto_operations (
    operation_id character varying(64) NOT NULL,
    key_id character varying(64) NOT NULL,
    alias character varying(255) NOT NULL,
    operation character varying(32) NOT NULL,
    status character varying(32) NOT NULL,
    requester character varying(255) NOT NULL,
    client_app character varying(255) NOT NULL,
    policy_decision character varying(255) NOT NULL,
    result_summary character varying(1024) NOT NULL,
    created_at timestamp with time zone NOT NULL
);


ALTER TABLE public.kms_crypto_operations OWNER TO postgres;

--
-- Name: kms_keys; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.kms_keys (
    key_id character varying(64) NOT NULL,
    alias character varying(255) NOT NULL,
    tenant character varying(255) NOT NULL,
    owner_app character varying(255) NOT NULL,
    environment character varying(64) NOT NULL,
    region character varying(64) NOT NULL,
    algorithm character varying(64) NOT NULL,
    key_size integer,
    curve_name character varying(32),
    purpose character varying(64) NOT NULL,
    version integer NOT NULL,
    status character varying(32) NOT NULL,
    exportable boolean NOT NULL,
    protection character varying(64) NOT NULL,
    hsm_backed boolean NOT NULL,
    hsm_key_id character varying(128) NOT NULL,
    policy_id character varying(64),
    workflow_id character varying(64),
    last_used_at timestamp with time zone,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    rotation_due_at timestamp with time zone,
    deletion_scheduled_at timestamp with time zone,
    last_operation character varying(128) NOT NULL,
    tags_json character varying(4096) NOT NULL
);


ALTER TABLE public.kms_keys OWNER TO postgres;

--
-- Name: kms_policies; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.kms_policies (
    policy_id character varying(64) NOT NULL,
    tenant character varying(255) NOT NULL,
    version integer NOT NULL,
    status character varying(32) NOT NULL,
    version_note character varying(512) NOT NULL,
    allowed_algorithms_csv character varying(512) NOT NULL,
    rsa_min_bits integer NOT NULL,
    rsa_max_bits integer NOT NULL,
    allowed_curves_csv character varying(512) NOT NULL,
    approval_required_for_csv character varying(512) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    activated_at timestamp with time zone,
    rules_json character varying(8192) NOT NULL,
    rate_limits_json character varying(4096) NOT NULL,
    allowed_roles_csv character varying(512) NOT NULL,
    environment character varying(64) NOT NULL,
    owner_app character varying(255) NOT NULL
);


ALTER TABLE public.kms_policies OWNER TO postgres;

--
-- Name: pending_certificate_operations; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.pending_certificate_operations (
    operation_id character varying(64) NOT NULL,
    certificate_serial character varying(128) NOT NULL,
    target_state character varying(64) NOT NULL,
    reason character varying(1024) NOT NULL,
    requested_by character varying(255) NOT NULL,
    comment character varying(1024),
    replacement_serial character varying(128),
    replacement_kms_key_id character varying(128),
    replacement_certificate_pem character varying(8192)
);


ALTER TABLE public.pending_certificate_operations OWNER TO postgres;

--
-- Name: scheduled_reports; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.scheduled_reports (
    schedule_id character varying(64) NOT NULL,
    schedule_name character varying(255) NOT NULL,
    report_type character varying(128) NOT NULL,
    export_format character varying(16) NOT NULL,
    filter_json character varying(4096) NOT NULL,
    cadence character varying(32) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    next_run_at timestamp with time zone NOT NULL
);


ALTER TABLE public.scheduled_reports OWNER TO postgres;

--
-- Name: tenants; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.tenants (
    tenant_id character varying(64) NOT NULL,
    name character varying(255) NOT NULL,
    status character varying(32) NOT NULL,
    created_at timestamp with time zone NOT NULL
);


ALTER TABLE public.tenants OWNER TO postgres;

--
-- Name: admin_audit_events event_id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_audit_events ALTER COLUMN event_id SET DEFAULT nextval('public.admin_audit_events_event_id_seq'::regclass);


--
-- Name: approval_actions action_id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.approval_actions ALTER COLUMN action_id SET DEFAULT nextval('public.approval_actions_action_id_seq'::regclass);


--
-- Name: audit_records record_id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.audit_records ALTER COLUMN record_id SET DEFAULT nextval('public.audit_records_record_id_seq'::regclass);


--
-- Name: admin_audit_events admin_audit_events_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_audit_events
    ADD CONSTRAINT admin_audit_events_pkey PRIMARY KEY (event_id);


--
-- Name: admin_users admin_users_email_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_users
    ADD CONSTRAINT admin_users_email_key UNIQUE (email);


--
-- Name: admin_users admin_users_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_users
    ADD CONSTRAINT admin_users_pkey PRIMARY KEY (user_id);


--
-- Name: approval_actions approval_actions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.approval_actions
    ADD CONSTRAINT approval_actions_pkey PRIMARY KEY (action_id);


--
-- Name: approval_workflows approval_workflows_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.approval_workflows
    ADD CONSTRAINT approval_workflows_pkey PRIMARY KEY (workflow_id);


--
-- Name: audit_records audit_records_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.audit_records
    ADD CONSTRAINT audit_records_pkey PRIMARY KEY (record_id);


--
-- Name: certificate_authorities certificate_authorities_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificate_authorities
    ADD CONSTRAINT certificate_authorities_pkey PRIMARY KEY (ca_id);


--
-- Name: certificate_profiles certificate_profiles_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificate_profiles
    ADD CONSTRAINT certificate_profiles_pkey PRIMARY KEY (profile_id);


--
-- Name: certificates certificates_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificates
    ADD CONSTRAINT certificates_pkey PRIMARY KEY (certificate_serial);


--
-- Name: enrollment_requests enrollment_requests_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.enrollment_requests
    ADD CONSTRAINT enrollment_requests_pkey PRIMARY KEY (request_id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: generated_reports generated_reports_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.generated_reports
    ADD CONSTRAINT generated_reports_pkey PRIMARY KEY (report_id);


--
-- Name: kms_crypto_operations kms_crypto_operations_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_crypto_operations
    ADD CONSTRAINT kms_crypto_operations_pkey PRIMARY KEY (operation_id);


--
-- Name: kms_keys kms_keys_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_keys
    ADD CONSTRAINT kms_keys_pkey PRIMARY KEY (key_id);


--
-- Name: kms_policies kms_policies_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_policies
    ADD CONSTRAINT kms_policies_pkey PRIMARY KEY (policy_id);


--
-- Name: pending_certificate_operations pending_certificate_operations_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pending_certificate_operations
    ADD CONSTRAINT pending_certificate_operations_pkey PRIMARY KEY (operation_id);


--
-- Name: scheduled_reports scheduled_reports_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.scheduled_reports
    ADD CONSTRAINT scheduled_reports_pkey PRIMARY KEY (schedule_id);


--
-- Name: tenants tenants_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tenants
    ADD CONSTRAINT tenants_pkey PRIMARY KEY (tenant_id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_admin_audit_events_admin_user; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_admin_audit_events_admin_user ON public.admin_audit_events USING btree (admin_user_id);


--
-- Name: idx_approval_actions_workflow; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_approval_actions_workflow ON public.approval_actions USING btree (workflow_id, approved_at);


--
-- Name: idx_approval_workflows_resource; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_approval_workflows_resource ON public.approval_workflows USING btree (resource_type, resource_id);


--
-- Name: idx_approval_workflows_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_approval_workflows_status ON public.approval_workflows USING btree (status);


--
-- Name: idx_certificate_authorities_parent; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_certificate_authorities_parent ON public.certificate_authorities USING btree (parent_ca_id);


--
-- Name: idx_certificate_authorities_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_certificate_authorities_status ON public.certificate_authorities USING btree (status);


--
-- Name: idx_certificate_profiles_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_certificate_profiles_status ON public.certificate_profiles USING btree (status);


--
-- Name: idx_certificates_request; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_certificates_request ON public.certificates USING btree (request_id);


--
-- Name: idx_certificates_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_certificates_status ON public.certificates USING btree (status);


--
-- Name: idx_enrollment_requests_state; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_enrollment_requests_state ON public.enrollment_requests USING btree (state);


--
-- Name: idx_generated_reports_type; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_generated_reports_type ON public.generated_reports USING btree (report_type, generated_at);


--
-- Name: idx_kms_keys_policy; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_kms_keys_policy ON public.kms_keys USING btree (policy_id);


--
-- Name: idx_kms_keys_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_kms_keys_status ON public.kms_keys USING btree (status);


--
-- Name: idx_kms_ops_key_created; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_kms_ops_key_created ON public.kms_crypto_operations USING btree (key_id, created_at);


--
-- Name: idx_kms_policies_tenant_env; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_kms_policies_tenant_env ON public.kms_policies USING btree (tenant, environment, status);


--
-- Name: idx_scheduled_reports_next_run; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_scheduled_reports_next_run ON public.scheduled_reports USING btree (next_run_at);


--
-- Name: admin_audit_events fk_admin_audit_events_admin_user; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_audit_events
    ADD CONSTRAINT fk_admin_audit_events_admin_user FOREIGN KEY (admin_user_id) REFERENCES public.admin_users(user_id);


--
-- Name: admin_users fk_admin_users_tenant; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_users
    ADD CONSTRAINT fk_admin_users_tenant FOREIGN KEY (tenant_id) REFERENCES public.tenants(tenant_id);


--
-- Name: approval_actions fk_approval_actions_workflow; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.approval_actions
    ADD CONSTRAINT fk_approval_actions_workflow FOREIGN KEY (workflow_id) REFERENCES public.approval_workflows(workflow_id) ON DELETE CASCADE;


--
-- Name: certificate_authorities fk_certificate_authorities_parent; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificate_authorities
    ADD CONSTRAINT fk_certificate_authorities_parent FOREIGN KEY (parent_ca_id) REFERENCES public.certificate_authorities(ca_id);


--
-- Name: certificate_authorities fk_certificate_authorities_workflow; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificate_authorities
    ADD CONSTRAINT fk_certificate_authorities_workflow FOREIGN KEY (workflow_id) REFERENCES public.approval_workflows(workflow_id);


--
-- Name: certificates fk_certificates_kms_key; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificates
    ADD CONSTRAINT fk_certificates_kms_key FOREIGN KEY (kms_key_id) REFERENCES public.kms_keys(key_id);


--
-- Name: certificates fk_certificates_request; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.certificates
    ADD CONSTRAINT fk_certificates_request FOREIGN KEY (request_id) REFERENCES public.enrollment_requests(request_id);


--
-- Name: enrollment_requests fk_enrollment_requests_certificate; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.enrollment_requests
    ADD CONSTRAINT fk_enrollment_requests_certificate FOREIGN KEY (certificate_serial) REFERENCES public.certificates(certificate_serial);


--
-- Name: enrollment_requests fk_enrollment_requests_kms_key; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.enrollment_requests
    ADD CONSTRAINT fk_enrollment_requests_kms_key FOREIGN KEY (kms_key_id) REFERENCES public.kms_keys(key_id);


--
-- Name: enrollment_requests fk_enrollment_requests_profile; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.enrollment_requests
    ADD CONSTRAINT fk_enrollment_requests_profile FOREIGN KEY (profile_id) REFERENCES public.certificate_profiles(profile_id);


--
-- Name: enrollment_requests fk_enrollment_requests_workflow; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.enrollment_requests
    ADD CONSTRAINT fk_enrollment_requests_workflow FOREIGN KEY (workflow_id) REFERENCES public.approval_workflows(workflow_id);


--
-- Name: kms_crypto_operations fk_kms_crypto_operations_key; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_crypto_operations
    ADD CONSTRAINT fk_kms_crypto_operations_key FOREIGN KEY (key_id) REFERENCES public.kms_keys(key_id);


--
-- Name: kms_keys fk_kms_keys_policy; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_keys
    ADD CONSTRAINT fk_kms_keys_policy FOREIGN KEY (policy_id) REFERENCES public.kms_policies(policy_id);


--
-- Name: kms_keys fk_kms_keys_tenant; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_keys
    ADD CONSTRAINT fk_kms_keys_tenant FOREIGN KEY (tenant) REFERENCES public.tenants(tenant_id);


--
-- Name: kms_keys fk_kms_keys_workflow; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_keys
    ADD CONSTRAINT fk_kms_keys_workflow FOREIGN KEY (workflow_id) REFERENCES public.approval_workflows(workflow_id);


--
-- Name: kms_policies fk_kms_policies_tenant; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kms_policies
    ADD CONSTRAINT fk_kms_policies_tenant FOREIGN KEY (tenant) REFERENCES public.tenants(tenant_id);


--
-- Name: pending_certificate_operations fk_pending_certificate_operations_certificate; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pending_certificate_operations
    ADD CONSTRAINT fk_pending_certificate_operations_certificate FOREIGN KEY (certificate_serial) REFERENCES public.certificates(certificate_serial);


--
-- Name: pending_certificate_operations fk_pending_certificate_operations_replacement_certificate; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pending_certificate_operations
    ADD CONSTRAINT fk_pending_certificate_operations_replacement_certificate FOREIGN KEY (replacement_serial) REFERENCES public.certificates(certificate_serial);


--
-- Name: pending_certificate_operations fk_pending_certificate_operations_replacement_key; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pending_certificate_operations
    ADD CONSTRAINT fk_pending_certificate_operations_replacement_key FOREIGN KEY (replacement_kms_key_id) REFERENCES public.kms_keys(key_id);


--
-- PostgreSQL database dump complete
--

\unrestrict WzCUkELpQhoK02VGgn5lCloffDaIxklitDDNY0WqkaDtzvW776bEi7aK21qfSgz

