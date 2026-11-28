package com.alumni.web;

import com.alumni.beans.LoginBEAN;
import com.alumni.beans.MsgBEAN;
import com.alumni.beans.SearchMembersBEAN;
import com.alumni.bo.MsgBO;
import com.alumni.bo.SearchMembersBO;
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
class MessageFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MsgBO msgBO;

    @MockitoBean
    private SearchMembersBO searchMembersBO;

    @Test
    void anonymousMessageAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/MsgSERVLET"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));
        verifyNoInteractions(msgBO);
    }

    @Test
    void authenticatedMemberSeesInboxAndRecipients() throws Exception {
        MsgBEAN message = new MsgBEAN();
        message.setCreator_id(9);
        message.setF_name("Ravi");
        message.setL_name("Shah");
        message.setDisription("Are you attending?");

        SearchMembersBEAN recipient = new SearchMembersBEAN();
        recipient.setmId(9);
        recipient.setFname("Ravi");
        recipient.setLname("Shah");

        when(msgBO.msg(7)).thenReturn(List.of(message));
        when(searchMembersBO.getDirectory(null, null, 7)).thenReturn(List.of(recipient));

        mockMvc.perform(get("/messages").session(session(authenticatedMember(7))))
                .andExpect(status().isOk())
                .andExpect(view().name("messages"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Are you attending?")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ravi Shah")));
    }

    @Test
    void sendUsesAuthenticatedMemberAsSender() throws Exception {
        when(msgBO.send(7, 9, null, "See you tomorrow")).thenReturn(1);

        mockMvc.perform(post("/MsgCreateSERVLET")
                .session(session(authenticatedMember(7)))
                .param("recipientId", "9")
                .param("f2", "See you tomorrow"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/messages"));

        verify(msgBO).send(7, 9, null, "See you tomorrow");
    }

    @Test
    void invalidMessageDoesNotReachPersistence() throws Exception {
        mockMvc.perform(post("/messages/send")
                .session(session(authenticatedMember(7)))
                .param("recipientId", "9")
                .param("message", ""))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(msgBO);
    }

    @Test
    void legacyRecipientNameIsSupported() throws Exception {
        when(msgBO.send(7, null, "Ravi Shah", "Hello")).thenReturn(1);

        mockMvc.perform(post("/messages/send")
                .session(session(authenticatedMember(7)))
                .param("f1", "Ravi Shah")
                .param("f2", "Hello"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/messages"));

        verify(msgBO).send(7, null, "Ravi Shah", "Hello");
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
