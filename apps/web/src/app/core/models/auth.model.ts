import type { RegisterUserModel } from "./user.model";

/** Access and refresh JWT pair returned after successful authentication. */
export interface LoginResponseModel {
  accessToken: string;
  refreshToken: string;
}

/** Registration payload for creating a new tenant organization and its initial owner account. */
export interface RegisterTenant {
  companyName: string;
  user: RegisterUserModel;
}
