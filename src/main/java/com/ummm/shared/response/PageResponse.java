package com.ummm.shared.response;
import java.util.List;
/** Standard list response. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements) {}
