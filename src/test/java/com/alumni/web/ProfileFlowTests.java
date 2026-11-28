package com.alumni.web;

import com.alumni.beans.LoginBEAN;
import com.alumni.beans.ProfileBEAN;
import com.alumni.bo.ProfileBO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.sql.SQLException;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.alumni.service.ProfilePhotoStorage;
import com.alumni.service.ProfilePhotoStorage.StoredProfilePhoto;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfileBO profileBO;

    @MockitoBean
    private ProfilePhotoStorage profilePhotoStorage;

    @Test
    void anonymousProfileRequestsRedirectToLogin() throws Exception {
        mockMvc.perform(get("/profileSERVLET"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));
    }

    @Test
    void authenticatedMemberCanViewOwnProfile() throws Exception {
        LoginBEAN user = authenticatedMember(7);
        ProfileBEAN profile = profile(7, "Asha", "Patel");
        when(profileBO.fetch(7)).thenReturn(profile);

        mockMvc.perform(get("/profileSERVLET").session(session(user)))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Asha")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Patel")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/profile/edit\">Edit profile")));
    }

    @Test
    void memberCanViewAnotherMembersProfile() throws Exception {
        LoginBEAN user = authenticatedMember(7);
        when(profileBO.fetch(9)).thenReturn(profile(9, "Ravi", "Shah"));

        mockMvc.perform(get("/StudentSERVLET").param("id", "9").session(session(user)))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ravi")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Shah")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("href=\"/profile/edit\">Edit profile"))));
        mockMvc.perform(get("/student.jsp").param("id", "9").session(session(user)))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"));
    }

    @Test
    void viewingOwnProfileThroughMemberRouteRedirectsToOwnProfile() throws Exception {
        mockMvc.perform(get("/StudentSERVLET").param("id", "7").session(session(authenticatedMember(7))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profileSERVLET"));
    }

    @Test
    void missingMemberProfileReturnsNotFound() throws Exception {
        when(profileBO.fetch(99)).thenReturn(null);

        mockMvc.perform(get("/profile").session(session(authenticatedMember(99))))
                .andExpect(status().isNotFound());
    }

    @Test
    void databaseFailureReturnsServiceUnavailable() throws Exception {
        when(profileBO.fetch(7)).thenThrow(new SQLException("database unavailable"));

        mockMvc.perform(get("/profile").session(session(authenticatedMember(7))))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void editProfileRequiresAuthentication() throws Exception {
    	mockMvc.perform(get("/EditProfileSERVLET"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));
    }

    @Test
    void profileUpdateRequiresAuthentication() throws Exception {
    	mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/UpdateProfileSERVLET"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?validation=2"));

    	org.mockito.Mockito.verifyNoInteractions(profileBO);
    }

    @Test
    void editProfileRendersCurrentMemberFields() throws Exception {
    	ProfileBEAN profile = profile(7, "Asha", "Patel");
    	profile.setEmailId("asha@example.com");
    	when(profileBO.fetch(7)).thenReturn(profile);

    	mockMvc.perform(get("/profile/edit").session(session(authenticatedMember(7))))
                .andExpect(status().isOk())
                .andExpect(view().name("edit-profile"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"Asha\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("asha@example.com")));
    }

    @Test
    void invalidProfileUpdateDoesNotReachPersistence() throws Exception {
    	mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/profile/edit")
                .session(session(authenticatedMember(7)))
                .param("firstName", "")
                .param("lastName", "Patel")
                .param("gender", "x")
                .param("emailId", "not-an-email")
                .param("mobileNumber", "123")
                .param("addressLineOne", "1 Main")
                .param("addressLineSecond", "Suite 2")
                .param("totalExprianceYear", "2")
                .param("totalExprianceMonth", "0")
                .param("keySkills", "Java"))
                .andExpect(status().isOk())
                .andExpect(view().name("edit-profile"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Check the required fields")));

    	org.mockito.Mockito.verifyNoInteractions(profileBO);
    }

    @Test
    void outOfRangeExperienceIsRejected() throws Exception {
    	mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/profile/edit")
    			.session(session(authenticatedMember(7)))
    			.param("firstName", "Asha")
    			.param("lastName", "Patel")
    			.param("gender", "f")
    			.param("emailId", "asha@example.com")
    			.param("mobileNumber", "555-0100")
    			.param("addressLineOne", "1 Main")
    			.param("addressLineSecond", "Suite 2")
    			.param("totalExprianceYear", "2")
    			.param("totalExprianceMonth", "12")
    			.param("keySkills", "Java"))
    			.andExpect(status().isOk())
    			.andExpect(view().name("edit-profile"));

    	org.mockito.Mockito.verifyNoInteractions(profileBO);
    }

    @Test
    void successfulProfileUpdateUsesAuthenticatedMemberId() throws Exception {
    	when(profileBO.updateBasicProfile(org.mockito.ArgumentMatchers.any(ProfileBEAN.class))).thenReturn(1);
    	when(profileBO.updateEducationAndHobbies(
    			org.mockito.ArgumentMatchers.any(ProfileBEAN.class),
    			org.mockito.ArgumentMatchers.anyList())).thenReturn(1);

    	mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/UpdateProfileSERVLET")
                .session(session(authenticatedMember(7)))
                .param("memberId", "99")
                .param("firstName", "  Asha ")
                .param("middleName", " ")
                .param("lastName", "Patel")
                .param("gender", "f")
                .param("emailId", " asha@example.com ")
                .param("mobileNumber", "555-0100")
                .param("addressLineOne", "1 Main")
                .param("addressLineSecond", "Suite 2")
                .param("totalExprianceYear", "2")
                .param("totalExprianceMonth", "3")
                .param("keySkills", "Java")
                .param("degreeId", "1")
                .param("collegeName", "CGPIT")
                .param("otherCourse", "")
                .param("otherPassoutYear", "")
                .param("otherCollegeName", "")
                .param("hobbyIds", "1", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profileSERVLET?flag=21"));

    	org.mockito.ArgumentCaptor<ProfileBEAN> updated = org.mockito.ArgumentCaptor.forClass(ProfileBEAN.class);
    	verify(profileBO).updateBasicProfile(updated.capture());
    	org.junit.jupiter.api.Assertions.assertEquals(7, updated.getValue().getMemberId());
    	org.junit.jupiter.api.Assertions.assertEquals("Asha", updated.getValue().getFirstName());
    	org.junit.jupiter.api.Assertions.assertNull(updated.getValue().getMiddleName());
    	org.junit.jupiter.api.Assertions.assertNull(updated.getValue().getPassword());
    	org.junit.jupiter.api.Assertions.assertNull(updated.getValue().getPic());
    }

    @Test
    void jobBlockAddUsesAuthenticatedMemberId() throws Exception {
    	when(profileBO.addJob(org.mockito.ArgumentMatchers.any(com.alumni.beans.JobBean.class))).thenReturn(12);

    	mockMvc.perform(post("/AddJobInProfile").session(session(authenticatedMember(7))))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/profile/edit?job=added"));

    	org.mockito.ArgumentCaptor<com.alumni.beans.JobBean> job =
    			org.mockito.ArgumentCaptor.forClass(com.alumni.beans.JobBean.class);
    	verify(profileBO).addJob(job.capture());
    	org.junit.jupiter.api.Assertions.assertEquals(7, job.getValue().getM_Id());
    }

    @Test
    void jobBlockUpdateIsOwnerScoped() throws Exception {
    	when(profileBO.updateJob(org.mockito.ArgumentMatchers.any(com.alumni.beans.JobBean.class))).thenReturn(1);

    	mockMvc.perform(post("/profile/jobs/update")
    			.session(session(authenticatedMember(7)))
    			.param("proId", "12")
    			.param("jobType", "Developer")
    			.param("industryName", "Tech Corp")
    			.param("functionalArea", "Engineering")
    			.param("startedMonth", "May")
    			.param("startedYear", "2022")
    			.param("endedMonth", "")
    			.param("endedYear", ""))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/profile/edit?job=updated"));

    	org.mockito.ArgumentCaptor<com.alumni.beans.JobBean> job =
    			org.mockito.ArgumentCaptor.forClass(com.alumni.beans.JobBean.class);
    	verify(profileBO).updateJob(job.capture());
    	org.junit.jupiter.api.Assertions.assertEquals(7, job.getValue().getM_Id());
    	org.junit.jupiter.api.Assertions.assertEquals(12, job.getValue().getProId());
    }

    @Test
    void legacyJobDeleteRequiresAuthentication() throws Exception {
    	mockMvc.perform(post("/DeleteJobBlockSERVLET").param("del", "12"))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/login?validation=2"));
    	verify(profileBO, org.mockito.Mockito.never()).delJob(
    			org.mockito.ArgumentMatchers.any(com.alumni.beans.JobBean.class));
    }

    @Test
    void passwordChangeRequiresMatchingPasswords() throws Exception {
    	mockMvc.perform(post("/profile/password")
    			.session(session(authenticatedMember(7)))
    			.param("newPassword", "secret")
    			.param("confirmPassword", "different"))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/profile/edit?password=invalid"));

    	verify(profileBO, org.mockito.Mockito.never()).updateMemberPassword(
    			org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void authenticatedMemberCanChangeOwnPassword() throws Exception {
    	when(profileBO.updateMemberPassword(7, "new-secret")).thenReturn(1);

    	mockMvc.perform(post("/profile/password")
    			.session(session(authenticatedMember(7)))
    			.param("newPassword", "new-secret")
    			.param("confirmPassword", "new-secret"))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/profile/edit?password=changed"));

    	verify(profileBO).updateMemberPassword(7, "new-secret");
    }

    @Test
    void anonymousPasswordChangeRedirectsToLogin() throws Exception {
    	mockMvc.perform(post("/profile/password")
    			.param("newPassword", "new-secret")
    			.param("confirmPassword", "new-secret"))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/login?validation=2"));

    	verify(profileBO, org.mockito.Mockito.never()).updateMemberPassword(
    			org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void authenticatedMemberCanUploadProfilePhoto() throws Exception {
    	MockHttpSession session = session(authenticatedMember(7));
    	MockMultipartFile upload = new MockMultipartFile(
    			"profilePhoto", "avatar.png", "image/png", new byte[] {1, 2, 3});
    	when(profilePhotoStorage.store(7, upload))
    			.thenReturn(new StoredProfilePhoto("/uploads/profile/7-avatar.png", Path.of("/tmp/avatar.png")));
    	when(profileBO.updateProfilePhoto(7, "/uploads/profile/7-avatar.png")).thenReturn(1);

    	mockMvc.perform(multipart("/profile/photo").file(upload).session(session))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/profile/edit?photo=updated"));

    	verify(profileBO).updateProfilePhoto(7, "/uploads/profile/7-avatar.png");
    	org.junit.jupiter.api.Assertions.assertEquals("/uploads/profile/7-avatar.png",
    			((LoginBEAN) session.getAttribute("loginBEAN")).getPic());
    }

    @Test
    void anonymousPhotoUploadRedirectsToLogin() throws Exception {
    	MockMultipartFile upload = new MockMultipartFile(
    			"profilePhoto", "avatar.png", "image/png", new byte[] {1, 2, 3});

    	mockMvc.perform(multipart("/profile/photo").file(upload))
    			.andExpect(status().is3xxRedirection())
    			.andExpect(redirectedUrl("/login?validation=2"));

    	org.mockito.Mockito.verifyNoInteractions(profilePhotoStorage);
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

    private ProfileBEAN profile(int memberId, String firstName, String lastName) {
        ProfileBEAN profile = new ProfileBEAN();
        profile.setMemberId(memberId);
        profile.setUserId("member-" + memberId);
        profile.setFirstName(firstName);
        profile.setLastName(lastName);
        profile.setGender("f");
        return profile;
    }
}
