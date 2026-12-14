import type { CreatedUserDto, UserDto } from "../api/generated/models";
import type { RegisterUserModel, UserModel } from "../models/user.model";

/** Maps a user API DTO into a {@link UserModel} with parsed `Date` fields and default role fallback. */
export const mapToUserModel = (data: UserDto): UserModel => ({
  contactInfo: data.contactInfo ?? "",
  createdAt: data.createdAt ? new Date(data.createdAt) : new Date(),
  deletedAt: data.deletedAt ? new Date(data.deletedAt) : null,
  deletedBy: data.deletedBy ?? null,
  email: data.email ?? "",
  fullName: data.fullName ?? "",
  id: data.id ?? "",
  role: data.role ?? "OPERATOR",
  tenant: {
    companyName: data.tenant?.companyName ?? "",
    id: data.tenant?.id ?? "",
  },
  updatedAt: data.updatedAt ? new Date(data.updatedAt) : new Date(),
});

/** Converts a {@link RegisterUserModel} into a `CreatedUserDto` payload. */
export const mapToCreatedRegisterDto = (
  model: RegisterUserModel
): CreatedUserDto => ({ ...model });
