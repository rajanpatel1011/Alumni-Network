package com.alumni.web;

import com.alumni.beans.DocRequestAppBean;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.RepotUserBEAN;
import com.alumni.beans.sendRequestToBecomeModbeans;
import com.alumni.bo.DocRequestAppBO;
import com.alumni.bo.SendRequestTobecomeModBO;
import com.alumni.bo.StudentBO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CommunityFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocRequestAppBO docRequestBO;

    @MockitoBean
    private SendRequestTobecomeModBO moderatorRequestBO;

    @MockitoBean
    private StudentBO studentBO;

    @Test
    void anonymousCommunityRequestsRedirectToLogin() throws Exception {
        mockMvc.perform(get("/document-request"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));
        verify(docRequestBO, never()).DocRequest(any(DocRequestAppBean.class), anyInt(), isNull());
    }

    @Test
    void documentRequestUsesAuthenticatedMemberId() throws Exception {
        when(docRequestBO.DocRequest(any(DocRequestAppBean.class), eq(7), isNull())).thenReturn(1);

        mockMvc.perform(post("/DocRequestAppSERVLET")
                .session(session(authenticatedMember(7)))
                .param("subject", "Degree certificate")
                .param("description", "Please prepare my degree certificate.")
                .param("memberId", "99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/document-request?status=sent"));

        org.mockito.ArgumentCaptor<DocRequestAppBean> captor =
                org.mockito.ArgumentCaptor.forClass(DocRequestAppBean.class);
        verify(docRequestBO).DocRequest(captor.capture(), eq(7), isNull());
        org.junit.jupiter.api.Assertions.assertEquals("Degree certificate", captor.getValue().getSubject());
    }

    @Test
    void invalidDocumentRequestDoesNotReachPersistence() throws Exception {
        mockMvc.perform(post("/document-request")
                .session(session(authenticatedMember(7)))
                .param("subject", "")
                .param("description", ""))
                .andExpect(status().isBadRequest());

        verify(docRequestBO, never()).DocRequest(any(DocRequestAppBean.class), anyInt(), isNull());
    }

    @Test
    void moderatorRequestDuplicatesRedirectToExistingNotice() throws Exception {
        sendRequestToBecomeModbeans existing = new sendRequestToBecomeModbeans();
        existing.setM_id(7);
        existing.setCheck(1);
        when(moderatorRequestBO.check(any(sendRequestToBecomeModbeans.class))).thenReturn(existing);

        mockMvc.perform(post("/SendRequestToBecomeMod")
                .session(session(authenticatedMember(7))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profileSERVLET?flag=1"));

        verify(moderatorRequestBO, never()).sendRequestToBecomeMod(any());
    }

    @Test
    void memberCanSubmitModeratorRequestOnce() throws Exception {
        sendRequestToBecomeModbeans none = new sendRequestToBecomeModbeans();
        none.setM_id(7);
        none.setCheck(0);
        when(moderatorRequestBO.check(any(sendRequestToBecomeModbeans.class))).thenReturn(none);

        mockMvc.perform(post("/moderator-request")
                .session(session(authenticatedMember(7))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profileSERVLET?flag=2"));

        verify(moderatorRequestBO).sendRequestToBecomeMod(
                org.mockito.ArgumentMatchers.argThat(bean -> bean.getM_id() == 7));
    }

    @Test
    void memberCanReportAnotherMember() throws Exception {
        when(studentBO.checkReportedUser(any(RepotUserBEAN.class))).thenReturn(0);
        when(studentBO.checkReporterUser(any(RepotUserBEAN.class))).thenReturn(0);

        mockMvc.perform(post("/ReportstudentSERVLET")
                .session(session(authenticatedMember(7)))
                .param("id", "9")
                .param("msg", "Inappropriate behavior"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/StudentSERVLET?id=9&flag=2"));

        verify(studentBO).reportStudent(
                org.mockito.ArgumentMatchers.argThat(report ->
                        report.getReportedId() == 9
                                && report.getReporterId() == 7
                                && "Inappropriate behavior".equals(report.getIssuMsg())));
    }

    @Test
    void memberCannotReportSelf() throws Exception {
        mockMvc.perform(post("/members/report")
                .session(session(authenticatedMember(7)))
                .param("reportedId", "7")
                .param("message", "Self report"))
                .andExpect(status().isBadRequest());

        verify(studentBO, never()).reportStudent(any());
    }

    private LoginBEAN authenticatedMember(int memberId) {
        LoginBEAN user = new LoginBEAN();
        user.setM_id(memberId);
        user.setUserName("member-" + memberId);
        return user;
    }

    private MockHttpSession session(LoginBEAN user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loginBEAN", user);
        return session;
    }
}
