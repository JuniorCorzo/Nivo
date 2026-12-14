import { HttpContextToken } from "@angular/common/http";

/**
 * HTTP context token that opts a request into sending cookies/credentials via `addWithCredentialsInterceptor`.
 * Defaults to `false`.
 */
export const ADD_WITH_CREDENTIALS = new HttpContextToken(() => false);
