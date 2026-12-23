package com.ummm.dev5.routing.controller;

import com.ummm.dev2.enquiry.api.EnquiryApi.EnquiryDto;
import com.ummm.dev5.routing.service.ManagerEnquiryService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** GET /api/v1/manager/enquiries and /export.csv. ENQ-12. */
@RestController
@RequestMapping(ApiPaths.BASE + "/manager/enquiries")
public class ManagerEnquiryController {

    private final ManagerEnquiryService service;

    public ManagerEnquiryController(ManagerEnquiryService service) {
        this.service = service;
    }

    /** Filtered list, one page at a time. */
    @GetMapping
    @RequirePermission(Permissions.ENQUIRY_VIEW)
    public PageResponse<EnquiryDto> list(@RequestParam(required = false) String source,
                                         @RequestParam(required = false) String programme,
                                         @RequestParam(required = false) String entryPath,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return service.list(source, programme, entryPath, status, page, size);
    }

    /** Same filters, downloaded as a CSV file. */
    @GetMapping("/export.csv")
    @RequirePermission(Permissions.ENQUIRY_EXPORT)
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String source,
                                         @RequestParam(required = false) String programme,
                                         @RequestParam(required = false) String entryPath,
                                         @RequestParam(required = false) String status) {
        // \uFEFF at the start tells Excel the file is UTF-8
        String csv = "\uFEFF" + service.exportCsv(source, programme, entryPath, status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"enquiries.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}