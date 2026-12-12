-- Harden nivo.refresh_saas_tenant_economics() so least-privilege runtime roles (e.g. nivo_api)
-- can refresh the owner-owned materialized view without owning the relation or holding DDL rights.
-- Pinning search_path prevents search_path hijacking under SECURITY DEFINER.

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
