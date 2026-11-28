package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.beans.InitBEAN;
import com.alumni.admin.beans.InitModBEAN;
import com.alumni.admin.beans.UserAppBEAN;
import com.alumni.admin.bo.InitModBO;
import com.alumni.admin.bo.InitUserBO;
import com.alumni.admin.bo.UserAppBO;
import com.alumni.admin.bo.BranchBO;
import com.alumni.admin.bo.PassoutYearBO;
import com.alumni.beans.BranchDrpBEAN;
import com.alumni.beans.PassoutYrDrpBEAN;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AdminQueueFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserAppBO userAppBO;

    @MockitoBean
    private InitUserBO initUserBO;

    @MockitoBean
    private InitModBO initModBO;

    @MockitoBean
    private BranchBO branchBO;

    @MockitoBean
    private PassoutYearBO passoutYearBO;

    @Test
    void unauthenticatedApplicationQueueIsUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/user-applications"))
                .andExpect(status().isUnauthorized());
        verify(userAppBO, never()).displayApp();
    }

    @Test
    void adminSessionWithoutLoggedInFlagIsUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/user-applications")
                        .session(session(new AdminLoginBEAN())))
                .andExpect(status().isUnauthorized());
        verify(userAppBO, never()).displayApp();
    }

    @Test
    void everyAdminQueueMutationRequiresAnAuthenticatedAdmin() throws Exception {
        mockMvc.perform(post("/UpdateUserAppSERVLET")
                        .param("result", "12")
                        .param("status", "ready"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/DeleteUserAppSERVLET").param("result", "12"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/UserAppDeleteSERVLET"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/admin/initial-users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/InitUserSERVLET")
                        .param("uid", "ravi").param("pwd", "secret").param("cpwd", "secret")
                        .param("fname", "Ravi").param("lname", "Shah").param("gender", "m")
                        .param("dob", "2000-01-01").param("email", "ravi@example.com")
                        .param("branch", "3").param("inputPassyr", "15").param("enrno", "ENR-1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/initial-moderators"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/initMod.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/BecomemInitModSERVLET").param("flag", "9"))
                .andExpect(status().isUnauthorized());

        verify(userAppBO, never()).getStatus(12);
        verify(userAppBO, never()).updateAppStatus(any());
        verify(userAppBO, never()).deleteApp(12);
        verify(branchBO, never()).listBranches();
        verify(passoutYearBO, never()).listYears();
        verify(initUserBO, never()).adduser(any());
        verify(initModBO, never()).getIntUserList();
        verify(initModBO, never()).BecomeInitMod(any());
    }

    @Test
    void authenticatedAdminCanViewUserApplications() throws Exception {
        UserAppBEAN application = new UserAppBEAN();
        application.setDoc_Id(12);
        application.setSenderName("Asha Patel");
        when(userAppBO.displayApp()).thenReturn(List.of(application));

        mockMvc.perform(get("/UserAppDiaplySERVLET").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-user-applications"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Asha Patel")));
    }

    @Test
    void authenticatedAdminCanUpdateApplicationStatus() throws Exception {
        when(userAppBO.getStatus(12)).thenReturn(1);

        mockMvc.perform(post("/admin/user-applications/12/status")
                .session(session(admin()))
                .param("status", "ready"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/user-applications"));

        verify(userAppBO).updateAppStatus(
                org.mockito.ArgumentMatchers.argThat(update ->
                        update.getDoc_Id() == 12 && update.getStatus() == 0));
    }

    @Test
    void authenticatedAdminCanDeleteApplication() throws Exception {
        mockMvc.perform(post("/DeleteUserAppSERVLET")
                .session(session(admin()))
                .param("result", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/user-applications"));
        verify(userAppBO).deleteApp(12);
    }

    @Test
    void initialUserFormLoadsOptions() throws Exception {
        BranchDrpBEAN branch = new BranchDrpBEAN();
        branch.setBranchId(3);
        branch.setBranch("Computer");
        PassoutYrDrpBEAN year = new PassoutYrDrpBEAN();
        year.setPassOutYearId(15);
        year.setPassOutYear("2024");
        when(branchBO.listBranches()).thenReturn(List.of(branch));
        when(passoutYearBO.listYears()).thenReturn(List.of(year));

        mockMvc.perform(get("/admin/initial-users").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-initial-users"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Computer")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("2024")));
    }

    @Test
    void initialUserCreationUsesSubmittedData() throws Exception {
        InitBEAN created = new InitBEAN();
        created.setSuccess(true);
        when(initUserBO.adduser(any(InitBEAN.class))).thenReturn(created);

        mockMvc.perform(post("/InitUserSERVLET")
                .session(session(admin()))
                .param("uid", "ravi")
                .param("pwd", "secret")
                .param("cpwd", "secret")
                .param("fname", "Ravi")
                .param("lname", "Shah")
                .param("gender", "m")
                .param("dob", "2000-01-01")
                .param("email", "ravi@example.com")
                .param("branch", "3")
                .param("inputPassyr", "15")
                .param("enrno", "ENR-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/initial-users?notice=created"));

        verify(initUserBO).adduser(
                org.mockito.ArgumentMatchers.argThat(user ->
                        "ravi".equals(user.getUID())
                                && "Ravi".equals(user.getFname())
                                && 3 == user.getBranch()
                                && 15 == user.getPassyear()));
    }

    @Test
    void initialModeratorQueueCanPromoteCandidate() throws Exception {
        InitModBEAN candidate = new InitModBEAN();
        candidate.setM_Id(9);
        when(initModBO.getIntUserList()).thenReturn(List.of(candidate));

        mockMvc.perform(get("/InitModDisplaySERVLET").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-initial-moderators"));

        mockMvc.perform(post("/BecomemInitModSERVLET")
                .session(session(admin()))
                .param("flag", "9"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/initial-moderators?notice=promoted"));

        verify(initModBO).BecomeInitMod(
                org.mockito.ArgumentMatchers.argThat(member -> member.getM_Id() == 9));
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
