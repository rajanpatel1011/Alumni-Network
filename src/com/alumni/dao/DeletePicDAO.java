package com.alumni.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.alumni.beans.PhotoUploadBean;

public class DeletePicDAO {
	public String ownedPhotoPath(int photoId, int memberId) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement owner = con.prepareStatement(
					"select p.picture_loc from photos p "
					+ "join album a on a.a_Id=p.a_Id "
					+ "where p.ph_Id=? and a.uplodr_Id=?");
			owner.setInt(1, photoId);
			owner.setInt(2, memberId);
			ResultSet result = owner.executeQuery();
			return result.next() ? result.getString(1) : null;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public int deleteOwnedPhoto(int photoId, int memberId) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement owner = con.prepareStatement(
					"select p.ph_Id from photos p "
					+ "join album a on a.a_Id=p.a_Id "
					+ "where p.ph_Id=? and a.uplodr_Id=?");
			owner.setInt(1, photoId);
			owner.setInt(2, memberId);
			ResultSet result = owner.executeQuery();
			if (!result.next()) {
				return 0;
			}
			PreparedStatement photo = con.prepareStatement(
					"delete from photos where ph_Id=?");
			photo.setInt(1, photoId);
			return photo.executeUpdate();
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public String selectPhoto(PhotoUploadBean bean) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement p = con.prepareStatement("Select picture_loc from photos WHERE ph_Id=?;");
			p.setInt(1, bean.getPhoto_id());
			ResultSet rs = p.executeQuery();
			if (rs.next()) {
				String path = rs.getString(1);
				return path;
			}

		} finally {

			ConnectionDAO.closeConnection(con);
		}
		return null;

	}

	public void delectPhoto(PhotoUploadBean bean) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement p = con.prepareStatement("DELETE FROM photos WHERE ph_Id=?;");
			p.setInt(1, bean.getPhoto_id());
			p.executeUpdate();

		} finally {
			ConnectionDAO.closeConnection(con);
		}

	}

}
