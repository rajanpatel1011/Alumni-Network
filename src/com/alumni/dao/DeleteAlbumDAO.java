package com.alumni.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import com.alumni.beans.DeleteAlbumBEAN;

public class DeleteAlbumDAO {

	public List<String> ownedAlbumMediaPaths(int albumId, int memberId) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement album = con.prepareStatement(
					"select upload_pic from album where a_Id=? and uplodr_Id=?");
			album.setInt(1, albumId);
			album.setInt(2, memberId);
			ResultSet albumResult = album.executeQuery();
			if (!albumResult.next()) {
				return new ArrayList<>();
			}

			List<String> paths = new ArrayList<>();
			String albumPath = albumResult.getString(1);
			if (albumPath != null) {
				paths.add(albumPath);
			}
			PreparedStatement photos = con.prepareStatement(
					"select picture_loc from photos where a_Id=?");
			photos.setInt(1, albumId);
			ResultSet photoResults = photos.executeQuery();
			while (photoResults.next()) {
				String photoPath = photoResults.getString(1);
				if (photoPath != null) {
					paths.add(photoPath);
				}
			}
			return paths;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public int deleteOwnedAlbum(int albumId, int memberId) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement owner = con.prepareStatement(
					"select upload_pic from album where a_Id=? and uplodr_Id=?");
			owner.setInt(1, albumId);
			owner.setInt(2, memberId);
			ResultSet result = owner.executeQuery();
			if (!result.next()) {
				return 0;
			}

			PreparedStatement photos = con.prepareStatement("delete from photos where a_Id=?");
			photos.setInt(1, albumId);
			photos.executeUpdate();
			PreparedStatement album = con.prepareStatement(
					"delete from album where a_Id=? and uplodr_Id=?");
			album.setInt(1, albumId);
			album.setInt(2, memberId);
			return album.executeUpdate();
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public List<DeleteAlbumBEAN> deleteAlbum(DeleteAlbumBEAN bean)
			throws ClassNotFoundException, SQLException /*
														 * Method to display List of all available users data in
														 * database name Tempuserdata
														 */
	{

		Connection con = null;

		try {

			con = ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement("select picture_loc from photos where a_id=?");
			ps.setInt(1, bean.getA_id());
			ResultSet rs = ps.executeQuery();
			List<DeleteAlbumBEAN> array = new ArrayList<DeleteAlbumBEAN>();
			DeleteAlbumBEAN ub;
			if (rs.next()) {
				do {
					ub = new DeleteAlbumBEAN();
					String path = rs.getString(1);
					ub.setPic_path(path);
					array.add(ub);
				} while (rs.next());

				return array;
			} else {
				return new ArrayList<>();
			}

		}

		finally {

			ConnectionDAO.closeConnection(con);
		}

	}

	public void deletePhotoPath(DeleteAlbumBEAN bean) {
		Connection con = null;

		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement("Delete from photos where a_id=?;");
			ps.setInt(1, bean.getA_id());
			ps.executeUpdate();
		} catch (Exception e) {
			System.out.println(e);
		} finally {

			ConnectionDAO.closeConnection(con);
		}

	}

	public String selectAlbumpic(DeleteAlbumBEAN bean) {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement("Select upload_pic from album where a_id=?");
			ps.setInt(1, bean.getA_id());
			ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				String Album_picpath = rs.getString(1);
				return Album_picpath;
			}

		} catch (Exception e) {
			System.out.println(e);
		} finally {
			ConnectionDAO.closeConnection(con);
		}
		return null;

	}

	public void deleteAlbumPic(DeleteAlbumBEAN bean) {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement("Delete from Album where a_id=?");
			ps.setInt(1, bean.getA_id());
			ps.executeUpdate();

		} catch (Exception e) {
			System.out.println(e);
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

}
