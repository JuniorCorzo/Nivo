/** Application RBAC roles controlling route access and tenant capabilities. */
export type Role =
  | "SUPERADMIN"
  | "OWNER"
  | "MANAGER"
  | "OPERATOR"
  | "DRIVER"
  | "AUDITOR";
