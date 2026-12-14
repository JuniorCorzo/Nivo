import type {
  CreateRate,
  RatesDto,
  SimulateRateRequest,
  SimulateRateResponse,
  SpecialPoliciesDto,
  SpecialPoliciesInfo,
  UpdateRate,
} from "@core/api/generated/models";
import type {
  CreateRateModel,
  RateModel,
  SimulateRateParams,
  SimulateRateResult,
  SpecialPolicyModel,
  UpdateRateModel,
} from "@core/models/rate.model";

/** Maps a special policy DTO into a {@link SpecialPolicyModel}, or `undefined` when absent. */
export const mapToSpecialPolicyModel = (
  data?: SpecialPoliciesInfo | SpecialPoliciesDto | null
): SpecialPolicyModel | undefined => {
  if (!data) {
    return undefined;
  }
  /* SAFETY: Backend enum values for modifies match SpecialPolicyModel */
  const modifies = (data.modifies as SpecialPolicyModel["modifies"]) ?? "PRICE";
  /* SAFETY: Backend enum values for operation match SpecialPolicyModel */
  const operation =
    (data.operation as SpecialPolicyModel["operation"]) ?? "PERCENTAGE";

  return {
    active: data.active ?? true,
    id: data.id,
    modifies,
    name: data.name ?? "",
    operation,
    valueToModify: data.valueToModify ?? 0,
  };
};

/** Maps a rate API DTO into a normalized {@link RateModel}. */
export const mapToRateModel = (data: RatesDto): RateModel => ({
  createdAt: data.createdAt ?? "",
  description: data.description ?? "",
  id: data.id ?? "",
  minChargeTimeMinutes: data.minChargeTimeMinutes
    ? Math.trunc(Number(data.minChargeTimeMinutes)) || 0
    : 0,
  name: data.name ?? "",
  parkingId: data.parking?.id ?? "",
  pricePerUnit: data.pricePerUnit ?? 0,
  specialPolicy: mapToSpecialPolicyModel(data.specialPolicy),
  timeUnit: data.timeUnit ?? "HOURS",
  updatedAt: data.updatedAt ?? "",
  vehicleType: data.vehicleType ?? "CAR",
});

/** Serializes a {@link CreateRateModel} into the API `CreateRate` request body. */
export const mapToCreateRateDto = (model: CreateRateModel): CreateRate => ({
  description: model.description ?? "",
  minChargeTimeMinutes: model.minChargeTimeMinutes,
  name: model.name,
  parkingLotId: model.parkingId,
  pricePerUnit: model.pricePerUnit,
  specialPolicyId: model.specialPolicyId,
  timeUnit: model.timeUnit,
  vehicleType: model.vehicleType,
});

/** Serializes an {@link UpdateRateModel} into the API `UpdateRate` request body. */
export const mapToUpdateRateDto = (model: UpdateRateModel): UpdateRate => ({
  description: model.description ?? "",
  id: model.id,
  minChargeTimeMinutes: model.minChargeTimeMinutes ?? 0,
  name: model.name ?? "",
  pricePerUnit: model.pricePerUnit ?? 0,
  timeUnit: model.timeUnit ?? "HOURS",
  vehicleType: model.vehicleType ?? "CAR",
});

/** Form value shape collected by the rate creation and editing form. */
export interface RateFormData {
  name: string;
  description: string;
  vehicleType: RateModel["vehicleType"];
  timeUnit: RateModel["timeUnit"];
  pricePerUnit: number;
  minChargeTimeMinutes: number;
  specialPolicyId?: string | null;
}

/** Maps rate form values and target parking lot ID into a {@link CreateRateModel}. */
export const mapFormToCreateRateModel = (
  form: RateFormData,
  parkingId: string
): CreateRateModel => ({
  description: form.description.trim(),
  minChargeTimeMinutes: form.minChargeTimeMinutes,
  name: form.name.trim(),
  parkingId,
  pricePerUnit: form.pricePerUnit,
  specialPolicyId: form.specialPolicyId ?? undefined,
  timeUnit: form.timeUnit,
  vehicleType: form.vehicleType,
});

/** Maps rate form values and existing rate ID into an {@link UpdateRateModel}. */
export const mapFormToUpdateRateModel = (
  form: RateFormData,
  id: string
): UpdateRateModel => ({
  description: form.description.trim(),
  id,
  minChargeTimeMinutes: form.minChargeTimeMinutes,
  name: form.name.trim(),
  pricePerUnit: form.pricePerUnit,
  timeUnit: form.timeUnit,
  vehicleType: form.vehicleType,
});

/** Maps frontend simulation parameters into a `SimulateRateRequest`, omitting undefined optional fields. */
export const mapToSimulateRateRequest = (
  params: SimulateRateParams
): SimulateRateRequest => {
  const request: SimulateRateRequest = {
    gracePeriodMinutes: params.gracePeriodMinutes,
    ivaRate: params.ivaRate,
    minutesStayed: params.minutesStayed,
    pricePerUnit: params.pricePerUnit,
    timeUnit: params.timeUnit,
    vehicleType: params.vehicleType,
  };
  if (params.gracePeriodPrice !== undefined) {
    request.gracePeriodPrice = params.gracePeriodPrice;
  }
  if (params.minChargeTimeMinutes !== undefined) {
    request.minChargeTimeMinutes = params.minChargeTimeMinutes;
  }
  if (params.rateName !== undefined) {
    request.rateName = params.rateName;
  }
  if (params.specialPolicy !== undefined) {
    request.specialPolicy = params.specialPolicy;
  }
  return request;
};

/** Maps a rate simulation response DTO into a {@link SimulateRateResult}. */
export const mapToSimulateRateResult = (
  dto: SimulateRateResponse
): SimulateRateResult => ({
  breakpoints: (dto.breakpoints ?? []).map((line) => ({
    amount: line.amount ?? 0,
    concept: line.concept ?? "",
  })),
  ivaAmount: dto.ivaAmount ?? 0,
  ivaRate: dto.ivaRate ?? 0,
  name: dto.name ?? "",
  subtotal: dto.subtotal ?? 0,
  total: dto.total ?? 0,
});
