-- Harden nivo.refresh_saas_tenant_economics() so least-privilege runtime roles (e.g. nivo_api)
-- can refresh the owner-owned materialized view without owning the relation or holding DDL rights.
-- Pinning search_path prevents search_path hijacking under SECURITY DEFINER.

DO $$
DECLARE
    v_mv_owner TEXT;
    v_fn_owner TEXT;
BEGIN
    SELECT pg_get_userbyid(c.relowner)
    INTO v_mv_owner
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'nivo'
      AND c.relname = 'mv_saas_tenant_economics'
      AND c.relkind = 'm';

    IF v_mv_owner IS DISTINCT FROM current_user THEN
        RAISE EXCEPTION 'Migration V14 requires current_user (%) to own nivo.mv_saas_tenant_economics (current owner: %). Transfer ownership to the migration role before running V14.', current_user, v_mv_owner;
    END IF;

    SELECT pg_get_userbyid(p.proowner)
    INTO v_fn_owner
    FROM pg_proc p
    JOIN pg_namespace n ON n.oid = p.pronamespace
    WHERE n.nspname = 'nivo'
      AND p.proname = 'refresh_saas_tenant_economics'
      AND p.pronargs = 0;

    IF v_fn_owner IS NOT NULL AND v_fn_owner IS DISTINCT FROM current_user THEN
        RAISE EXCEPTION 'Migration V14 requires current_user (%) to own nivo.refresh_saas_tenant_economics() (current owner: %). Transfer ownership to the migration role before running V14.', current_user, v_fn_owner;
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION nivo.refresh_saas_tenant_economics()
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, nivo
AS $$
BEGIN
    REFRESH MATERIALIZED VIEW CONCURRENTLY nivo.mv_saas_tenant_economics;
END;
$$;

REVOKE ALL ON FUNCTION nivo.refresh_saas_tenant_economics() FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'nivo_api') THEN
        GRANT EXECUTE ON FUNCTION nivo.refresh_saas_tenant_economics() TO nivo_api;
    END IF;
END;
$$;
