package com.alumni.web;

import com.alumni.beans.ForumBean;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.PermisionDrpBEAN;
import com.alumni.bo.CommentBO;
import com.alumni.bo.ForumBO;
import com.alumni.bo.PermisionDrpBO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ForumFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ForumBO forumBO;

    @MockitoBean
    private CommentBO commentBO;

    @MockitoBean
    private PermisionDrpBO permissionBO;

    @Test
    void anonymousForumAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/ForumSERVLET"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));
        verify(forumBO, never()).forum(anyInt(), anyInt(), anyInt());
    }

    @Test
    void authenticatedForumListingUsesSessionVisibilityIds() throws Exception {
        LoginBEAN user = authenticatedMember(7);
        ForumBean forum = new ForumBean();
        forum.setF_id(12);
        forum.setP_sub("Alumni meetup");
        when(forumBO.forum(3, 2024, 7)).thenReturn(List.of(forum));
        when(permissionBO.perm()).thenReturn(List.of());

        mockMvc.perform(get("/forum").session(session(user)))
                .andExpect(status().isOk())
                .andExpect(view().name("forum"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Alumni meetup")));
        mockMvc.perform(get("/forum.jsp").session(session(user)))
                .andExpect(status().isOk())
                .andExpect(view().name("forum"));
    }

    @Test
    void legacyPermissionDropdownRequiresLoginAndEscapesPermissionNames() throws Exception {
        mockMvc.perform(post("/PermisionDrpSERVLET"))
                .andExpect(status().isUnauthorized());

        PermisionDrpBEAN permission = new PermisionDrpBEAN();
        permission.setPerm_Id(1);
        permission.setPerm_Name("<public>");
        when(permissionBO.perm()).thenReturn(List.of(permission));

        mockMvc.perform(post("/PermisionDrpSERVLET").session(session(authenticatedMember(7))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;PUBLIC&gt;")));
    }

    @Test
    void forumCreationUsesAuthenticatedMemberId() throws Exception {
        mockMvc.perform(post("/ForumCreateSERVLET")
                .session(session(authenticatedMember(7)))
                .param("f1", "Alumni meetup")
                .param("f2", "Meetup details")
                .param("f3", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));

        org.mockito.ArgumentCaptor<ForumBean> captor = org.mockito.ArgumentCaptor.forClass(ForumBean.class);
        verify(forumBO).createForum(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(7, captor.getValue().getCreator_id());
        org.junit.jupiter.api.Assertions.assertEquals("Alumni meetup", captor.getValue().getP_sub());
    }

    @Test
    void invalidForumPostDoesNotReachPersistence() throws Exception {
        mockMvc.perform(post("/forum/create")
                .session(session(authenticatedMember(7)))
                .param("subject", "")
                .param("description", "Details")
                .param("permissionId", "1"))
                .andExpect(status().isBadRequest());
        verify(forumBO, never()).createForum(any(ForumBean.class));
    }

    @Test
    void ownerScopedForumDeleteUsesAuthenticatedMemberId() throws Exception {
        when(forumBO.forumDelete(12, 7)).thenReturn(1);

        mockMvc.perform(post("/ForumDeleteSERVLET")
                .session(session(authenticatedMember(7)))
                .param("f_id", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));

        verify(forumBO).forumDelete(12, 7);
    }

    @Test
    void favoriteAndRemoveFavoriteUseAuthenticatedMemberId() throws Exception {
        mockMvc.perform(post("/FavForumSERVLET")
                .session(session(authenticatedMember(7)))
                .param("f_id", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));
        mockMvc.perform(post("/RemoveFavForumSERVLET")
                .session(session(authenticatedMember(7)))
                .param("f_id", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));

        verify(forumBO).FavForum(12, 7);
        verify(forumBO).remFavForum(12, 7);
    }

    @Test
    void commentAndLikeUseAuthenticatedMemberId() throws Exception {
        mockMvc.perform(post("/CommentSERVLET")
                .session(session(authenticatedMember(7)))
                .param("f_Id", "12")
                .param("addcomment", "Welcome!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));
        mockMvc.perform(post("/LikeCommentSERVLET")
                .session(session(authenticatedMember(7)))
                .param("c_id", "21"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));

        verify(commentBO).AddComments("Welcome!", "12", 7);
        verify(commentBO).LikeComment(21, 7);
    }

    @Test
    void ownerScopedCommentDeleteUsesAuthenticatedMemberId() throws Exception {
        when(commentBO.deleteComment(21, 7)).thenReturn(1);

        mockMvc.perform(post("/CommentDeleteSERVLET")
                .session(session(authenticatedMember(7)))
                .param("c_id", "21"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forum"));

        verify(commentBO).deleteComment(21, 7);
    }

    private LoginBEAN authenticatedMember(int memberId) {
        LoginBEAN user = new LoginBEAN();
        user.setM_id(memberId);
        user.setB_id(3);
        user.setP_id(2024);
        user.setUserName("member-" + memberId);
        return user;
    }

    private MockHttpSession session(LoginBEAN user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loginBEAN", user);
        return session;
    }
}
