package com.alumni.bo;

import java.sql.SQLException;
import java.util.List;

import com.alumni.beans.ReportedUserBEAN;
import com.alumni.dao.ReportedUserDAO;
import org.springframework.stereotype.Service;

@Service
public class ReportedUserBO {

	public List<ReportedUserBEAN> reportedUserViewBO(int batch_id, int passout_id)
			throws ClassNotFoundException, SQLException
	// View of Reported users
	{

		ReportedUserDAO rudao = new ReportedUserDAO();
		List<ReportedUserBEAN> rub = rudao.reportedUserView(batch_id, passout_id);
		return rub;
	}

	public void reportedUserWarnBO(int reported_User_Id) throws ClassNotFoundException, SQLException {
		throw new UnsupportedOperationException("Use warning text overload.");
	}

	public void reportedUserWarnBO(int reportedUserId, String warning)
			throws ClassNotFoundException, SQLException {
		new ReportedUserDAO().reportedUserWarn(reportedUserId, warning);
	}

}
