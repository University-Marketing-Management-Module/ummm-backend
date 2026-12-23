package com.ummm.dev5.routing.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.shared.response.PageResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Manager's enquiry list and CSV export. The data comes from Dev2's EnquiryApi. ENQ-12. */
@Service
public class ManagerEnquiryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final EnquiryApi enquiries;

    public ManagerEnquiryService(EnquiryApi enquiries) {
        this.enquiries = enquiries;
    }

    /** One page of enquiries. A filter that is null or blank is ignored. */
    public PageResponse<EnquiryDto> list(String source, String programme, String entryPath,
                                         String status, int page, int size) {
        int safePage = Math.max(page, 0);                             // no negative pages
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);    // between 1 and 100
        return enquiries.search(filters(source, programme, entryPath, status), safePage, safeSize);
    }

    /** All matching enquiries as CSV text (not just one page). */
    public String exportCsv(String source, String programme, String entryPath, String status) {
        Map<String, String> filter = filters(source, programme, entryPath, status);
        List<EnquiryDto> all = new ArrayList<>();

        // Read page by page until we have everything
        int page = 0;
        PageResponse<EnquiryDto> result;
        do {
            result = enquiries.search(filter, page++, MAX_PAGE_SIZE);
            all.addAll(result.content());
        } while (!result.content().isEmpty() && all.size() < result.totalElements());

        // First line is the header, then one line per enquiry
        StringBuilder csv = new StringBuilder(
                "refNo,status,entryPath,programme,source,title,firstName,middleName,lastName,ageGroup,helpMessage\r\n");
        for (EnquiryDto e : all) {
            csv.append(String.join(",",
                            cell(e.refNo()), cell(e.status()), cell(e.entryPath()), cell(e.programme()),
                            cell(e.source()), cell(e.title()), cell(e.firstName()), cell(e.middleName()),
                            cell(e.lastName()), cell(e.ageGroup()), cell(e.helpMessage())))
                    .append("\r\n");
        }
        return csv.toString();
    }

    /** Keeps only the filters the user actually filled in. */
    private static Map<String, String> filters(String source, String programme,
                                               String entryPath, String status) {
        Map<String, String> filter = new HashMap<>();
        put(filter, "source", source);
        put(filter, "programme", programme);
        put(filter, "entryPath", entryPath);
        put(filter, "status", status);
        return filter;
    }

    private static void put(Map<String, String> filter, String key, String value) {
        if (value != null && !value.isBlank()) {
            filter.put(key, value.trim());
        }
    }

    /**
     * Makes one value safe for CSV: wraps it in quotes and doubles any quote inside.
     * Text starting with = + - @ gets a ' in front, so Excel does not run it as a formula.
     */
    private static String cell(String value) {
        if (value == null) {
            return "";
        }
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}