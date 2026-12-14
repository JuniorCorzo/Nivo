/** Badge color variants supported in `PageHeaderComponent`. */
export type PageHeaderBadgeVariant =
  | "info"
  | "success"
  | "warning"
  | "destructive"
  | "secondary";

/** Single breadcrumb segment rendered in `PageHeaderBreadcrumbsComponent`. */
export interface PageHeaderBreadcrumbItem {
  label: string;
  url?: string;
  icon?: string;
  isParking?: boolean;
}

/** Resolves a Lucide icon name for a breadcrumb item using its explicit icon, parking flag, or label keywords. */
export const resolveBreadcrumbIcon = (
  item: PageHeaderBreadcrumbItem
): string => {
  if (item.icon) {
    return item.icon;
  }
  if (item.url === "/app" || item.label.toLowerCase() === "home") {
    return "lucideHome";
  }
  if (item.isParking) {
    return "lucideBuilding2";
  }
  const lower = item.label.toLowerCase();
  if (lower.includes("parqueadero") || lower.includes("sede")) {
    return "lucideParkingSquare";
  }
  if (lower.includes("plaza")) {
    return "lucideLayoutGrid";
  }
  if (lower.includes("tarifa")) {
    return "lucideCoins";
  }
  if (lower.includes("operaci")) {
    return "lucideCar";
  }
  if (lower.includes("ticket")) {
    return "lucideTicket";
  }
  return "lucideLayoutDashboard";
};
