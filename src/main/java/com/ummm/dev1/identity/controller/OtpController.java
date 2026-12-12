package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.api.OtpApi;
import com.ummm.dev1.identity.dto.*;
import com.ummm.shared.config.ApiPaths;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** POST /api/v1/otp/send and /verify (public, rate limiting comes in a later sprint). ENQ-04. Owner: Dev1. */
@RestController
@RequestMapping(ApiPaths.BASE + "/otp")
public class OtpController {
    private final OtpApi otp;

    public OtpController(OtpApi otp) { this.otp = otp; }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(@Valid @RequestBody OtpSendRequest request) {
        otp.send(request.channel(), request.target(), request.purpose());
    }

    @PostMapping("/verify")
    public OtpVerifyResponse verify(@Valid @RequestBody OtpVerifyRequest request) {
        return new OtpVerifyResponse(otp.verify(request.channel(), request.target(), request.purpose(), request.code()));
    }
}