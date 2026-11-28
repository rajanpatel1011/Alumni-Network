package com.alumni.web;

import com.alumni.beans.GalleryAlbumUploadBEAN;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.PhotoUploadBean;
import com.alumni.bo.DeleteAlbumBO;
import com.alumni.bo.DeletePicBO;
import com.alumni.bo.GalleryAlbumUploadBO;
import com.alumni.bo.PhotoUploadBO;
import com.alumni.service.GalleryMediaStorage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class GalleryFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GalleryAlbumUploadBO albumBO;

    @MockitoBean
    private PhotoUploadBO photoBO;

    @MockitoBean
    private DeleteAlbumBO deleteAlbumBO;

    @MockitoBean
    private DeletePicBO deletePicBO;

    @MockitoBean
    private GalleryMediaStorage mediaStorage;

    @Test
    void anonymousGalleryAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/GalleryAlbumDisplaySERVLET"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));
        verifyNoInteractions(albumBO);
    }

    @Test
    void authenticatedMemberSeesGallery() throws Exception {
        GalleryAlbumUploadBEAN album = new GalleryAlbumUploadBEAN();
        album.setA_id(12);
        album.setM_id(7);
        album.setAlbum_name("Reunion");
        when(albumBO.view(2024, 3)).thenReturn(List.of(album));

        mockMvc.perform(get("/gallery").session(session(authenticatedMember(7))))
                .andExpect(status().isOk())
                .andExpect(view().name("gallery"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Reunion")));
    }

    @Test
    void albumCreationUsesAuthenticatedMemberId() throws Exception {
        MockMultipartFile upload = new MockMultipartFile(
                "image", "album.png", "image/png", new byte[] {1, 2, 3});
        when(mediaStorage.store(7, upload)).thenReturn(
                new GalleryMediaStorage.StoredGalleryMedia(
                        "/uploads/gallery/7-album.png", Path.of("/tmp/7-album.png")));
        when(albumBO.uploadAlbum(any(GalleryAlbumUploadBEAN.class), eq(7))).thenReturn(1);

        mockMvc.perform(multipart("/GalleryAlbumUploadSERVLET")
                .file(upload)
                .session(session(authenticatedMember(7)))
                .param("album_name", "Reunion")
                .param("select", "1")
                .param("caption", "Class reunion")
                .param("date", "2026-11-28")
                .param("details", "Campus"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/gallery"));

        org.mockito.ArgumentCaptor<GalleryAlbumUploadBEAN> captor =
                org.mockito.ArgumentCaptor.forClass(GalleryAlbumUploadBEAN.class);
        verify(albumBO).uploadAlbum(captor.capture(), eq(7));
        org.junit.jupiter.api.Assertions.assertEquals("Reunion", captor.getValue().getAlbum_name());
    }

    @Test
    void albumViewIncludesPhotosAndOwnerContext() throws Exception {
        PhotoUploadBean photo = new PhotoUploadBean();
        photo.setPhoto_id(21);
        photo.setM_id(7);
        photo.setTitle("Campus");
        when(photoBO.view(2024, 3, 12)).thenReturn(List.of(photo));
        when(albumBO.getOwnerId(12)).thenReturn(7);

        mockMvc.perform(get("/PhotoDisplaySERVLET")
                .param("param", "12")
                .session(session(authenticatedMember(7))))
                .andExpect(status().isOk())
                .andExpect(view().name("gallery-album"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Campus")));
        mockMvc.perform(get("/ImageViewer.jsp")
                .param("A_id", "12")
                .session(session(authenticatedMember(7))))
                .andExpect(status().isOk())
                .andExpect(view().name("gallery-album"));
    }

    @Test
    void albumDeletionIsOwnerScoped() throws Exception {
        when(deleteAlbumBO.ownedAlbumMediaPaths(12, 7))
                .thenReturn(List.of("/uploads/gallery/7-album.png", "/uploads/gallery/7-photo.png"));
        when(deleteAlbumBO.deleteOwnedAlbum(12, 7)).thenReturn(1);

        mockMvc.perform(post("/DeleteAlbumSERVLET")
                .session(session(authenticatedMember(7)))
                .param("value", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/gallery"));

        verify(deleteAlbumBO).ownedAlbumMediaPaths(12, 7);
        verify(deleteAlbumBO).deleteOwnedAlbum(12, 7);
        verify(mediaStorage).deleteIfManaged("/uploads/gallery/7-album.png");
        verify(mediaStorage).deleteIfManaged("/uploads/gallery/7-photo.png");
    }

    @Test
    void photoDeletionIsOwnerScoped() throws Exception {
        when(deletePicBO.ownedPhotoPath(21, 7)).thenReturn("/uploads/gallery/7-photo.png");
        when(deletePicBO.deleteOwnedPhoto(21, 7)).thenReturn(1);

        mockMvc.perform(post("/DeletePicServlet")
                .session(session(authenticatedMember(7)))
                .param("value", "21")
                .param("a_id", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/gallery/albums/12"));

        verify(deletePicBO).ownedPhotoPath(21, 7);
        verify(deletePicBO).deleteOwnedPhoto(21, 7);
        verify(mediaStorage).deleteIfManaged("/uploads/gallery/7-photo.png");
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
