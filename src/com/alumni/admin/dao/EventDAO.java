package com.alumni.admin.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.alumni.admin.beans.EventCreateBEAN;
import com.alumni.admin.beans.EventDisplayBEAN;
import com.alumni.dao.ConnectionDAO;

public class EventDAO {

	public void CreateEvent(EventCreateBEAN bean) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement(
						"INSERT INTO event (title, evnt_Pic, org_dat_time, description, date_time, flag) " +
								"VALUES (?, ?, ?, ?, now(), 1)")) {
			statement.setString(1, bean.getTitle());
			statement.setString(2, bean.getEvent_pic());
			statement.setTimestamp(3, new Timestamp(bean.getOrgdate().getTime()));
			statement.setString(4, bean.getDescription());
			statement.executeUpdate();
		}
	}

	public void DeleteEvent(EventCreateBEAN bean) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement("delete from event where evnt_Id=?")) {
			statement.setInt(1, bean.getE_id());
			statement.executeUpdate();
		}
	}

	public String eventPicture(int eventId) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement(
						"select evnt_Pic from event where evnt_Id=?")) {
			statement.setInt(1, eventId);
			try (ResultSet rs = statement.executeQuery()) {
				return rs.next() ? rs.getString("evnt_Pic") : null;
			}
		}
	}

	public List<EventDisplayBEAN> eventDisplay() throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement(
						"SELECT evnt_Id,title,evnt_Pic,org_dat_time,description,date_time,flag " +
								"FROM event ORDER BY date_time DESC, evnt_Id DESC");
				ResultSet rs = statement.executeQuery()) {
			List<EventDisplayBEAN> events = new ArrayList<>();
			while (rs.next()) {
				EventDisplayBEAN event = new EventDisplayBEAN();
				event.setEvent_id(rs.getInt("evnt_Id"));
				event.setTitle(rs.getString("title"));
				event.setPic_path(rs.getString("evnt_Pic"));
				event.setOrg_date(rs.getTimestamp("org_dat_time"));
				event.setDescription(rs.getString("description"));
				event.setPosteddate(rs.getTimestamp("date_time"));
				event.setFlag(rs.getInt("flag"));
				events.add(event);
			}
			return events;
		}
	}

	public void eventVisibilityON(int e_id) throws SQLException {
		setEventVisibility(e_id, 1);
	}

	public void eventVisibilityOFF(int e_id) throws SQLException {
		setEventVisibility(e_id, 0);
	}

	private void setEventVisibility(int eventId, int visible) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement("update event set flag=? where evnt_Id=?")) {
			statement.setInt(1, visible);
			statement.setInt(2, eventId);
			statement.executeUpdate();
		}
	}

}
