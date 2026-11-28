package com.alumni.admin.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.alumni.admin.beans.NewsBEAN;

import com.alumni.dao.ConnectionDAO;

public class NewsDAO {

	public List<NewsBEAN> news() throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement(
						"select n_Id,title,description,hide,date_time from news order by date_time desc, n_Id desc");
				ResultSet rs = statement.executeQuery()) {
			List<NewsBEAN> news = new ArrayList<>();
			while (rs.next()) {
				NewsBEAN item = new NewsBEAN();
				item.setNewsId(rs.getInt("n_Id"));
				item.setTitle(rs.getString("title"));
				item.setDescription(rs.getString("description"));
				item.setHideStatus(rs.getInt("hide"));
				item.setDate_time(rs.getTimestamp("date_time"));
				news.add(item);
			}
			return news;
		}
	}

	public NewsBEAN createNews(NewsBEAN bean) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement(
						"insert into news(title,description,hide,date_time) values(?,?,?,now())")) {
			statement.setString(1, bean.getTitle());
			statement.setString(2, bean.getDescription());
			statement.setInt(3, bean.getHideStatus());
			bean.setSuccess(statement.executeUpdate() == 1);
			return bean;
		}
	}

	public void deleteNews(int newsId) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement("delete from news where n_Id=?")) {
			statement.setInt(1, newsId);
			statement.executeUpdate();
		}
	}

	public void setNewsVisibility(int newsId, int hideStatus) throws SQLException {
		try (Connection con = ConnectionDAO.getConnection();
				PreparedStatement statement = con.prepareStatement("update news set hide=? where n_Id=?")) {
			statement.setInt(1, hideStatus);
			statement.setInt(2, newsId);
			statement.executeUpdate();
		}
	}

}
