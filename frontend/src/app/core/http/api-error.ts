import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from '../models';

export function toApiError(error: unknown): ApiError {
  if (error instanceof HttpErrorResponse) {
    const body = error.error;
    if (body && typeof body === 'object' && 'code' in body && 'message' in body) {
      return {
        status: error.status,
        code: String(body.code),
        message: String(body.message),
        fieldErrors: Array.isArray(body.fieldErrors) ? body.fieldErrors : [],
        traceId: body.traceId ?? null,
      };
    }
    if (error.status === 0) {
      return { status: 0, code: 'NETWORK', message: '', fieldErrors: [] };
    }
    if (error.status === 502 || error.status === 503 || error.status === 504) {
      return { status: error.status, code: 'SERVER_STARTING', message: '', fieldErrors: [] };
    }
    return { status: error.status, code: 'UNKNOWN', message: error.message, fieldErrors: [] };
  }
  if (isApiError(error)) {
    return error;
  }
  return { status: -1, code: 'UNKNOWN', message: String(error), fieldErrors: [] };
}

export function isApiError(value: unknown): value is ApiError {
  return (
    !!value &&
    typeof value === 'object' &&
    'code' in value &&
    'status' in value &&
    'fieldErrors' in value
  );
}
