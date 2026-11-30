package com.alumni.admin.bo;

import java.sql.SQLException;
import java.util.List;

import com.alumni.admin.dao.UserAppDAO;
import com.alumni.admin.beans.UserAppBEAN;
import org.springframework.stereotype.Service;

@Service
public class UserAppBO {

	public List<UserAppBEAN> displayApp() throws SQLException {
		UserAppDAO dao = new UserAppDAO();
		List<UserAppBEAN> bean = dao.displayListOfApp();
		return bean;
	}

	public void deleteApp(int u) throws SQLException {
		UserAppDAO dao = new UserAppDAO();
		dao.deleteApp(u);
	}

	public void updateAppStatus(UserAppBEAN d) throws SQLException {
		UserAppDAO dao = new UserAppDAO();
		dao.updateAppStatus(d);
	}

	public int getStatus(int doc) throws SQLException {
		UserAppDAO dao = new UserAppDAO();
		return dao.getStatus(doc);
	}

	public int getmem(int doc) throws SQLException {
		UserAppDAO dao = new UserAppDAO();
		return dao.getmem(doc);
	}

	public String getemail(int doc) throws SQLException {
		UserAppDAO dao = new UserAppDAO();
		return dao.getemail(doc);
	}
}
