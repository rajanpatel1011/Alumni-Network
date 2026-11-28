package com.alumni.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.alumni.beans.SearchMembersBEAN;

public class SearchMembersDAO {

	public List<SearchMembersBEAN> getSearchMembers(String searchText, String optionSelected, int b_Id, int p_Id,
			int loginId) throws SQLException {

		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement ps1;
			String whereName = " and m.f_name Like ? ";
			String base = "select m.m_Id,m.u_Id,m.f_name,m.l_name,m.profile_pic,b.Branch_Name as b_Name,"
					+ "p.Passout_yr as p_Name from members m,branch b,passout_year p "
					+ "where m.b_Id=b.b_Id and m.p_Id=p.p_Id";

			if (optionSelected.equals("1")) {
				ps1 = con.prepareStatement(
						base + whereName + "and m.m_Id<>? order by m.f_name,m.l_name");
				ps1.setString(1, searchText + "%");
				ps1.setInt(2, loginId);
			} else if (optionSelected.equals("2")) {
				ps1 = con.prepareStatement(
						base + whereName + "and m.p_Id=? and m.b_Id=? and m.m_Id<>? "
								+ "order by m.f_name,m.l_name");
				ps1.setString(1, searchText + "%");
				ps1.setInt(2, p_Id);
				ps1.setInt(3, b_Id);
				ps1.setInt(4, loginId);
			} else if (optionSelected.equals("3")) {
				ps1 = con.prepareStatement(
						base + whereName + "and m.p_Id=? and m.m_Id<>? order by m.f_name,m.l_name");
				ps1.setString(1, searchText + "%");
				ps1.setInt(2, p_Id);
				ps1.setInt(3, loginId);
			} else if (optionSelected.equals("4")) {
				ps1 = con.prepareStatement(
						base + whereName + "and m.b_Id=? and m.m_Id<>? order by m.f_name,m.l_name");
				ps1.setString(1, searchText + "%");
				ps1.setInt(2, b_Id);
				ps1.setInt(3, loginId);
			} else {
				ps1 = con.prepareStatement(
						base + whereName + "and m.m_Id<>? order by m.f_name,m.l_name");
				ps1.setString(1, searchText + "%");
				ps1.setInt(2, loginId);
			}

			ResultSet rs1 = ps1.executeQuery();

			List<SearchMembersBEAN> array;
			SearchMembersBEAN bean;
			if (rs1.next()) {
				array = new ArrayList<SearchMembersBEAN>();
				do {
					bean = new SearchMembersBEAN();
					bean.setmId(rs1.getInt(1));
					bean.setuId(rs1.getString(2));
					bean.setFname(rs1.getString(3));
					bean.setLname(rs1.getString(4));
					bean.setPicUrl(rs1.getString(5));
					bean.setBranch(rs1.getString(6));
					bean.setYear(rs1.getString(7));

					array.add(bean);
				} while (rs1.next());
				return array;
			} else {
				return new ArrayList<>();
			}
		} finally {
			ConnectionDAO.closeConnection(con);
		}

	}

	public Map<Integer, String> getBranches() throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement statement = con.prepareStatement(
					"SELECT b_Id,Branch_Name FROM branch ORDER BY Branch_Name");
			ResultSet result = statement.executeQuery();
			Map<Integer, String> branches = new LinkedHashMap<>();
			while (result.next()) {
				branches.put(result.getInt(1), result.getString(2));
			}
			return branches;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public Map<Integer, String> getPassoutYears() throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement statement = con.prepareStatement(
					"SELECT p_Id,Passout_yr FROM passout_year ORDER BY Passout_yr");
			ResultSet result = statement.executeQuery();
			Map<Integer, String> years = new LinkedHashMap<>();
			while (result.next()) {
				years.put(result.getInt(1), result.getString(2));
			}
			return years;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public List<SearchMembersBEAN> getDirectory(Integer branchId, Integer passoutYearId, int loginId)
			throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			String sql = "SELECT m.m_Id,m.u_Id,m.f_name,m.l_name,m.profile_pic,"
					+ "b.Branch_Name,p.Passout_yr FROM members m "
					+ "JOIN branch b ON m.b_Id=b.b_Id JOIN passout_year p ON m.p_Id=p.p_Id "
					+ "WHERE m.m_Id<>?";
			List<Object> parameters = new ArrayList<>();
			parameters.add(loginId);
			if (branchId != null) {
				sql += " AND m.b_Id=?";
				parameters.add(branchId);
			}
			if (passoutYearId != null) {
				sql += " AND m.p_Id=?";
				parameters.add(passoutYearId);
			}
			sql += " ORDER BY m.f_name,m.l_name";

			PreparedStatement statement = con.prepareStatement(sql);
			for (int i = 0; i < parameters.size(); i++) {
				Object parameter = parameters.get(i);
				if (parameter instanceof Integer integer) {
					statement.setInt(i + 1, integer);
				}
			}
			ResultSet result = statement.executeQuery();
			List<SearchMembersBEAN> members = new ArrayList<>();
			while (result.next()) {
				SearchMembersBEAN member = new SearchMembersBEAN();
				member.setmId(result.getInt(1));
				member.setuId(result.getString(2));
				member.setFname(result.getString(3));
				member.setLname(result.getString(4));
				member.setPicUrl(result.getString(5));
				member.setBranch(result.getString(6));
				member.setYear(result.getString(7));
				members.add(member);
			}
			return members;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

}
