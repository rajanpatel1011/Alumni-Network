package com.alumni.bo;

import java.sql.SQLException;
import java.util.Map;
import java.util.List;

import org.springframework.stereotype.Service;

import com.alumni.beans.SearchMembersBEAN;
import com.alumni.dao.SearchMembersDAO;

@Service
public class SearchMembersBO {

	public List<SearchMembersBEAN> getSearchMembers(String searchText, String optionSelected, int b_Id, int p_Id,
			int loginId) throws SQLException {
		SearchMembersDAO dao = new SearchMembersDAO();
		List<SearchMembersBEAN> bean = dao.getSearchMembers(searchText, optionSelected, b_Id, p_Id, loginId);
		return bean;
	}

	public Map<Integer, String> getBranches() throws SQLException {
		return new SearchMembersDAO().getBranches();
	}

	public Map<Integer, String> getPassoutYears() throws SQLException {
		return new SearchMembersDAO().getPassoutYears();
	}

	public List<SearchMembersBEAN> getDirectory(Integer branchId, Integer passoutYearId, int loginId)
			throws SQLException {
		return new SearchMembersDAO().getDirectory(branchId, passoutYearId, loginId);
	}

}
