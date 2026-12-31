package com.ummm.shared.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** The default rate limit rules cover every public form, including start-application. No Spring context and no database needed. Owner: Dev1. */
class RateLimitDefaultRulesTest {
  private int post(RateLimitFilter filter, String path) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
    request.setRemoteAddr("9.9.9.9");
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(request, response, new MockFilterChain());
    return response.getStatus();
  }

  private RateLimitFilter filter() {
    return new RateLimitFilter(true, Clock.systemUTC(), RateLimitFilter.defaultRules(10, 10, 10, 2));
  }

  @Test void startApplicationIsLimitedLikeTheOtherPublicForms() throws Exception {
    RateLimitFilter filter = filter();
    assertEquals(200, post(filter, "/api/v1/enquiries/ENQ-1/start-application"));
    assertEquals(200, post(filter, "/api/v1/enquiries/ENQ-2/start-application"));
    assertEquals(429, post(filter, "/api/v1/enquiries/ENQ-3/start-application"));
  }

  @Test void thePublicFormsShareOneCounter() throws Exception {
    RateLimitFilter filter = filter();
    assertEquals(200, post(filter, "/api/v1/enquiries"));
    assertEquals(200, post(filter, "/api/v1/enquiries/duplicate-check"));
    assertEquals(429, post(filter, "/api/v1/enquiries/status"));
  }

  @Test void staffEnquiryCreationIsNotLimitedByThePublicRule() throws Exception {
    RateLimitFilter filter = filter();
    for (int i = 0; i < 5; i++) assertEquals(200, post(filter, "/api/v1/enquiries/staff"));
  }
}