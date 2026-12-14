import { HttpContextToken } from "@angular/common/http";

/**
 * HTTP context token controlling whether `authInterceptor` attaches the Bearer access token header.
 * Defaults to `true`.
 */
export const AUTHORIZED = new HttpContextToken(() => true);
