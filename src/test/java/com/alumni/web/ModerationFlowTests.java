package com.alumni.web;

import com.alumni.admin.beans.UserAppBEAN;
import com.alumni.admin.bo.UserAppBO;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.ModeratorRequestBean;
import com.alumni.beans.ReportedUserBEAN;
import com.alumni.beans.UserRequestBean;
import com.alumni.bo.ModerratorRequestBO;
import com.alumni.bo.ReportedUserBO;
import com.alumni.bo.UserRequestBO;
import com.alumni.service.EmailDeliveryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest
@AutoConfigureMockMvc
class ModerationFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserAppBO documentRequestBO;

    @MockitoBean
    private UserRequestBO userRequestBO;

    @MockitoBean
    private ModerratorRequestBO moderatorRequestBO;

    @MockitoBean
    private ReportedUserBO reportedUserBO;

    @MockitoBean
    private EmailDeliveryService emailDeliveryService;

    @Test
    void memberCannotAccessModeratorDocumentQueue() throws Exception {
        mockMvc.perform(get("/moderation/document-requests")
                .session(session(member(7, 0))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUsersAndMembersCannotUseAnyPrivilegedQueueOrMutation() throws Exception {
        MockHttpSession memberSession = session(member(7, 0));
        mockMvc.perform(get("/moderation/document-requests"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/moderation/document-requests/12/delete"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/moderation/document-requests/12/status").param("status", "ready"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/moderation/user-requests"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/UserRequest.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/moderation/user-requests/15").param("decision", "reject"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/moderation/moderator-requests"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/ModeratorRequest.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/moderation/moderator-requests/22").param("decision", "reject"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/moderation/reported-users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/ReportedUser.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/moderation/reported-users/9/warning")
                        .param("warning", "Not authorized"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/moderation/document-requests").session(memberSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/moderation/document-requests/12/delete").session(memberSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/moderation/document-requests/12/status")
                        .session(memberSession).param("status", "ready"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/moderation/user-requests").session(memberSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/moderation/user-requests/15")
                        .session(memberSession).param("decision", "reject"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/moderation/moderator-requests").session(memberSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/moderation/moderator-requests/22")
                        .session(memberSession).param("decision", "reject"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/moderation/reported-users").session(memberSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/moderation/reported-users/9/warning")
                        .session(memberSession).param("warning", "Not authorized"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(documentRequestBO, userRequestBO, moderatorRequestBO, reportedUserBO);
    }

    @Test
    void moderatorCanViewDocumentRequests() throws Exception {
        UserAppBEAN request = new UserAppBEAN();
        request.setDoc_Id(12);
        request.setSenderName("Asha Patel");
        when(documentRequestBO.displayApp()).thenReturn(List.of(request));

        mockMvc.perform(get("/moderation/document-requests")
                .session(session(member(7, 1))))
                .andExpect(status().isOk())
                .andExpect(view().name("document-requests"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Asha Patel")));
    }

    @Test
    void moderatorCanDeleteDocumentRequest() throws Exception {
        mockMvc.perform(post("/moderation/document-requests/12/delete")
                .session(session(member(7, 1))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/moderation/document-requests"));
        verify(documentRequestBO).deleteApp(12);
    }

    @Test
    void moderatorCanMarkDocumentRequestReady() throws Exception {
        when(documentRequestBO.getStatus(12)).thenReturn(1);

        mockMvc.perform(post("/moderation/document-requests/12/status")
                .session(session(member(7, 1)))
                .param("status", "ready"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/moderation/document-requests"));

        verify(documentRequestBO).updateAppStatus(org.mockito.ArgumentMatchers.argThat(request ->
                request.getDoc_Id() == 12 && request.getStatus() == 1));
    }

    @Test
    void moderatorCanMarkReadyDocumentRequestPending() throws Exception {
        when(documentRequestBO.getStatus(12)).thenReturn(0);

        mockMvc.perform(post("/moderation/document-requests/12/status")
                .session(session(member(7, 1)))
                .param("status", "pending"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/moderation/document-requests"));

        verify(documentRequestBO).updateAppStatus(org.mockito.ArgumentMatchers.argThat(request ->
                request.getDoc_Id() == 12 && request.getStatus() == 0));
    }

    @Test
    void moderatorCanViewAndDecideUserRequests() throws Exception {
        UserRequestBean request = new UserRequestBean();
        request.setTempUID(15);
        request.setF_name("Ravi");
        request.setL_name("Shah");
        when(userRequestBO.users(7, 3, 2024)).thenReturn(List.of(request));
        when(userRequestBO.usersInfo(15)).thenReturn(request);

        mockMvc.perform(get("/moderation/user-requests")
                .session(session(member(7, 1))))
                .andExpect(status().isOk())
                .andExpect(view().name("moderation-user-requests"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ravi")));

        mockMvc.perform(post("/moderation/user-requests/15")
                .session(session(member(7, 1)))
                .param("decision", "reject"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/moderation/user-requests"));
        verify(userRequestBO).RejectedUsers(request);
        verify(userRequestBO).DelUsers(request);
    }

    @Test
    void moderatorCanAcceptUserRequestAndSendsApprovalEmail() throws Exception {
        UserRequestBean request = new UserRequestBean();
        request.setTempUID(15);
        request.setEmail_id("ravi@example.com");
        when(userRequestBO.usersInfo(15)).thenReturn(request);
        when(userRequestBO.RandomPassword(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> {
            UserRequestBean b = inv.getArgument(2);
            b.setPassword("PASS1");
            return b;
        });

        mockMvc.perform(post("/moderation/user-requests/15")
                .session(session(member(7, 1)))
                .param("decision", "accept"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/moderation/user-requests"));

        verify(emailDeliveryService).sendUserRequestApproval("ravi@example.com", "ravi@example.com", "PASS1");
        verify(userRequestBO).AcceptedUsers(request);
        verify(userRequestBO).DelUsers(request);
    }

    @Test
    void moderatorCanViewModeratorRequests() throws Exception {
        ModeratorRequestBean request = new ModeratorRequestBean();
        request.setR_Id(22);
        request.setF_name("Meera");
        request.setL_name("Shah");
        when(moderatorRequestBO.DisplayModRequest()).thenReturn(List.of(request));

        mockMvc.perform(get("/moderation/moderator-requests")
                .session(session(member(7, 1))))
                .andExpect(status().isOk())
                .andExpect(view().name("moderation-moderator-requests"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Meera")));
    }

    @Test
    void moderatorCanSaveReportedUserWarning() throws Exception {
        mockMvc.perform(post("/moderation/reported-users/9/warning")
                .session(session(member(7, 1)))
                .param("warning", "Do not repeat this behavior"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/moderation/reported-users"));

        verify(reportedUserBO).reportedUserWarnBO(9, "Do not repeat this behavior");
    }

    @Test
    void moderatorCanViewReportedUsers() throws Exception {
        ReportedUserBEAN report = new ReportedUserBEAN();
        report.setReported_Id(9);
        report.setReported_fname("Kiran");
        report.setReported_lname("Patel");
        when(reportedUserBO.reportedUserViewBO(3, 2024)).thenReturn(List.of(report));

        mockMvc.perform(get("/moderation/reported-users")
                .session(session(member(7, 1))))
                .andExpect(status().isOk())
                .andExpect(view().name("moderation-reported-users"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Kiran Patel")));
    }

    private LoginBEAN member(int id, int role) {
        LoginBEAN user = new LoginBEAN();
        user.setM_id(id);
        user.setRole(role);
        user.setB_id(3);
        user.setP_id(2024);
        return user;
    }

    private MockHttpSession session(LoginBEAN user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loginBEAN", user);
        return session;
    }
}
