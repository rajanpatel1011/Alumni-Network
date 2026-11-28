package com.alumni.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.alumni.beans.LoginBEAN;
import com.alumni.beans.SearchMembersBEAN;
import com.alumni.bo.SearchMembersBO;

@SpringBootTest
@AutoConfigureMockMvc
class MemberSearchFlowTests {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SearchMembersBO searchMembersBO;

	@Test
	void searchPageRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/members"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?validation=2"));
	}

	@Test
	void directorySupportsBranchAndPassoutFilters() throws Exception {
		SearchMembersBEAN member = new SearchMembersBEAN();
		member.setmId(9);
		member.setFname("Ravi");
		member.setLname("Shah");
		member.setBranch("Computer Engineering");
		member.setYear("2024");

		when(searchMembersBO.getBranches()).thenReturn(Map.of(3, "Computer Engineering"));
		when(searchMembersBO.getPassoutYears()).thenReturn(Map.of(2024, "2024"));
		when(searchMembersBO.getDirectory(3, 2024, 7)).thenReturn(List.of(member));

		mockMvc.perform(get("/members")
				.session(session())
				.param("branchId", "3")
				.param("passoutYearId", "2024"))
				.andExpect(status().isOk())
				.andExpect(view().name("member-search"))
				.andExpect(content().string(containsString("Ravi Shah")))
				.andExpect(content().string(containsString("Filter directory")));
	}

	@Test
	void authenticatedMemberCanSearchMembers() throws Exception {
		SearchMembersBEAN member = new SearchMembersBEAN();
		member.setmId(9);
		member.setFname("Ravi");
		member.setLname("Shah");
		member.setBranch("Computer Engineering");
		member.setYear("2024");
		member.setPicUrl("/uploads/ravi.jpg");

		when(searchMembersBO.getSearchMembers("Ra", "1", 3, 2024, 7))
				.thenReturn(List.of(member));

		mockMvc.perform(post("/SearchMembersSERVLET")
				.session(session())
				.param("st", "Ra")
				.param("optionseleced", "1"))
				.andExpect(status().isOk())
				.andExpect(view().name("member-search"))
				.andExpect(content().string(containsString("Ravi Shah")))
				.andExpect(content().string(containsString("/StudentSERVLET?id=9")));
	}

	@Test
	void blankSearchDoesNotQueryDatabase() throws Exception {
		mockMvc.perform(post("/members/search")
				.session(session())
				.param("st", " ")
				.param("optionseleced", "1"))
				.andExpect(status().isOk())
				.andExpect(view().name("member-search"))
				.andExpect(content().string(containsString("Find members")));

		verify(searchMembersBO, never()).getSearchMembers(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.anyInt());
	}

	@Test
	void searchDatabaseFailureReturnsServiceUnavailable() throws Exception {
		when(searchMembersBO.getSearchMembers("Ra", "1", 3, 2024, 7))
				.thenThrow(new SQLException("database unavailable"));

		mockMvc.perform(post("/members/search")
				.session(session())
				.param("st", "Ra")
				.param("optionseleced", "1"))
				.andExpect(status().isServiceUnavailable());
	}

	private MockHttpSession session() {
		LoginBEAN user = new LoginBEAN();
		user.setM_id(7);
		user.setB_id(3);
		user.setP_id(2024);
		MockHttpSession session = new MockHttpSession();
		session.setAttribute("loginBEAN", user);
		return session;
	}
}
