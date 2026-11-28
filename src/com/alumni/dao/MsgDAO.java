package com.alumni.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.alumni.beans.MsgBEAN;

public class MsgDAO {

	// ---------------------------------- Method for fetching messages from
	// db----------------------

	public List<MsgBEAN> msg(int member_id) throws ClassNotFoundException, SQLException

	{
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();

			String s = "select forum.creator_id,members.f_name,members.l_name,forum.desription,forum.date_time from forum, members where (forum.creator_id=members.m_id) and (forum.reciver_id=?);";

			PreparedStatement ps = con.prepareStatement(s);
			ps.setInt(1, member_id);
			ResultSet rs = ps.executeQuery();
			List<MsgBEAN> array = new ArrayList<MsgBEAN>();
			MsgBEAN mb;

			if (rs.next()) {
				do {
					mb = new MsgBEAN();

					mb.setCreator_id(rs.getInt(1));
					mb.setF_name(rs.getString(2));
					mb.setL_name(rs.getString(3));
					mb.setDisription(rs.getString(4));
					mb.setDate_time(rs.getDate(5));

					array.add(mb);

				} while (rs.next());
				return array;
			} else {
				return new ArrayList<>();
			}
		} finally {
			ConnectionDAO.closeConnection(con);
		}

	}

	public int send(int senderId, Integer recipientId, String recipientName, String text)
			throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			Integer resolvedRecipient = recipientId;
			if (resolvedRecipient == null && recipientName != null && !recipientName.isBlank()) {
				String[] parts = recipientName.trim().split("\\s+", 2);
				PreparedStatement lookup;
				if (parts.length == 2) {
					lookup = con.prepareStatement(
							"select m_Id from members where f_name=? and l_name=? and m_Id<>? limit 1");
					lookup.setString(1, parts[0]);
					lookup.setString(2, parts[1]);
					lookup.setInt(3, senderId);
				} else {
					lookup = con.prepareStatement(
							"select m_Id from members where (f_name=? or l_name=? or u_Id=?) and m_Id<>? limit 1");
					lookup.setString(1, parts[0]);
					lookup.setString(2, parts[0]);
					lookup.setString(3, parts[0]);
					lookup.setInt(4, senderId);
				}
				ResultSet found = lookup.executeQuery();
				if (found.next()) {
					resolvedRecipient = found.getInt(1);
				}
			}
			if (resolvedRecipient == null || resolvedRecipient <= 0) {
				return -1;
			}

			PreparedStatement recipient = con.prepareStatement(
					"select 1 from members where m_Id=?");
			recipient.setInt(1, resolvedRecipient);
			if (!recipient.executeQuery().next()) {
				return -1;
			}

			PreparedStatement insert = con.prepareStatement(
					"insert into forum(p_sub,perm_Id,creator_id,date_time,reciver_Id,desription,delete_flag)"
							+ " values(?,?,?,?,?,?,0)");
			insert.setString(1, "Private message");
			insert.setInt(2, 5);
			insert.setInt(3, senderId);
			insert.setTimestamp(4, new java.sql.Timestamp(System.currentTimeMillis()));
			insert.setInt(5, resolvedRecipient);
			insert.setString(6, text);
			return insert.executeUpdate();
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

}
