package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.beans.HelpandSupportBEAN;
import com.alumni.admin.bo.HelpandSupportBO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mail.MailSendException;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class AdminHelpSupportFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HelpandSupportBO helpAndSupportBO;

    @Test
    void unauthenticatedHelpSupportQueueIsUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/help-support"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/helpSupp.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/HelpandSupportDisplaySERVELT.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/help-support/23/delete"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/help-support/23/reply").param("reply", "Not authorized"))
                .andExpect(status().isUnauthorized());
        verify(helpAndSupportBO, never()).HelpandSupportDisplay();
        verify(helpAndSupportBO, never()).deleteHelpandSupport(23);
        verify(helpAndSupportBO, never()).replyToRequest(23, "Not authorized");
    }

    @Test
    void authenticatedAdminCanViewHelpSupportQueue() throws Exception {
        HelpandSupportBEAN request = new HelpandSupportBEAN();
        request.setH_id(23);
        request.setEmail_id("member@example.com");
        request.setMessage("I need help with my profile.");
        when(helpAndSupportBO.HelpandSupportDisplay()).thenReturn(List.of(request));

        mockMvc.perform(get("/HelpandSupportDisplaySERVELT").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-help-support"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("member@example.com")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("I need help with my profile.")));
    }

    @Test
    void authenticatedAdminCanDeleteRequestThroughLegacyRoute() throws Exception {
        mockMvc.perform(post("/DeteteHelpandSupportSERVELET")
                        .session(session(admin()))
                        .param("param", "23"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/help-support?notice=deleted"));
        verify(helpAndSupportBO).deleteHelpandSupport(23);
    }

    @Test
    void authenticatedAdminCanReplyUsingRequestIdRatherThanSubmittedAddress() throws Exception {
        when(helpAndSupportBO.replyToRequest(23, "We can help.")).thenReturn(true);

        mockMvc.perform(post("/SendReplySERVELET")
                        .session(session(admin()))
                        .param("E_id", "23")
                        .param("email", "attacker@example.com")
                        .param("message", "  We can help.  "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/help-support?notice=replied"));

        verify(helpAndSupportBO).replyToRequest(23, "We can help.");
    }

    @Test
    void failedReplyRemainsInQueueAndReportsDeliveryFailure() throws Exception {
        when(helpAndSupportBO.replyToRequest(23, "Try again."))
                .thenThrow(new MailSendException("SMTP unavailable"));

        mockMvc.perform(post("/admin/help-support/23/reply")
                        .session(session(admin()))
                        .param("reply", "Try again."))
                .andExpect(status().isServiceUnavailable());
        verify(helpAndSupportBO).replyToRequest(23, "Try again.");
    }

    @Test
    void missingRequestsAndInvalidRepliesAreRejected() throws Exception {
        when(helpAndSupportBO.replyToRequest(23, "Valid reply")).thenReturn(false);
        mockMvc.perform(post("/admin/help-support/23/reply")
                        .session(session(admin()))
                        .param("reply", "Valid reply"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/admin/help-support/23/reply")
                        .session(session(admin()))
                        .param("reply", " "))
                .andExpect(status().isBadRequest());
        verify(helpAndSupportBO, never()).replyToRequest(23, " ");
    }

    private AdminLoginBEAN admin() {
        AdminLoginBEAN admin = new AdminLoginBEAN();
        admin.setUserName("admin");
        admin.setLoggedin(true);
        return admin;
    }

    private MockHttpSession session(AdminLoginBEAN admin) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("adminloginBEAN", admin);
        return session;
    }
}
