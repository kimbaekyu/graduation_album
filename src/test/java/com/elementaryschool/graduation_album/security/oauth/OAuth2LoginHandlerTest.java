package com.elementaryschool.graduation_album.security.oauth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

import static org.assertj.core.api.Assertions.assertThat;

class OAuth2LoginHandlerTest {

    private final OAuth2LoginSuccessHandler successHandler = new OAuth2LoginSuccessHandler();
    private final OAuth2LoginFailureHandler failureHandler = new OAuth2LoginFailureHandler();

    @Test
    void OAuth_로그인_성공_후_민감한_정보_없이_메인으로_이동한다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(
                request,
                response,
                UsernamePasswordAuthenticationToken.authenticated("oauth-user", null, java.util.List.of())
        );

        assertThat(response.getRedirectedUrl()).isEqualTo("/?oauth=success");
    }

    @Test
    void OAuth_로그인_실패_후_공급자_오류_내용을_노출하지_않고_메인으로_이동한다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        failureHandler.onAuthenticationFailure(
                request,
                response,
                new BadCredentialsException("provider token details must not be exposed")
        );

        assertThat(response.getRedirectedUrl()).isEqualTo("/?oauth=failed");
        assertThat(response.getRedirectedUrl()).doesNotContain("token");
    }

    @Test
    void QR_초대링크에서_로그인하면_저장된_초대주소로_돌아간다() throws Exception {
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest inviteRequest = new MockHttpServletRequest("GET", "/invite");
        inviteRequest.setQueryString("code=ALBUM-QRTEST12");
        inviteRequest.setSession(session);
        new HttpSessionRequestCache().saveRequest(inviteRequest, new MockHttpServletResponse());

        MockHttpServletRequest loginRequest = new MockHttpServletRequest();
        loginRequest.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(
                loginRequest,
                response,
                UsernamePasswordAuthenticationToken.authenticated("oauth-user", null, java.util.List.of())
        );

        assertThat(response.getRedirectedUrl())
                .startsWith("http://localhost/invite?code=ALBUM-QRTEST12")
                .doesNotContain("token");
    }
}
