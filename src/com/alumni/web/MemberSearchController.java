package com.alumni.web;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import com.alumni.beans.LoginBEAN;
import com.alumni.beans.SearchMembersBEAN;
import com.alumni.bo.SearchMembersBO;

@Controller
public class MemberSearchController {
	private static final Logger logger = LoggerFactory.getLogger(MemberSearchController.class);

	private final SearchMembersBO searchMembersBO;

	public MemberSearchController(SearchMembersBO searchMembersBO) {
		this.searchMembersBO = searchMembersBO;
	}

	@GetMapping({"/members", "/member/search", "/searchmember.jsp"})
	public String searchPage(
			@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam(name = "branchId", required = false) Integer branchId,
			@RequestParam(name = "passoutYearId", required = false) Integer passoutYearId,
			Model model) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		loadDirectory(user, branchId, passoutYearId, model);
		model.addAttribute("searched", false);
		model.addAttribute("searchText", "");
		model.addAttribute("optionSelected", "1");
		return "member-search";
	}

	@PostMapping({"/members/search", "/SearchMembersSERVLET"})
	public String search(
			@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam(name = "st", required = false) String searchText,
			@RequestParam(name = "optionseleced", required = false, defaultValue = "1") String optionSelected,
			Model model) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		loadFilterOptions(model);

		List<SearchMembersBEAN> members = new ArrayList<>();
		String text = searchText == null ? "" : searchText.trim();
		if (!text.isBlank()) {
			try {
				members = searchMembersBO.getSearchMembers(text, optionSelected,
						user.getB_id(), user.getP_id(), user.getM_id());
			} catch (SQLException exception) {
				logger.error("Member search failed for member {}", user.getM_id(), exception);
				throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
						"Member search is temporarily unavailable.", exception);
			}
		}

		model.addAttribute("members", members);
		model.addAttribute("searched", true);
		model.addAttribute("searchText", text);
		model.addAttribute("optionSelected", optionSelected);
		return "member-search";
	}

	private void loadDirectory(LoginBEAN user, Integer branchId, Integer passoutYearId, Model model) {
		try {
			loadFilterOptions(model);
			model.addAttribute("members",
					searchMembersBO.getDirectory(branchId, passoutYearId, user.getM_id()));
			model.addAttribute("branchId", branchId);
			model.addAttribute("passoutYearId", passoutYearId);
		} catch (SQLException exception) {
			logger.error("Member directory could not be loaded for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Member directory is temporarily unavailable.", exception);
		}
	}

	private void loadFilterOptions(Model model) {
		try {
			model.addAttribute("branches", searchMembersBO.getBranches());
			model.addAttribute("passoutYears", searchMembersBO.getPassoutYears());
		} catch (SQLException exception) {
			logger.error("Member directory options could not be loaded", exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Member directory is temporarily unavailable.", exception);
		}
	}
}
