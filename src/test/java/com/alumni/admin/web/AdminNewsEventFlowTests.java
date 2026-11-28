package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.beans.EventDisplayBEAN;
import com.alumni.admin.beans.NewsBEAN;
import com.alumni.admin.bo.EventBO;
import com.alumni.admin.bo.NewsBO;
import com.alumni.service.EventMediaStorage;
import com.alumni.service.EventMediaStorage.StoredEventMedia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class AdminNewsEventFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NewsBO newsBO;

    @MockitoBean
    private EventBO eventBO;

    @MockitoBean
    private EventMediaStorage eventMediaStorage;

    @Test
    void unauthenticatedNewsAndEventArchivesAreUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/news")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/news.jsp")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/newsdisplayservlet.jsp")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/events")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/events.jsp")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/eventdisplayservlet.jsp")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/createNews.jsp")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/createEvents.jsp")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/NewsCreateSERVLET")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/NewsCreateSERVLET")
                        .param("title", "News").param("discription", "Description").param("status", "0"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/news/4/delete")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/news/4/visibility").param("status", "1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/EventCreateSERVLET")).andExpect(status().isUnauthorized());
        mockMvc.perform(multipart("/EventCreateSERVLET")
                        .file(new MockMultipartFile("imagefile", "poster.png", "image/png", new byte[]{1}))
                        .param("title", "Event").param("OrgDate", "2026-07-14")
                        .param("description", "Description"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/EventDeleteSERVLET").param("param", "8"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/EventVisibilitySERVLET").param("hidden", "8").param("option", "1"))
                .andExpect(status().isUnauthorized());
        verify(newsBO, never()).news();
        verify(newsBO, never()).createNews(any(NewsBEAN.class));
        verify(newsBO, never()).deleteNews(4);
        verify(newsBO, never()).setNewsVisibility(4, 1);
        verify(eventBO, never()).EventDisplay();
        verify(eventBO, never()).CreateEvent(any());
        verify(eventBO, never()).DeleteEvent(any());
        verify(eventBO, never()).eventvisibilltyON(8);
        verify(eventBO, never()).eventvisibilltyOFF(8);
        verify(eventMediaStorage, never()).store(any());
    }

    @Test
    void authenticatedAdminCanDisplayNewsAndEvents() throws Exception {
        NewsBEAN news = new NewsBEAN();
        news.setNewsId(4);
        news.setTitle("Alumni update");
        news.setDescription("A community update");
        news.setDate_time(new Date());
        news.setHideStatus(0);
        EventDisplayBEAN event = new EventDisplayBEAN();
        event.setEvent_id(8);
        event.setTitle("Annual gathering");
        event.setDescription("Meet fellow alumni");
        event.setOrg_date(new Date());
        event.setPosteddate(new Date());
        event.setFlag(1);
        when(newsBO.news()).thenReturn(List.of(news));
        when(eventBO.EventDisplay()).thenReturn(List.of(event));

        mockMvc.perform(get("/NewsDisplaySERVLET").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-news"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Alumni update")));
        mockMvc.perform(get("/EventDisplaySERVLET").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-events"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Annual gathering")));
        mockMvc.perform(get("/admin/news/new").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-news-form"));
        mockMvc.perform(get("/admin/events/new").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-event-form"));
    }

    @Test
    void authenticatedAdminCanCreateNews() throws Exception {
        when(newsBO.createNews(any(NewsBEAN.class))).thenAnswer(invocation -> {
            NewsBEAN created = invocation.getArgument(0);
            created.setSuccess(true);
            return created;
        });

        mockMvc.perform(post("/NewsCreateSERVLET")
                        .session(session(admin()))
                        .param("title", "Alumni update")
                        .param("discription", "A community update")
                        .param("status", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/news?notice=created"));
        mockMvc.perform(post("/admin/news")
                        .session(session(admin()))
                        .param("title", "Modern alumni update")
                        .param("description", "A modern community update")
                        .param("status", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/news?notice=created"));

        verify(newsBO).createNews(org.mockito.ArgumentMatchers.argThat(item ->
                "Alumni update".equals(item.getTitle())
                        && "A community update".equals(item.getDescription())
                        && item.getHideStatus() == 1));
        verify(newsBO).createNews(org.mockito.ArgumentMatchers.argThat(item ->
                "Modern alumni update".equals(item.getTitle())
                        && "A modern community update".equals(item.getDescription())
                        && item.getHideStatus() == 1));
    }

    @Test
    void invalidNewsVisibilityIsRejected() throws Exception {
        mockMvc.perform(post("/admin/news/4/visibility")
                        .session(session(admin()))
                        .param("status", "2"))
                .andExpect(status().isBadRequest());
        verify(newsBO, never()).setNewsVisibility(4, 2);
    }

    @Test
    void authenticatedAdminCanDeleteAndHideNews() throws Exception {
        mockMvc.perform(post("/admin/news/4/delete").session(session(admin())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/news?notice=deleted"));
        mockMvc.perform(post("/admin/news/4/visibility")
                        .session(session(admin()))
                        .param("status", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/news?notice=updated"));
        verify(newsBO).deleteNews(4);
        verify(newsBO).setNewsVisibility(4, 1);
    }

    @Test
    void authenticatedAdminCanCreateEventWithLegacyFields() throws Exception {
        when(eventMediaStorage.store(any())).thenReturn(
                new StoredEventMedia("/uploads/events/e-test.png", Path.of("e-test.png")));

        mockMvc.perform(multipart("/EventCreateSERVLET")
                        .file(new MockMultipartFile("imagefile", "poster.png", "image/png", new byte[]{1}))
                        .session(session(admin()))
                        .param("title", "Annual gathering")
                        .param("OrgDate", "2026-07-14")
                        .param("description", "Meet fellow alumni"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/events?notice=created"));

        verify(eventBO).CreateEvent(org.mockito.ArgumentMatchers.argThat(item ->
                "Annual gathering".equals(item.getTitle())
                        && "Meet fellow alumni".equals(item.getDescription())
                        && "/uploads/events/e-test.png".equals(item.getEvent_pic())
                        && item.getOrgdate() != null));
        mockMvc.perform(multipart("/admin/events")
                        .file(new MockMultipartFile("image", "poster.png", "image/png", new byte[]{1}))
                        .session(session(admin()))
                        .param("title", "Modern annual gathering")
                        .param("organizedDate", "2026-07-14")
                        .param("description", "Modern event workflow"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/events?notice=created"));
        verify(eventBO).CreateEvent(org.mockito.ArgumentMatchers.argThat(item ->
                "Modern annual gathering".equals(item.getTitle())
                        && "Modern event workflow".equals(item.getDescription())
                        && item.getOrgdate() != null));
    }

    @Test
    void authenticatedAdminCanDeleteEventAndChangeVisibility() throws Exception {
        mockMvc.perform(post("/EventDeleteSERVLET")
                        .session(session(admin()))
                        .param("param", "8"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/events?notice=deleted"));
        mockMvc.perform(post("/EventVisibilitySERVLET")
                        .session(session(admin()))
                        .param("hidden", "8")
                        .param("option", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/events?notice=updated"));
        verify(eventBO).DeleteEvent(org.mockito.ArgumentMatchers.argThat(item -> item.getE_id() == 8));
        verify(eventBO).eventPicture(8);
        verify(eventBO).eventvisibilltyOFF(8);
    }

    @Test
    void invalidLegacyEventVisibilityIsRejected() throws Exception {
        mockMvc.perform(post("/EventVisibilitySERVLET")
                        .session(session(admin()))
                        .param("hidden", "8")
                        .param("option", "3"))
                .andExpect(status().isBadRequest());
        verify(eventBO, never()).eventvisibilltyON(8);
        verify(eventBO, never()).eventvisibilltyOFF(8);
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
