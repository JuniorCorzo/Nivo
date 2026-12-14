import type { HttpInterceptorFn } from "@angular/common/http";

import { ADD_WITH_CREDENTIALS } from "../context/add-with-credentials.token";

/**
 * HTTP interceptor that clones requests with `withCredentials: true` when {@link ADD_WITH_CREDENTIALS} is enabled in the request context.
 */
export const addWithCredentialsInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.context.get(ADD_WITH_CREDENTIALS)) {
    return next(req);
  }
  return next(req.clone({ withCredentials: true }));
};
