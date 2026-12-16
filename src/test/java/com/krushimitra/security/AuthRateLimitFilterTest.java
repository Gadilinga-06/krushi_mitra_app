package com.krushimitra.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.krushimitra.config.AppProperties;

class AuthRateLimitFilterTest {

	@Test
	void throttlesExcessiveLoginAttemptsWithHttp429AndRetryAfter() throws Exception {
		AppProperties props = new AppProperties();
		props.getSecurity().setAuthRateLimitEnabled(true);
		props.getSecurity().setAuthMaxRequestsPerMinute(3);

		AuthRateLimitFilter filter = new AuthRateLimitFilter(props);

		for (int i = 0; i < 3; i++) {
			MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
			req.setRemoteAddr("192.168.1.50");
			MockHttpServletResponse res = new MockHttpServletResponse();
			filter.doFilter(req, res, new MockFilterChain());
			assertThat(res.getStatus()).isEqualTo(200);
		}

		MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/auth/login");
		blockedReq.setRemoteAddr("192.168.1.50");
		MockHttpServletResponse blockedRes = new MockHttpServletResponse();
		filter.doFilter(blockedReq, blockedRes, new MockFilterChain());

		assertThat(blockedRes.getStatus()).isEqualTo(429);
		assertThat(blockedRes.getHeader("Retry-After")).isEqualTo("60");
		assertThat(blockedRes.getContentAsString()).contains("Too many authentication attempts");
	}
}
