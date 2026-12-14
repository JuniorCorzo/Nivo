import type { Role } from "../type/role.type";
import type { BaseModel } from "./base.model";
import type { TenantInfoModel } from "./tenants.model";

/** Persisted authenticated user entity including role and tenant membership. */
export type UserModel = BaseModel & {
  contactInfo: string;
  deletedAt?: Date | null;
  deletedBy?: string | null;
  email: string;
  fullName: string;
  role: Role;
  tenant: TenantInfoModel;
};

/** Lightweight user summary embedded inside related resources (e.g., parking lot owner). */
export interface UserInfoModel {
  id: string;
  fullName: string;
  email: string;
  role: Role;
  contactInfo: string;
}

/** Email and password credentials submitted to the login endpoint. */
export interface UserCredentialsModel {
  email: string;
  password: string;
}

/** User registration fields submitted when creating a new tenant owner account. */
export interface RegisterUserModel {
  fullName: string;
  email: string;
  contactInfo: string;
  password: string;
}
