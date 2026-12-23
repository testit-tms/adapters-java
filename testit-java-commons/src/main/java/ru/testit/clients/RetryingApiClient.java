package ru.testit.clients;

import ru.testit.adaptersapi.invoker.ApiClient;
import ru.testit.adaptersapi.invoker.ApiException;
import ru.testit.adaptersapi.invoker.ApiResponse;
import ru.testit.adaptersapi.invoker.Pair;

import jakarta.ws.rs.core.GenericType;
import java.util.List;
import java.util.Map;

final class RetryingApiClient extends ApiClient {
    RetryingApiClient(boolean disableCertificateValidation) {
        super(disableCertificateValidation);
    }

    @Override
    public <T> ApiResponse<T> invokeAPI(
            String operation,
            String path,
            String method,
            List<Pair> queryParams,
            Object body,
            Map<String, String> headerParams,
            Map<String, String> cookieParams,
            Map<String, Object> formParams,
            String accept,
            String contentType,
            String[] authNames,
            GenericType<T> returnType,
            boolean isBodyNullable) throws ApiException {
        return TmsNetworkRetry.call(operation + " " + method + " " + path, () -> super.invokeAPI(
                operation, path, method, queryParams, body, headerParams, cookieParams, formParams,
                accept, contentType, authNames, returnType, isBodyNullable));
    }
}
