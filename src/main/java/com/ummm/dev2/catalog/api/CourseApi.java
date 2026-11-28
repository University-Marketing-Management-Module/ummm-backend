package com.ummm.dev2.catalog.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev2 (catalog). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface CourseApi {
    record CourseDto(String id, String name) {}
    CourseDto getCourse(String id);
    List<Map<String,Object>> documents(String id);
    List<Map<String,Object>> fees(String id);
    List<Map<String,Object>> paymentStructures(String id);
    List<Map<String,Object>> intakes(String id);
}
