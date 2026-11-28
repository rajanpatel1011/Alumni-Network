package com.alumni.bo;

import com.alumni.beans.DocRequestAppBean;
import com.alumni.dao.DocRequestAppDAO;
import org.springframework.stereotype.Service;
import java.sql.SQLException;

@Service
public class DocRequestAppBO {

	public int DocRequest(DocRequestAppBean app, int m_id, String email) throws SQLException {
		return new DocRequestAppDAO().sendDocRequest(app, m_id, email);

	}

}
