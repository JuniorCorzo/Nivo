import type { AuthenticationResponseDto } from "../api/generated/models";
import type { LoginResponseModel } from "../models/auth.model";

/** Maps an authentication API DTO into the frontend {@link LoginResponseModel}. */
export const mapToLoginResponseModel = (
  dto: AuthenticationResponseDto
): LoginResponseModel => ({
  accessToken: dto.accessToken,
  refreshToken: dto.refreshToken,
});
