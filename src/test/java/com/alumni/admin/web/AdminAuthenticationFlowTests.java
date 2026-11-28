package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.bo.AdminLoginBO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAuthenticationFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminLoginBO adminLoginBO;

    @Test
    void anonymousAdminLoginPageRenders() throws Exception {
        mockMvc.perform(get("/admin/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-login"));
    }

    @Test
    void successfulAdminLoginCreatesAdminSession() throws Exception {
        AdminLoginBEAN admin = new AdminLoginBEAN();
        admin.setUserName("admin");
        admin.setLoggedin(true);
        when(adminLoginBO.login("admin", "secret")).thenReturn(admin);
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/AdminLoginSERVLET")
                .session(session)
                .param("uname", "admin")
                .param("pwd", "secret")
                .param("check", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        verify(adminLoginBO).login("admin", "secret");
        org.junit.jupiter.api.Assertions.assertSame(admin,
                session.getAttribute("adminloginBEAN"));
    }

    @Test
    void invalidAdminLoginRedirectsWithValidation() throws Exception {
        AdminLoginBEAN admin = new AdminLoginBEAN();
        admin.setLoggedin(false);
        when(adminLoginBO.login("admin", "wrong")).thenReturn(admin);

        mockMvc.perform(post("/admin/login")
                .param("uname", "admin")
                .param("pwd", "wrong")
                .param("check", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login?validation=2"));
    }

    @Test
    void dashboardRequiresAdminSession() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login?validation=1"));
    }

    @Test
    void authenticatedAdminCanViewDashboard() throws Exception {
        AdminLoginBEAN admin = new AdminLoginBEAN();
        admin.setUserName("admin");
        admin.setLoggedin(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("adminloginBEAN", admin);

        mockMvc.perform(get("/admin/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-dashboard"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Signed in as admin")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("User applications")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/admin/help-support")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/admin/logout")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Moderator workflows")));
    }

    @Test
    void adminLogoutInvalidatesAdminSession() throws Exception {
        AdminLoginBEAN admin = new AdminLoginBEAN();
        admin.setUserName("admin");
        admin.setLoggedin(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("adminloginBEAN", admin);

        mockMvc.perform(post("/AdminLogoutSERVLET").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
    }
}
