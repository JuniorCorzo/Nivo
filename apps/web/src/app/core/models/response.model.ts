/** Standard API success response envelope wrapping payload `T`. */
export interface ResponseModel<T> {
  status: string;
  data: T;
  message: string;
  timestamp: string;
}

/** Standard API error response envelope returned on non-2xx HTTP responses. */
export interface ResponseErrorModel {
  status: string;
  error: string;
  code: string;
  message: string;
  timestamp: string;
}
