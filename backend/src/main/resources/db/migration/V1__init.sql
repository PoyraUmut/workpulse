







CREATE TABLE public.attendances (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    check_in timestamp(6) without time zone NOT NULL,
    check_out timestamp(6) without time zone,
    notes character varying(500),
    overtime_minutes integer NOT NULL,
    status character varying(30) NOT NULL,
    work_date date NOT NULL,
    working_minutes integer NOT NULL,
    employee_id uuid NOT NULL,
    CONSTRAINT attendances_status_check CHECK (((status)::text = ANY (ARRAY[('PRESENT'::character varying)::text, ('ABSENT'::character varying)::text, ('ON_LEAVE'::character varying)::text])))
);




CREATE TABLE public.audit_logs (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    action character varying(50) NOT NULL,
    description character varying(255) NOT NULL,
    entity_id uuid NOT NULL,
    ip_address character varying(50),
    module character varying(50) NOT NULL,
    user_email character varying(150) NOT NULL,
    user_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    CONSTRAINT audit_logs_action_check CHECK (((action)::text = ANY ((ARRAY['CREATE'::character varying, 'UPDATE'::character varying, 'DELETE'::character varying, 'LOGIN'::character varying, 'LOGOUT'::character varying, 'APPROVE'::character varying, 'REJECT'::character varying, 'SUBMIT'::character varying, 'COMPLETE'::character varying, 'UPLOAD'::character varying, 'DOWNLOAD'::character varying, 'PAY'::character varying, 'CHECK_IN'::character varying, 'CHECK_OUT'::character varying])::text[]))),
    CONSTRAINT audit_logs_module_check CHECK (((module)::text = ANY ((ARRAY['AUTH'::character varying, 'ORGANIZATION'::character varying, 'ORGANIZATION_SETTINGS'::character varying, 'DEPARTMENT'::character varying, 'EMPLOYEE'::character varying, 'ROLE'::character varying, 'PERMISSION'::character varying, 'LEAVE'::character varying, 'ATTENDANCE'::character varying, 'PAYROLL'::character varying, 'PERFORMANCE_REVIEW'::character varying, 'SHIFT'::character varying, 'DOCUMENT'::character varying, 'HOLIDAY'::character varying, 'REPORT'::character varying, 'NOTIFICATION'::character varying])::text[])))
);




CREATE TABLE public.departments (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    description character varying(255),
    name character varying(100) NOT NULL,
    status character varying(255) NOT NULL,
    organization_id uuid NOT NULL,
    CONSTRAINT departments_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'PASSIVE'::character varying])::text[])))
);




CREATE TABLE public.documents (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    category character varying(255) NOT NULL,
    file_name character varying(255) NOT NULL,
    file_size bigint NOT NULL,
    file_type character varying(255) NOT NULL,
    storage_path character varying(255) NOT NULL,
    stored_file_name character varying(255) NOT NULL,
    employee_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    CONSTRAINT documents_category_check CHECK (((category)::text = ANY ((ARRAY['CONTRACT'::character varying, 'CERTIFICATE'::character varying, 'DIPLOMA'::character varying, 'CV'::character varying, 'IDENTITY'::character varying, 'OTHER'::character varying])::text[])))
);




CREATE TABLE public.employees (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    email character varying(255) NOT NULL,
    first_name character varying(50) NOT NULL,
    hire_date date NOT NULL,
    job_title character varying(100) NOT NULL,
    last_name character varying(50) NOT NULL,
    phone character varying(20) NOT NULL,
    salary numeric(12,2) NOT NULL,
    status character varying(255) NOT NULL,
    department_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    CONSTRAINT employees_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'ON_LEAVE'::character varying, 'INACTIVE'::character varying])::text[])))
);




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




CREATE TABLE public.holidays (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    holiday_date date NOT NULL,
    description character varying(255),
    name character varying(100) NOT NULL,
    recurring boolean NOT NULL,
    organization_id uuid NOT NULL
);




CREATE TABLE public.leave_requests (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    end_date date NOT NULL,
    leave_type character varying(30) NOT NULL,
    reason character varying(500),
    start_date date NOT NULL,
    status character varying(30) NOT NULL,
    total_days integer NOT NULL,
    employee_id uuid NOT NULL,
    approved_at timestamp(6) without time zone,
    approved_by uuid,
    CONSTRAINT leave_requests_leave_type_check CHECK (((leave_type)::text = ANY (ARRAY[('ANNUAL'::character varying)::text, ('SICK'::character varying)::text, ('UNPAID'::character varying)::text, ('MATERNITY'::character varying)::text, ('PATERNITY'::character varying)::text, ('OTHER'::character varying)::text]))),
    CONSTRAINT leave_requests_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('APPROVED'::character varying)::text, ('REJECTED'::character varying)::text])))
);




CREATE TABLE public.notifications (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    is_read boolean NOT NULL,
    message character varying(1000) NOT NULL,
    read_at timestamp(6) without time zone,
    title character varying(150) NOT NULL,
    type character varying(255) NOT NULL,
    organization_id uuid NOT NULL,
    user_id uuid NOT NULL,
    CONSTRAINT notifications_type_check CHECK (((type)::text = ANY ((ARRAY['GENERAL'::character varying, 'SYSTEM'::character varying, 'LEAVE'::character varying, 'ATTENDANCE'::character varying, 'PAYROLL'::character varying, 'PERFORMANCE'::character varying])::text[])))
);




CREATE TABLE public.organization_settings (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    annual_leave_days integer NOT NULL,
    payroll_day integer NOT NULL,
    probation_period_months integer NOT NULL,
    working_hours_end time(6) without time zone NOT NULL,
    working_hours_start time(6) without time zone NOT NULL,
    organization_id uuid NOT NULL,
    carry_over_leave boolean DEFAULT false NOT NULL,
    max_carry_over_days integer DEFAULT 0 NOT NULL,
    automatic_payroll boolean DEFAULT false NOT NULL,
    company_language character varying(10) DEFAULT 'en'::character varying NOT NULL
);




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




CREATE TABLE public.payrolls (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    base_salary numeric(12,2) NOT NULL,
    bonus numeric(12,2) NOT NULL,
    deduction numeric(12,2) NOT NULL,
    gross_salary numeric(12,2) NOT NULL,
    net_salary numeric(12,2) NOT NULL,
    overtime_payment numeric(12,2) NOT NULL,
    payment_date date,
    payroll_period date NOT NULL,
    status character varying(30) NOT NULL,
    employee_id uuid NOT NULL,
    CONSTRAINT payrolls_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'PAID'::character varying])::text[])))
);




CREATE TABLE public.performance_reviews (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    comment character varying(1000),
    review_date date,
    review_period date NOT NULL,
    score integer NOT NULL,
    status character varying(255) NOT NULL,
    employee_id uuid NOT NULL,
    reviewer_id uuid NOT NULL,
    CONSTRAINT performance_reviews_status_check CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'SUBMITTED'::character varying, 'COMPLETED'::character varying])::text[])))
);




CREATE TABLE public.permissions (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    description character varying(255) NOT NULL,
    name character varying(100) NOT NULL
);




CREATE TABLE public.role_permissions (
    role_id uuid NOT NULL,
    permission_id uuid NOT NULL
);




CREATE TABLE public.roles (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    description character varying(255) NOT NULL,
    name character varying(100) NOT NULL,
    system_role boolean NOT NULL,
    organization_id uuid NOT NULL
);




CREATE TABLE public.shifts (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    active boolean NOT NULL,
    break_minutes integer NOT NULL,
    description character varying(500),
    end_time time(6) without time zone NOT NULL,
    name character varying(100) NOT NULL,
    start_time time(6) without time zone NOT NULL,
    organization_id uuid NOT NULL
);




CREATE TABLE public.users (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    email character varying(255) NOT NULL,
    enabled boolean NOT NULL,
    password character varying(255) NOT NULL,
    role character varying(255) NOT NULL,
    organization_id uuid NOT NULL,
    role_id uuid,
    CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['SUPER_ADMIN'::character varying, 'ADMIN'::character varying, 'MANAGER'::character varying, 'EMPLOYEE'::character varying])::text[])))
);




    ADD CONSTRAINT attendances_pkey PRIMARY KEY (id);



    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);



    ADD CONSTRAINT departments_pkey PRIMARY KEY (id);



    ADD CONSTRAINT documents_pkey PRIMARY KEY (id);



    ADD CONSTRAINT employees_pkey PRIMARY KEY (id);



    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);



    ADD CONSTRAINT holidays_pkey PRIMARY KEY (id);



    ADD CONSTRAINT leave_requests_pkey PRIMARY KEY (id);



    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);



    ADD CONSTRAINT organization_settings_pkey PRIMARY KEY (id);



    ADD CONSTRAINT organizations_email_key UNIQUE (email);



    ADD CONSTRAINT organizations_pkey PRIMARY KEY (id);



    ADD CONSTRAINT payrolls_pkey PRIMARY KEY (id);



    ADD CONSTRAINT performance_reviews_pkey PRIMARY KEY (id);



    ADD CONSTRAINT permissions_pkey PRIMARY KEY (id);



    ADD CONSTRAINT role_permissions_pkey PRIMARY KEY (role_id, permission_id);



    ADD CONSTRAINT roles_pkey PRIMARY KEY (id);



    ADD CONSTRAINT shifts_pkey PRIMARY KEY (id);



    ADD CONSTRAINT uk6dotkott2kjsp8vw4d0m25fb7 UNIQUE (email);



    ADD CONSTRAINT uk99apxfoqoquiny4t2ihqr0jls UNIQUE (stored_file_name);



    ADD CONSTRAINT uk_employee_payroll_period UNIQUE (employee_id, payroll_period);



    ADD CONSTRAINT uk_employee_work_date UNIQUE (employee_id, work_date);



    ADD CONSTRAINT uk_performance_employee_period UNIQUE (employee_id, review_period);



    ADD CONSTRAINT ukj9xgmd0ya5jmus09o0b8pqrpb UNIQUE (email);



    ADD CONSTRAINT uklt5a859xw0aahswg2diq268c6 UNIQUE (organization_id, holiday_date, name);



    ADD CONSTRAINT ukogtyde3p678ej48s9ilm3wdj5 UNIQUE (organization_id, name);



    ADD CONSTRAINT ukpnvtwliis6p05pn6i3ndjrqt2 UNIQUE (name);



    ADD CONSTRAINT ukpvaf5lrlvqte57jpa89crhfso UNIQUE (organization_id);



    ADD CONSTRAINT users_pkey PRIMARY KEY (id);



CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);



CREATE INDEX idx_attendance_employee ON public.attendances USING btree (employee_id);



CREATE INDEX idx_attendance_employee_date ON public.attendances USING btree (employee_id, work_date);



CREATE INDEX idx_attendance_status ON public.attendances USING btree (status);



CREATE INDEX idx_attendance_work_date ON public.attendances USING btree (work_date);



CREATE INDEX idx_leave_employee ON public.leave_requests USING btree (employee_id);



CREATE INDEX idx_leave_start_date ON public.leave_requests USING btree (start_date);



CREATE INDEX idx_leave_status ON public.leave_requests USING btree (status);



CREATE INDEX idx_payroll_employee ON public.payrolls USING btree (employee_id);



CREATE INDEX idx_payroll_period ON public.payrolls USING btree (payroll_period);



CREATE INDEX idx_payroll_status ON public.payrolls USING btree (status);



CREATE INDEX idx_performance_employee ON public.performance_reviews USING btree (employee_id);



CREATE INDEX idx_performance_period ON public.performance_reviews USING btree (review_period);



CREATE INDEX idx_performance_reviewer ON public.performance_reviews USING btree (reviewer_id);



CREATE INDEX idx_performance_status ON public.performance_reviews USING btree (status);



    ADD CONSTRAINT fk2mia0pcnmy2nddwedvfrt0w08 FOREIGN KEY (employee_id) REFERENCES public.employees(id);



    ADD CONSTRAINT fk57bxpu5rccy6vvcqolbnbqal0 FOREIGN KEY (reviewer_id) REFERENCES public.employees(id);



    ADD CONSTRAINT fk5ke2wwe92aixvisnkqvfrxb1c FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fk69kdxq27lkb5p622ypc93tcr4 FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fk6knepvdp7rg12739qryd09kfk FOREIGN KEY (approved_by) REFERENCES public.employees(id);



    ADD CONSTRAINT fk75f19q3rvitsw5bl5o3k0lirt FOREIGN KEY (employee_id) REFERENCES public.employees(id);



    ADD CONSTRAINT fk9y21adhxn0ayjhfocscqox7bh FOREIGN KEY (user_id) REFERENCES public.users(id);



    ADD CONSTRAINT fkbaksp6cwe9kw9gpwf2u9mk9b6 FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkegdk29eiy7mdtefy5c7eirr6e FOREIGN KEY (permission_id) REFERENCES public.permissions(id);



    ADD CONSTRAINT fkf7d5wtfrbtgtu8gp7p9gjhamf FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkgy4qe3dnqrm3ktd76sxp7n4c2 FOREIGN KEY (department_id) REFERENCES public.departments(id);



    ADD CONSTRAINT fkh62l7gpgesex8wjd6himtb3e1 FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkiyfp8uysuhgfkod3xcdhjm7qf FOREIGN KEY (employee_id) REFERENCES public.employees(id);



    ADD CONSTRAINT fkjkdaufpmjt11pgo13f37mf3pu FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkl8t4kh93dtp8uak3pvg5cqgr7 FOREIGN KEY (employee_id) REFERENCES public.employees(id);



    ADD CONSTRAINT fkn5fotdgk8d1xvo8nav9uv3muc FOREIGN KEY (role_id) REFERENCES public.roles(id);



    ADD CONSTRAINT fko4xxts76i2fpxr7vkq0colatv FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkp56c1712k691lhsyewcssf40f FOREIGN KEY (role_id) REFERENCES public.roles(id);



    ADD CONSTRAINT fkpbrsr5kku9wmpho7w5gdykgj FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkqjj9a6xa11cu9ch24cjo4a7lc FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkqpugllwvyv37klq7ft9m8aqxk FOREIGN KEY (organization_id) REFERENCES public.organizations(id);



    ADD CONSTRAINT fkrxff2xg1kffbjfh5maxwoqyhw FOREIGN KEY (employee_id) REFERENCES public.employees(id);




