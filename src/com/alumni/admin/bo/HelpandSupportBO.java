package com.alumni.admin.bo;

import java.sql.SQLException;
import java.util.List;

import com.alumni.admin.beans.HelpandSupportBEAN;
import com.alumni.admin.dao.HelpandSupportDAO;
import com.alumni.service.EmailDeliveryService;
import org.springframework.stereotype.Service;

@Service
public class HelpandSupportBO {
	private final HelpandSupportDAO helpAndSupportDAO;
	private final EmailDeliveryService emailDeliveryService;

	public HelpandSupportBO(HelpandSupportDAO helpAndSupportDAO, EmailDeliveryService emailDeliveryService) {
		this.helpAndSupportDAO = helpAndSupportDAO;
		this.emailDeliveryService = emailDeliveryService;
	}

	public List<HelpandSupportBEAN> HelpandSupportDisplay() throws SQLException {
		return helpAndSupportDAO.HelpandSupportDisplay();
	}

	public void deleteHelpandSupport(int requestId) throws SQLException {
		helpAndSupportDAO.deleteHelpandSupport(requestId);
	}

	public boolean replyToRequest(int requestId, String reply) throws SQLException {
		HelpandSupportBEAN request = helpAndSupportDAO.findHelpandSupport(requestId);
		if (request == null) {
			return false;
		}
		emailDeliveryService.sendSupportReply(request.getEmail_id(), reply);
		helpAndSupportDAO.deleteHelpandSupport(requestId);
		return true;
	}
}
