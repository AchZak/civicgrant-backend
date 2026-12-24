-- Lets one environment's app sign in to PostgreSQL with its managed identity, and reach only its own database.
-- Run by hand by the server's Entra administrator: infra/bootstrap/database-role.md. Safe to run again.

\set ON_ERROR_STOP on

SELECT :{?app_role} AND :{?app_object_id} AND :{?database} AS variables_set \gset
\if :variables_set
\else
  \echo 'Pass -v app_role=... -v app_object_id=... -v database=... (see infra/bootstrap/database-role.md).'
  DO $$ BEGIN RAISE EXCEPTION 'missing psql variable'; END $$;
\endif

-- The identity's principal id. Its client id is a GUID too, so this can't catch a mix-up.
SELECT :'app_object_id' ~* '^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$' AS object_id_valid \gset
\if :object_id_valid
\else
  DO $$ BEGIN RAISE EXCEPTION 'app_object_id is not a GUID'; END $$;
\endif

SELECT EXISTS (SELECT 1 FROM pg_catalog.pg_database WHERE datname = :'database') AS database_exists \gset
\if :database_exists
\else
  DO $$ BEGIN RAISE EXCEPTION 'database not found: deploy shared.bicep first'; END $$;
\endif

-- When anyone but the owner grants rights on a database, PostgreSQL only warns and changes nothing.
SELECT pg_catalog.pg_get_userbyid(datdba) AS database_owner,
       pg_catalog.pg_has_role(current_user, datdba, 'USAGE') AS acts_as_owner
  FROM pg_catalog.pg_database
 WHERE datname = :'database' \gset
\echo 'Signed in as' :USER '; database' :database 'is owned by' :database_owner
\if :acts_as_owner
\else
  DO $$ BEGIN RAISE EXCEPTION 'you cannot act as the database owner: see Troubleshooting in infra/bootstrap/database-role.md'; END $$;
\endif

BEGIN;

-- A recreated identity has a new object id. Mapping the role again keeps its schema and data; dropping it loses both.
SELECT EXISTS (SELECT 1 FROM pg_catalog.pg_roles WHERE rolname = :'app_role') AS role_exists \gset
\if :role_exists
  SELECT EXISTS (
           SELECT 1
             FROM pg_catalog.pg_seclabels
            WHERE provider = 'pgaadauth'
              AND objtype = 'role'
              AND objoid = (SELECT oid FROM pg_catalog.pg_roles WHERE rolname = :'app_role')
              AND position(lower('oid=' || :'app_object_id') IN lower(label)) > 0
         ) AS role_mapped \gset
  \if :role_mapped
    \echo 'Role' :app_role 'already mapped to' :app_object_id ': unchanged.'
  \else
    \echo 'Role' :app_role 'exists with another object id: mapping it to' :app_object_id
    \set entra_label 'aadauth,oid=' :app_object_id ',type=service'
    SECURITY LABEL FOR "pgaadauth" ON ROLE :"app_role" IS :'entra_label';
  \endif
\else
  \echo 'Creating role' :app_role 'for object id' :app_object_id
  SELECT pg_catalog.pgaadauth_create_principal_with_oid(:'app_role', :'app_object_id', 'service', false, false);
\endif

-- By default every role may connect to every database, the other environments' apps included.
REVOKE ALL ON DATABASE :"database" FROM PUBLIC;
GRANT CONNECT, CREATE ON DATABASE :"database" TO :"app_role";

-- Asked for two privileges at once, has_database_privilege is true when either is held.
SELECT EXISTS (
         SELECT 1
           FROM pg_catalog.pg_seclabels
          WHERE provider = 'pgaadauth'
            AND objtype = 'role'
            AND objoid = (SELECT oid FROM pg_catalog.pg_roles WHERE rolname = :'app_role')
            AND position(lower('oid=' || :'app_object_id') IN lower(label)) > 0
       )
       AND pg_catalog.has_database_privilege(:'app_role', :'database', 'CONNECT')
       AND pg_catalog.has_database_privilege(:'app_role', :'database', 'CREATE')
       AND NOT pg_catalog.has_database_privilege('public', :'database', 'CONNECT')
       AS verified \gset

\if :verified
  COMMIT;
  \echo 'Done:' :app_role 'may sign in with its identity and use' :database ', and no other role may connect to it.'
\else
  \echo 'Verification failed: rolling back. Nothing was changed.'
  DO $$ BEGIN RAISE EXCEPTION 'verification failed'; END $$;
\endif
