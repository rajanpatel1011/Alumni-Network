package com.alumni.bo;

import java.sql.SQLException;
import java.util.List;

import com.alumni.beans.MsgBEAN;
import com.alumni.dao.MsgDAO;
import org.springframework.stereotype.Service;

@Service
public class MsgBO {

	public List<MsgBEAN> msg(int member_id) throws ClassNotFoundException, SQLException {
		return new MsgDAO().msg(member_id);
	}

	public int send(int senderId, Integer recipientId, String recipientName, String text)
			throws SQLException {
		return new MsgDAO().send(senderId, recipientId, recipientName, text);
	}

}