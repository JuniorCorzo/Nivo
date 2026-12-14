import type { RegisterTenantDto } from "@core/api/generated/models";
import type { RegisterTenant } from "@core/models/auth.model";
import type { TenantInfoModel } from "@core/models/tenants.model";

import { mapToCreatedRegisterDto } from "./user.mapper";

/** Normalizes tenant identity fields into a {@link TenantInfoModel}. */
export const mapToTenantInfoModel = (
  data: TenantInfoModel
): TenantInfoModel => ({
  companyName: data.companyName,
  id: data.id,
});

/** Serializes a {@link RegisterTenant} signup form payload into `RegisterTenantDto`. */
export const mapToRegisterTenantDto = (
  model: RegisterTenant
): RegisterTenantDto => ({
  companyName: model.companyName,
  user: mapToCreatedRegisterDto(model.user),
});
