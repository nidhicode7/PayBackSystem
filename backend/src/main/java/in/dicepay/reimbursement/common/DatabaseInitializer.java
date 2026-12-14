package in.dicepay.reimbursement.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import in.dicepay.reimbursement.config.AdminProperties;

import java.util.UUID;

/**
 * Runs on application startup to ensure that the required PostgreSQL
 * enum types, tables, indexes, constraints, and extensions exist.
 *
 * <p>This acts as an <em>idempotent</em> initial migration — every DDL
 * statement uses {@code IF NOT EXISTS} or equivalent guards so that it is
 * safe to run on every boot.</p>
 *
 * <p>JPA's {@code ddl-auto} is set to {@code validate} in production so
 * that Hibernate verifies the schema but never mutates it. This class is
 * the <b>single source of truth</b> for schema creation.</p>
 */
@Component
@Order(1)
public class DatabaseInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    public DatabaseInitializer(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder,
                               AdminProperties adminProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.adminProperties = adminProperties;
    }

    @Override
    public void run(String... args) {
        log.info("Starting database schema initialisation …");

        createExtensions();
        createEnumTypes();
        createUsersTable();
        createExpenseClaimsTable();
        createConversationsTable();
        createMessagesTable();
        addForeignKeys();
        seedAdminUser();

        log.info("Database schema initialisation completed successfully.");
    }

    // ------------------------------------------------------------------
    // Extensions
    // ------------------------------------------------------------------

    private void createExtensions() {
        jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS \"uuid-ossp\"");
        log.debug("Extension uuid-ossp ensured.");
    }

    // ------------------------------------------------------------------
    // Enum types
    // ------------------------------------------------------------------

    private void createEnumTypes() {
        createEnumIfNotExists("user_role", "'EMPLOYEE', 'ADMIN'");
        createEnumIfNotExists("claim_status", "'PENDING', 'APPROVED', 'REJECTED', 'REQUEST_FOR_REOPENING'");
        createEnumIfNotExists("expense_category", "'TRAVEL', 'MEALS', 'SUPPLIES'");
    }

    private void createEnumIfNotExists(String typeName, String values) {
        String ddl = "DO $$ BEGIN CREATE TYPE public." + typeName
                + " AS ENUM (" + values + "); "
                + "EXCEPTION WHEN duplicate_object THEN NULL; END $$";
        jdbcTemplate.execute(ddl);
        log.info("Enum type ensured: {}", typeName);
    }

    // ------------------------------------------------------------------
    // Tables
    // ------------------------------------------------------------------
    /*
    * @author Nidhishaa
     */
    private void createUsersTable() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS public.users (
                    id            uuid          NOT NULL DEFAULT uuid_generate_v4(),
                    name          varchar       NOT NULL,
                    email         varchar       NOT NULL,
                    password_hash text          NOT NULL,
                    role          user_role     NOT NULL DEFAULT 'EMPLOYEE',
                    created_at    timestamptz   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (id),
                    CONSTRAINT users_email_unique UNIQUE (email)
                )
                """);

        jdbcTemplate.execute("""
                ALTER TABLE public.users
                ALTER COLUMN created_at SET DEFAULT CURRENT_TIMESTAMP
                """);

        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS users_idx_users_role
                ON public.users (role)
                """);

        log.info("Table 'users' ensured with indexes.");
    }
   
    private void createExpenseClaimsTable() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS public.expense_claims (
                    id            uuid              NOT NULL DEFAULT uuid_generate_v4(),
                    user_id       uuid              NOT NULL,
                    title         varchar(255)      NOT NULL,
                    expense_type  expense_category  NOT NULL,
                    amount        numeric(19, 2)    NOT NULL,
                    description   text              NOT NULL,
                    expense_date  date              NOT NULL,
                    receipt_path  text,
                    status        claim_status      NOT NULL DEFAULT 'PENDING',
                    created_at    timestamptz       NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at    timestamptz,
                    admin_comment text,
                    reviewed_by   uuid,
                    reviewed_at   timestamptz,
                    blocked       boolean           NOT NULL DEFAULT false,
                    version       bigint            NOT NULL DEFAULT 0,
                    PRIMARY KEY (id),
                    CHECK (amount > 0),
                    CHECK (
                        (status IN ('PENDING') AND reviewed_by IS NULL AND reviewed_at IS NULL)
                        OR
                        (status IN ('APPROVED','REJECTED','REQUEST_FOR_REOPENING') AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
                    )
                )
                """);

        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_created
                ON public.expense_claims (created_at)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_amount
                ON public.expense_claims (amount)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_expense_date
                ON public.expense_claims (expense_date)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_expense_type
                ON public.expense_claims (expense_type)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_user_created
                ON public.expense_claims (user_id, created_at)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_reviewed_by
                ON public.expense_claims (reviewed_by)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_status_created
                ON public.expense_claims (status, created_at)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_status
                ON public.expense_claims (status)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS expense_claims_idx_expense_claims_user_id
                ON public.expense_claims (user_id)
                """);

        log.info("Table 'expense_claims' ensured with indexes.");

        // Add title, blocked, updated_at and version columns if they don't exist (for existing databases)
        jdbcTemplate.execute("""
                DO $$ BEGIN
                    ALTER TABLE public.expense_claims ADD COLUMN IF NOT EXISTS title varchar(255) NOT NULL DEFAULT '';
                    ALTER TABLE public.expense_claims ADD COLUMN IF NOT EXISTS blocked boolean NOT NULL DEFAULT false;
                    ALTER TABLE public.expense_claims ADD COLUMN IF NOT EXISTS updated_at timestamptz;
                    ALTER TABLE public.expense_claims ADD COLUMN IF NOT EXISTS version bigint NOT NULL DEFAULT 0;
                EXCEPTION WHEN others THEN NULL;
                END $$
                """);
        log.info("Columns 'title', 'blocked', 'updated_at' and 'version' ensured on 'expense_claims'.");

        // Fix CHECK constraint for existing databases: REQUEST_FOR_REOPENING must
        // allow reviewed_by/reviewed_at to be NOT NULL (the previous reviewer is preserved).
        jdbcTemplate.execute("""
                DO $$ BEGIN
                    ALTER TABLE public.expense_claims DROP CONSTRAINT IF EXISTS expense_claims_check1;
                    ALTER TABLE public.expense_claims DROP CONSTRAINT IF EXISTS expense_claims_check;
                    ALTER TABLE public.expense_claims ADD CONSTRAINT expense_claims_status_review_check CHECK (
                        (status IN ('PENDING') AND reviewed_by IS NULL AND reviewed_at IS NULL)
                        OR
                        (status IN ('APPROVED','REJECTED','REQUEST_FOR_REOPENING') AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
                    );
                EXCEPTION WHEN duplicate_object THEN NULL;
                END $$
                """);
        log.info("CHECK constraint 'expense_claims_status_review_check' ensured.");
    }

    private void createConversationsTable() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS public.conversations (
                    id            uuid          NOT NULL DEFAULT uuid_generate_v4(),
                    claim_id      uuid,
                    employee_id   uuid          NOT NULL,
                    admin_id      uuid,
                    created_at    timestamptz   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (id)
                )
                """);

        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS conversations_idx_conversations_claim_id
                ON public.conversations (claim_id)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS conversations_idx_conversations_employee_id
                ON public.conversations (employee_id)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS conversations_idx_conversations_admin_id
                ON public.conversations (admin_id)
                """);

        // Ensure admin_id is nullable (fixes existing tables created with NOT NULL)
        jdbcTemplate.execute("""
                ALTER TABLE public.conversations ALTER COLUMN admin_id DROP NOT NULL
                """);

        log.info("Table 'conversations' ensured with indexes.");
    }

    private void createMessagesTable() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS public.messages (
                    id                uuid          NOT NULL DEFAULT uuid_generate_v4(),
                    conversation_id   uuid          NOT NULL,
                    sender_id         uuid          NOT NULL,
                    message           text          NOT NULL,
                    created_at        timestamptz   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (id)
                )
                """);

        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS messages_idx_messages_conversation_id
                ON public.messages (conversation_id)
                """);
        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS messages_idx_messages_sender_id
                ON public.messages (sender_id)
                """);

        log.info("Table 'messages' ensured with indexes.");
    }

    // ------------------------------------------------------------------
    // Foreign keys
    // ------------------------------------------------------------------

    private void addForeignKeys() {
        // expense_claims foreign keys
        addForeignKeyIfNotExists(
                "expense_claims",
                "fk_expense_claims_user_id_users_id",
                "FOREIGN KEY (user_id) REFERENCES public.users (id)"
        );

        addForeignKeyIfNotExists(
                "expense_claims",
                "fk_expense_claims_reviewed_by_users_id",
                "FOREIGN KEY (reviewed_by) REFERENCES public.users (id)"
        );

        // conversations foreign keys
        addForeignKeyIfNotExists(
                "conversations",
                "fk_conversations_claim_id_expense_claims_id",
                "FOREIGN KEY (claim_id) REFERENCES public.expense_claims (id)"
        );

        addForeignKeyIfNotExists(
                "conversations",
                "fk_conversations_employee_id_users_id",
                "FOREIGN KEY (employee_id) REFERENCES public.users (id)"
        );

        addForeignKeyIfNotExists(
                "conversations",
                "fk_conversations_admin_id_users_id",
                "FOREIGN KEY (admin_id) REFERENCES public.users (id)"
        );

        // messages foreign keys
        addForeignKeyIfNotExists(
                "messages",
                "fk_messages_conversation_id_conversations_id",
                "FOREIGN KEY (conversation_id) REFERENCES public.conversations (id)"
        );

        addForeignKeyIfNotExists(
                "messages",
                "fk_messages_sender_id_users_id",
                "FOREIGN KEY (sender_id) REFERENCES public.users (id)"
        );

        log.info("Foreign key constraints ensured.");
    }

    private void addForeignKeyIfNotExists(String table, String constraintName, String constraintDef) {
        String ddl = "DO $$ BEGIN "
                + "ALTER TABLE public." + table + " ADD CONSTRAINT " + constraintName + " " + constraintDef + "; "
                + "EXCEPTION WHEN duplicate_object THEN NULL; END $$";
        jdbcTemplate.execute(ddl);
        log.info("Constraint ensured: {} on {}", constraintName, table);
    }

    // ------------------------------------------------------------------
    // Admin user seeding
    // ------------------------------------------------------------------

    private void seedAdminUser() {
        UUID adminId = UUID.nameUUIDFromBytes(adminProperties.getEmail().getBytes());
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.users WHERE email = ?",
                Integer.class, adminProperties.getEmail());

        if (count != null && count == 0) {
            String encodedPassword = passwordEncoder.encode(adminProperties.getPassword());
            jdbcTemplate.update(
                    "INSERT INTO public.users (id, name, email, password_hash, role, created_at) VALUES (?, ?, ?, ?, 'ADMIN', CURRENT_TIMESTAMP)",
                    adminId, adminProperties.getName(), adminProperties.getEmail(), encodedPassword);
            log.info("Admin user seeded: {} ({})", adminProperties.getName(), adminProperties.getEmail());
        } else {
            // Update the existing admin row to have the deterministic UUID
            jdbcTemplate.update(
                    "UPDATE public.users SET id = ?, name = ?, role = 'ADMIN', created_at = COALESCE(created_at, CURRENT_TIMESTAMP) WHERE email = ?",
                    adminId, adminProperties.getName(), adminProperties.getEmail());
            log.info("Admin user already exists, ensured correct ID: {}", adminProperties.getEmail());
        }
    }
}
