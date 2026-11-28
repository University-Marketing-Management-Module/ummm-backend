package com.ummm.shared.response;
import java.util.Map;
/** The one error shape for all endpoints. */
public record ApiError(int status, String code, String message, Map<String,String> fields) {}
