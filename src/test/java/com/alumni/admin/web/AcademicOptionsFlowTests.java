package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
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

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AcademicOptionsFlowTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BranchBO branchBO;

    @MockitoBean
    private PassoutYearBO passoutYearBO;

    @Test
    void unauthenticatedBranchListIsUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/branches"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/branch.jsp"))
                .andExpect(status().isUnauthorized());
        verify(branchBO, never()).listBranches();
    }

    @Test
    void everyAcademicOptionMutationAndQueueRequiresAnAuthenticatedAdmin() throws Exception {
        mockMvc.perform(post("/BranchAddSERVLET").param("inputbranch", "Computer"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/DelBranchSERVLET").param("flag", "3"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/PassoutYearDisplaySERVLET"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/passoutYear.jsp"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/PassoutYearAddSERVLET").param("year", "2025"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/DelPassoutYearSERVLET").param("flag", "15"))
                .andExpect(status().isUnauthorized());

        verify(branchBO, never()).checkAddedBranch(anyString());
        verify(branchBO, never()).addBranch(anyString());
        verify(branchBO, never()).delectBranch(3);
        verify(passoutYearBO, never()).listYears();
        verify(passoutYearBO, never()).checkAddYear(anyString());
        verify(passoutYearBO, never()).addYear(anyString());
        verify(passoutYearBO, never()).deleteYear(15);
    }

    @Test
    void authenticatedAdminSeesBranches() throws Exception {
        BranchDrpBEAN branch = new BranchDrpBEAN();
        branch.setBranchId(3);
        branch.setBranch("Computer Engineering");
        when(branchBO.listBranches()).thenReturn(List.of(branch));

        mockMvc.perform(get("/BranchDisplaySERVLET").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-branches"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Computer Engineering")));
    }

    @Test
    void branchAddIsDuplicateChecked() throws Exception {
        when(branchBO.checkAddedBranch("Computer Engineering")).thenReturn(1);

        mockMvc.perform(post("/BranchAddSERVLET")
                .session(session(admin()))
                .param("inputbranch", "Computer Engineering"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/branches?notice=duplicate"));

        verify(branchBO, never()).addBranch(anyString());
    }

    @Test
    void authenticatedAdminCanDeleteBranch() throws Exception {
        mockMvc.perform(post("/DelBranchSERVLET")
                .session(session(admin()))
                .param("flag", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/branches?notice=deleted"));
        verify(branchBO).delectBranch(3);
    }

    @Test
    void authenticatedAdminSeesPassoutYears() throws Exception {
        PassoutYrDrpBEAN year = new PassoutYrDrpBEAN();
        year.setPassOutYearId(15);
        year.setPassOutYear("2024");
        when(passoutYearBO.listYears()).thenReturn(List.of(year));

        mockMvc.perform(get("/PassoutYearDisplaySERVLET").session(session(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-passout-years"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("2024")));
    }

    @Test
    void invalidPassoutYearIsRejected() throws Exception {
        mockMvc.perform(post("/PassoutYearAddSERVLET")
                .session(session(admin()))
                .param("year", "24"))
                .andExpect(status().isBadRequest());
        verify(passoutYearBO, never()).addYear(anyString());
    }

    @Test
    void authenticatedAdminCanDeletePassoutYear() throws Exception {
        mockMvc.perform(post("/DelPassoutYearSERVLET")
                .session(session(admin()))
                .param("flag", "15"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/passout-years?notice=deleted"));
        verify(passoutYearBO).deleteYear(15);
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
