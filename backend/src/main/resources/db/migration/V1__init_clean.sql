--
-- PostgreSQL database dump
--

-- Dumped from database version 17.10 (Debian 17.10-1.pgdg13+1)
-- Dumped by pg_dump version 18.3

-- Started on 2026-08-04 01:32:11

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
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
-- TOC entry 218 (class 1259 OID 57614)
-- Name: attendances; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.attendances (
    overtime_minutes integer NOT NULL,
    work_date date NOT NULL,
    working_minutes integer NOT NULL,
    check_in timestamp(6) without time zone NOT NULL,
    check_out timestamp(6) without time zone,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    status character varying(30) NOT NULL,
    notes character varying(500),
    CONSTRAINT attendances_status_check CHECK (((status)::text = ANY ((ARRAY['PRESENT'::character varying, 'ABSENT'::character varying, 'ON_LEAVE'::character varying])::text[])))
);


ALTER TABLE public.attendances OWNER TO workpulse;

--
-- TOC entry 219 (class 1259 OID 57624)
-- Name: audit_logs; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.audit_logs (
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    entity_id uuid NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    user_id uuid NOT NULL,
    action character varying(50) NOT NULL,
    ip_address character varying(50),
    module character varying(50) NOT NULL,
    user_email character varying(150) NOT NULL,
    description character varying(255) NOT NULL,
    CONSTRAINT audit_logs_action_check CHECK (((action)::text = ANY ((ARRAY['CREATE'::character varying, 'UPDATE'::character varying, 'DELETE'::character varying, 'LOGIN'::character varying, 'LOGOUT'::character varying, 'APPROVE'::character varying, 'REJECT'::character varying, 'SUBMIT'::character varying, 'COMPLETE'::character varying, 'UPLOAD'::character varying, 'DOWNLOAD'::character varying, 'PAY'::character varying, 'CHECK_IN'::character varying, 'CHECK_OUT'::character varying])::text[]))),
    CONSTRAINT audit_logs_module_check CHECK (((module)::text = ANY ((ARRAY['AUTH'::character varying, 'ORGANIZATION'::character varying, 'ORGANIZATION_SETTINGS'::character varying, 'DEPARTMENT'::character varying, 'EMPLOYEE'::character varying, 'ROLE'::character varying, 'PERMISSION'::character varying, 'LEAVE'::character varying, 'ATTENDANCE'::character varying, 'PAYROLL'::character varying, 'PERFORMANCE_REVIEW'::character varying, 'SHIFT'::character varying, 'DOCUMENT'::character varying, 'HOLIDAY'::character varying, 'REPORT'::character varying, 'NOTIFICATION'::character varying])::text[])))
);


ALTER TABLE public.audit_logs OWNER TO workpulse;

--
-- TOC entry 220 (class 1259 OID 57633)
-- Name: departments; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.departments (
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    name character varying(100) NOT NULL,
    description character varying(255),
    status character varying(255) NOT NULL,
    CONSTRAINT departments_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'PASSIVE'::character varying])::text[])))
);


ALTER TABLE public.departments OWNER TO workpulse;

--
-- TOC entry 221 (class 1259 OID 57641)
-- Name: documents; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.documents (
    created_at timestamp(6) without time zone NOT NULL,
    file_size bigint NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    category character varying(255) NOT NULL,
    file_name character varying(255) NOT NULL,
    file_type character varying(255) NOT NULL,
    storage_path character varying(255) NOT NULL,
    stored_file_name character varying(255) NOT NULL,
    CONSTRAINT documents_category_check CHECK (((category)::text = ANY ((ARRAY['CONTRACT'::character varying, 'CERTIFICATE'::character varying, 'DIPLOMA'::character varying, 'CV'::character varying, 'IDENTITY'::character varying, 'OTHER'::character varying])::text[])))
);


ALTER TABLE public.documents OWNER TO workpulse;

--
-- TOC entry 222 (class 1259 OID 57651)
-- Name: employees; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.employees (
    hire_date date NOT NULL,
    salary numeric(12,2) NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    department_id uuid NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    phone character varying(20) NOT NULL,
    first_name character varying(50) NOT NULL,
    last_name character varying(50) NOT NULL,
    job_title character varying(100) NOT NULL,
    email character varying(255) NOT NULL,
    status character varying(255) NOT NULL,
    CONSTRAINT employees_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'ON_LEAVE'::character varying, 'INACTIVE'::character varying])::text[])))
);


ALTER TABLE public.employees OWNER TO workpulse;

--
-- TOC entry 217 (class 1259 OID 57605)
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: workpulse
--

--
-- TOC entry 223 (class 1259 OID 57661)
-- Name: holidays; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.holidays (
    holiday_date date NOT NULL,
    recurring boolean NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    name character varying(100) NOT NULL,
    description character varying(255)
);


ALTER TABLE public.holidays OWNER TO workpulse;

--
-- TOC entry 224 (class 1259 OID 57668)
-- Name: leave_requests; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.leave_requests (
    end_date date NOT NULL,
    start_date date NOT NULL,
    total_days integer NOT NULL,
    approved_at timestamp(6) without time zone,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    approved_by uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    leave_type character varying(30) NOT NULL,
    status character varying(30) NOT NULL,
    reason character varying(500),
    CONSTRAINT leave_requests_leave_type_check CHECK (((leave_type)::text = ANY ((ARRAY['ANNUAL'::character varying, 'SICK'::character varying, 'MATERNITY'::character varying, 'PATERNITY'::character varying, 'UNPAID'::character varying, 'BEREAVEMENT'::character varying, 'OTHER'::character varying])::text[]))),
    CONSTRAINT leave_requests_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying])::text[])))
);


ALTER TABLE public.leave_requests OWNER TO workpulse;

--
-- TOC entry 225 (class 1259 OID 57677)
-- Name: notifications; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.notifications (
    is_read boolean NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    read_at timestamp(6) without time zone,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    user_id uuid NOT NULL,
    title character varying(150) NOT NULL,
    message character varying(1000) NOT NULL,
    type character varying(255) NOT NULL,
    CONSTRAINT notifications_type_check CHECK (((type)::text = ANY ((ARRAY['GENERAL'::character varying, 'SYSTEM'::character varying, 'LEAVE'::character varying, 'ATTENDANCE'::character varying, 'PAYROLL'::character varying, 'PERFORMANCE'::character varying])::text[])))
);


ALTER TABLE public.notifications OWNER TO workpulse;

--
-- TOC entry 226 (class 1259 OID 57685)
-- Name: organization_settings; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.organization_settings (
    annual_leave_days integer NOT NULL,
    automatic_payroll boolean NOT NULL,
    carry_over_leave boolean NOT NULL,
    max_carry_over_days integer NOT NULL,
    payroll_day integer NOT NULL,
    probation_period_months integer NOT NULL,
    working_hours_end time(6) without time zone NOT NULL,
    working_hours_start time(6) without time zone NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    company_language character varying(10) NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL
);


ALTER TABLE public.organization_settings OWNER TO workpulse;

--
-- TOC entry 227 (class 1259 OID 57692)
-- Name: organizations; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.organizations (
    currency character varying(3) NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    phone character varying(20) NOT NULL,
    timezone character varying(50) NOT NULL,
    name character varying(100) NOT NULL,
    email character varying(255) NOT NULL,
    status character varying(255) NOT NULL,
    CONSTRAINT organizations_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying, 'SUSPENDED'::character varying])::text[])))
);


ALTER TABLE public.organizations OWNER TO workpulse;

--
-- TOC entry 228 (class 1259 OID 57702)
-- Name: payrolls; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.payrolls (
    base_salary numeric(12,2) NOT NULL,
    bonus numeric(12,2) NOT NULL,
    deduction numeric(12,2) NOT NULL,
    gross_salary numeric(12,2) NOT NULL,
    net_salary numeric(12,2) NOT NULL,
    overtime_payment numeric(12,2) NOT NULL,
    payment_date date,
    payroll_period date NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    status character varying(30) NOT NULL,
    CONSTRAINT payrolls_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'PAID'::character varying])::text[])))
);


ALTER TABLE public.payrolls OWNER TO workpulse;

--
-- TOC entry 229 (class 1259 OID 57710)
-- Name: performance_reviews; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.performance_reviews (
    review_date date,
    review_period date NOT NULL,
    score integer NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    reviewer_id uuid NOT NULL,
    comment character varying(1000),
    status character varying(255) NOT NULL,
    CONSTRAINT performance_reviews_status_check CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'SUBMITTED'::character varying, 'COMPLETED'::character varying])::text[])))
);


ALTER TABLE public.performance_reviews OWNER TO workpulse;

--
-- TOC entry 230 (class 1259 OID 57720)
-- Name: permissions; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.permissions (
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    name character varying(100) NOT NULL,
    description character varying(255) NOT NULL
);


ALTER TABLE public.permissions OWNER TO workpulse;

--
-- TOC entry 231 (class 1259 OID 57727)
-- Name: role_permissions; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.role_permissions (
    permission_id uuid NOT NULL,
    role_id uuid NOT NULL
);


ALTER TABLE public.role_permissions OWNER TO workpulse;

--
-- TOC entry 232 (class 1259 OID 57732)
-- Name: roles; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.roles (
    system_role boolean NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    name character varying(100) NOT NULL,
    description character varying(255) NOT NULL
);


ALTER TABLE public.roles OWNER TO workpulse;

--
-- TOC entry 233 (class 1259 OID 57739)
-- Name: shifts; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.shifts (
    active boolean NOT NULL,
    break_minutes integer NOT NULL,
    end_time time(6) without time zone NOT NULL,
    start_time time(6) without time zone NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    name character varying(100) NOT NULL,
    description character varying(500)
);


ALTER TABLE public.shifts OWNER TO workpulse;

--
-- TOC entry 234 (class 1259 OID 57746)
-- Name: users; Type: TABLE; Schema: public; Owner: workpulse
--

CREATE TABLE public.users (
    enabled boolean NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    id uuid NOT NULL,
    organization_id uuid NOT NULL,
    role_id uuid,
    email character varying(255) NOT NULL,
    password character varying(255) NOT NULL,
    role character varying(255) NOT NULL,
    CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['SUPER_ADMIN'::character varying, 'ADMIN'::character varying, 'MANAGER'::character varying, 'EMPLOYEE'::character varying])::text[])))
);


ALTER TABLE public.users OWNER TO workpulse;

--
-- TOC entry 3359 (class 2606 OID 57621)
-- Name: attendances attendances_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.attendances
    ADD CONSTRAINT attendances_pkey PRIMARY KEY (id);


--
-- TOC entry 3367 (class 2606 OID 57632)
-- Name: audit_logs audit_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);


--
-- TOC entry 3369 (class 2606 OID 57640)
-- Name: departments departments_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.departments
    ADD CONSTRAINT departments_pkey PRIMARY KEY (id);


--
-- TOC entry 3371 (class 2606 OID 57648)
-- Name: documents documents_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.documents
    ADD CONSTRAINT documents_pkey PRIMARY KEY (id);


--
-- TOC entry 3373 (class 2606 OID 57650)
-- Name: documents documents_stored_file_name_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.documents
    ADD CONSTRAINT documents_stored_file_name_key UNIQUE (stored_file_name);


--
-- TOC entry 3375 (class 2606 OID 57660)
-- Name: employees employees_email_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.employees
    ADD CONSTRAINT employees_email_key UNIQUE (email);


--
-- TOC entry 3377 (class 2606 OID 57658)
-- Name: employees employees_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.employees
    ADD CONSTRAINT employees_pkey PRIMARY KEY (id);


--
-- TOC entry 3356 (class 2606 OID 57612)
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

--
-- TOC entry 3379 (class 2606 OID 57667)
-- Name: holidays holidays_organization_id_holiday_date_name_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT holidays_organization_id_holiday_date_name_key UNIQUE (organization_id, holiday_date, name);


--
-- TOC entry 3381 (class 2606 OID 57665)
-- Name: holidays holidays_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT holidays_pkey PRIMARY KEY (id);


--
-- TOC entry 3386 (class 2606 OID 57676)
-- Name: leave_requests leave_requests_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.leave_requests
    ADD CONSTRAINT leave_requests_pkey PRIMARY KEY (id);


--
-- TOC entry 3388 (class 2606 OID 57684)
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- TOC entry 3390 (class 2606 OID 57691)
-- Name: organization_settings organization_settings_organization_id_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.organization_settings
    ADD CONSTRAINT organization_settings_organization_id_key UNIQUE (organization_id);


--
-- TOC entry 3392 (class 2606 OID 57689)
-- Name: organization_settings organization_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.organization_settings
    ADD CONSTRAINT organization_settings_pkey PRIMARY KEY (id);


--
-- TOC entry 3394 (class 2606 OID 57701)
-- Name: organizations organizations_email_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.organizations
    ADD CONSTRAINT organizations_email_key UNIQUE (email);


--
-- TOC entry 3396 (class 2606 OID 57699)
-- Name: organizations organizations_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.organizations
    ADD CONSTRAINT organizations_pkey PRIMARY KEY (id);


--
-- TOC entry 3401 (class 2606 OID 57707)
-- Name: payrolls payrolls_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.payrolls
    ADD CONSTRAINT payrolls_pkey PRIMARY KEY (id);


--
-- TOC entry 3409 (class 2606 OID 57717)
-- Name: performance_reviews performance_reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.performance_reviews
    ADD CONSTRAINT performance_reviews_pkey PRIMARY KEY (id);


--
-- TOC entry 3413 (class 2606 OID 57726)
-- Name: permissions permissions_name_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.permissions
    ADD CONSTRAINT permissions_name_key UNIQUE (name);


--
-- TOC entry 3415 (class 2606 OID 57724)
-- Name: permissions permissions_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.permissions
    ADD CONSTRAINT permissions_pkey PRIMARY KEY (id);


--
-- TOC entry 3417 (class 2606 OID 57731)
-- Name: role_permissions role_permissions_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.role_permissions
    ADD CONSTRAINT role_permissions_pkey PRIMARY KEY (permission_id, role_id);


--
-- TOC entry 3419 (class 2606 OID 57738)
-- Name: roles roles_organization_id_name_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_organization_id_name_key UNIQUE (organization_id, name);


--
-- TOC entry 3421 (class 2606 OID 57736)
-- Name: roles roles_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_pkey PRIMARY KEY (id);


--
-- TOC entry 3423 (class 2606 OID 57745)
-- Name: shifts shifts_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.shifts
    ADD CONSTRAINT shifts_pkey PRIMARY KEY (id);


--
-- TOC entry 3403 (class 2606 OID 57709)
-- Name: payrolls uk_employee_payroll_period; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.payrolls
    ADD CONSTRAINT uk_employee_payroll_period UNIQUE (employee_id, payroll_period);


--
-- TOC entry 3365 (class 2606 OID 57623)
-- Name: attendances uk_employee_work_date; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.attendances
    ADD CONSTRAINT uk_employee_work_date UNIQUE (employee_id, work_date);


--
-- TOC entry 3411 (class 2606 OID 57719)
-- Name: performance_reviews uk_performance_employee_period; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.performance_reviews
    ADD CONSTRAINT uk_performance_employee_period UNIQUE (employee_id, review_period);


--
-- TOC entry 3425 (class 2606 OID 57755)
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- TOC entry 3427 (class 2606 OID 57753)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- TOC entry 3357 (class 1259 OID 57613)
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: workpulse
--

--
-- TOC entry 3360 (class 1259 OID 57756)
-- Name: idx_attendance_employee; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_attendance_employee ON public.attendances USING btree (employee_id);


--
-- TOC entry 3361 (class 1259 OID 57759)
-- Name: idx_attendance_employee_date; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_attendance_employee_date ON public.attendances USING btree (employee_id, work_date);


--
-- TOC entry 3362 (class 1259 OID 57758)
-- Name: idx_attendance_status; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_attendance_status ON public.attendances USING btree (status);


--
-- TOC entry 3363 (class 1259 OID 57757)
-- Name: idx_attendance_work_date; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_attendance_work_date ON public.attendances USING btree (work_date);


--
-- TOC entry 3382 (class 1259 OID 57760)
-- Name: idx_leave_employee; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_leave_employee ON public.leave_requests USING btree (employee_id);


--
-- TOC entry 3383 (class 1259 OID 57762)
-- Name: idx_leave_start_date; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_leave_start_date ON public.leave_requests USING btree (start_date);


--
-- TOC entry 3384 (class 1259 OID 57761)
-- Name: idx_leave_status; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_leave_status ON public.leave_requests USING btree (status);


--
-- TOC entry 3397 (class 1259 OID 57763)
-- Name: idx_payroll_employee; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_payroll_employee ON public.payrolls USING btree (employee_id);


--
-- TOC entry 3398 (class 1259 OID 57764)
-- Name: idx_payroll_period; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_payroll_period ON public.payrolls USING btree (payroll_period);


--
-- TOC entry 3399 (class 1259 OID 57765)
-- Name: idx_payroll_status; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_payroll_status ON public.payrolls USING btree (status);


--
-- TOC entry 3404 (class 1259 OID 57766)
-- Name: idx_performance_employee; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_performance_employee ON public.performance_reviews USING btree (employee_id);


--
-- TOC entry 3405 (class 1259 OID 57768)
-- Name: idx_performance_period; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_performance_period ON public.performance_reviews USING btree (review_period);


--
-- TOC entry 3406 (class 1259 OID 57767)
-- Name: idx_performance_reviewer; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_performance_reviewer ON public.performance_reviews USING btree (reviewer_id);


--
-- TOC entry 3407 (class 1259 OID 57769)
-- Name: idx_performance_status; Type: INDEX; Schema: public; Owner: workpulse
--

CREATE INDEX idx_performance_status ON public.performance_reviews USING btree (status);


--
-- TOC entry 3428 (class 2606 OID 57770)
-- Name: attendances fk2mia0pcnmy2nddwedvfrt0w08; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.attendances
    ADD CONSTRAINT fk2mia0pcnmy2nddwedvfrt0w08 FOREIGN KEY (employee_id) REFERENCES public.employees(id);


--
-- TOC entry 3442 (class 2606 OID 57845)
-- Name: performance_reviews fk57bxpu5rccy6vvcqolbnbqal0; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.performance_reviews
    ADD CONSTRAINT fk57bxpu5rccy6vvcqolbnbqal0 FOREIGN KEY (reviewer_id) REFERENCES public.employees(id);


--
-- TOC entry 3438 (class 2606 OID 57820)
-- Name: notifications fk5ke2wwe92aixvisnkqvfrxb1c; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT fk5ke2wwe92aixvisnkqvfrxb1c FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3430 (class 2606 OID 57780)
-- Name: departments fk69kdxq27lkb5p622ypc93tcr4; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.departments
    ADD CONSTRAINT fk69kdxq27lkb5p622ypc93tcr4 FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3436 (class 2606 OID 57810)
-- Name: leave_requests fk6knepvdp7rg12739qryd09kfk; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.leave_requests
    ADD CONSTRAINT fk6knepvdp7rg12739qryd09kfk FOREIGN KEY (approved_by) REFERENCES public.employees(id);


--
-- TOC entry 3443 (class 2606 OID 57840)
-- Name: performance_reviews fk75f19q3rvitsw5bl5o3k0lirt; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.performance_reviews
    ADD CONSTRAINT fk75f19q3rvitsw5bl5o3k0lirt FOREIGN KEY (employee_id) REFERENCES public.employees(id);


--
-- TOC entry 3439 (class 2606 OID 57825)
-- Name: notifications fk9y21adhxn0ayjhfocscqox7bh; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT fk9y21adhxn0ayjhfocscqox7bh FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- TOC entry 3440 (class 2606 OID 57830)
-- Name: organization_settings fkbaksp6cwe9kw9gpwf2u9mk9b6; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.organization_settings
    ADD CONSTRAINT fkbaksp6cwe9kw9gpwf2u9mk9b6 FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3444 (class 2606 OID 57850)
-- Name: role_permissions fkegdk29eiy7mdtefy5c7eirr6e; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.role_permissions
    ADD CONSTRAINT fkegdk29eiy7mdtefy5c7eirr6e FOREIGN KEY (permission_id) REFERENCES public.permissions(id);


--
-- TOC entry 3447 (class 2606 OID 57865)
-- Name: shifts fkf7d5wtfrbtgtu8gp7p9gjhamf; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.shifts
    ADD CONSTRAINT fkf7d5wtfrbtgtu8gp7p9gjhamf FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3433 (class 2606 OID 57795)
-- Name: employees fkgy4qe3dnqrm3ktd76sxp7n4c2; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.employees
    ADD CONSTRAINT fkgy4qe3dnqrm3ktd76sxp7n4c2 FOREIGN KEY (department_id) REFERENCES public.departments(id);


--
-- TOC entry 3434 (class 2606 OID 57800)
-- Name: employees fkh62l7gpgesex8wjd6himtb3e1; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.employees
    ADD CONSTRAINT fkh62l7gpgesex8wjd6himtb3e1 FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3441 (class 2606 OID 57835)
-- Name: payrolls fkiyfp8uysuhgfkod3xcdhjm7qf; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.payrolls
    ADD CONSTRAINT fkiyfp8uysuhgfkod3xcdhjm7qf FOREIGN KEY (employee_id) REFERENCES public.employees(id);


--
-- TOC entry 3435 (class 2606 OID 57805)
-- Name: holidays fkjkdaufpmjt11pgo13f37mf3pu; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT fkjkdaufpmjt11pgo13f37mf3pu FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3431 (class 2606 OID 57785)
-- Name: documents fkl8t4kh93dtp8uak3pvg5cqgr7; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.documents
    ADD CONSTRAINT fkl8t4kh93dtp8uak3pvg5cqgr7 FOREIGN KEY (employee_id) REFERENCES public.employees(id);


--
-- TOC entry 3445 (class 2606 OID 57855)
-- Name: role_permissions fkn5fotdgk8d1xvo8nav9uv3muc; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.role_permissions
    ADD CONSTRAINT fkn5fotdgk8d1xvo8nav9uv3muc FOREIGN KEY (role_id) REFERENCES public.roles(id);


--
-- TOC entry 3429 (class 2606 OID 57775)
-- Name: audit_logs fko4xxts76i2fpxr7vkq0colatv; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT fko4xxts76i2fpxr7vkq0colatv FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3448 (class 2606 OID 57870)
-- Name: users fkp56c1712k691lhsyewcssf40f; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT fkp56c1712k691lhsyewcssf40f FOREIGN KEY (role_id) REFERENCES public.roles(id);


--
-- TOC entry 3432 (class 2606 OID 57790)
-- Name: documents fkpbrsr5kku9wmpho7w5gdykgj; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.documents
    ADD CONSTRAINT fkpbrsr5kku9wmpho7w5gdykgj FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3446 (class 2606 OID 57860)
-- Name: roles fkqjj9a6xa11cu9ch24cjo4a7lc; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT fkqjj9a6xa11cu9ch24cjo4a7lc FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3449 (class 2606 OID 57875)
-- Name: users fkqpugllwvyv37klq7ft9m8aqxk; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT fkqpugllwvyv37klq7ft9m8aqxk FOREIGN KEY (organization_id) REFERENCES public.organizations(id);


--
-- TOC entry 3437 (class 2606 OID 57815)
-- Name: leave_requests fkrxff2xg1kffbjfh5maxwoqyhw; Type: FK CONSTRAINT; Schema: public; Owner: workpulse
--

ALTER TABLE ONLY public.leave_requests
    ADD CONSTRAINT fkrxff2xg1kffbjfh5maxwoqyhw FOREIGN KEY (employee_id) REFERENCES public.employees(id);


-- Completed on 2026-08-04 01:32:11

--
-- PostgreSQL database dump complete
--
