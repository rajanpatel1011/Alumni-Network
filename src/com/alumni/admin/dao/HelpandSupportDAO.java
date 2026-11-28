package com.alumni.admin.dao;

	import java.sql.Connection;
	import java.sql.PreparedStatement;
	import java.sql.ResultSet;
	import java.sql.SQLException;
	import java.util.ArrayList;
	import java.util.List;

	import com.alumni.admin.beans.HelpandSupportBEAN;
	import com.alumni.dao.ConnectionDAO;
	import org.springframework.stereotype.Repository;

	@Repository
	public class HelpandSupportDAO {

		public List<HelpandSupportBEAN> HelpandSupportDisplay() throws SQLException {
			try (Connection connection = ConnectionDAO.getConnection();
					PreparedStatement statement = connection.prepareStatement(
							"select h_Id,email_Id,msg from helpsuppot order by h_Id");
					ResultSet results = statement.executeQuery()) {
				List<HelpandSupportBEAN> requests = new ArrayList<>();
				while (results.next()) {
					HelpandSupportBEAN request = new HelpandSupportBEAN();
					request.setH_id(results.getInt("h_Id"));
					request.setEmail_id(results.getString("email_Id"));
					request.setMessage(results.getString("msg"));
					requests.add(request);
				}
				return requests;
			}
		}

		public HelpandSupportBEAN findHelpandSupport(int requestId) throws SQLException {
			try (Connection connection = ConnectionDAO.getConnection();
					PreparedStatement statement = connection.prepareStatement(
							"select h_Id,email_Id,msg from helpsuppot where h_Id=?")) {
				statement.setInt(1, requestId);
				try (ResultSet results = statement.executeQuery()) {
					if (!results.next()) {
						return null;
					}
					HelpandSupportBEAN request = new HelpandSupportBEAN();
					request.setH_id(results.getInt("h_Id"));
					request.setEmail_id(results.getString("email_Id"));
					request.setMessage(results.getString("msg"));
					return request;
				}
			}
		}

		public void deleteHelpandSupport(int requestId) throws SQLException {
			try (Connection connection = ConnectionDAO.getConnection();
					PreparedStatement statement = connection.prepareStatement(
							"delete from helpsuppot where h_Id=?")) {
				statement.setInt(1, requestId);
				statement.executeUpdate();
			}
		}
	}
