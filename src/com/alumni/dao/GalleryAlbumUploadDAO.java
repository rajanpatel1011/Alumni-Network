package com.alumni.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.alumni.beans.GalleryAlbumUploadBEAN;
import com.alumni.beans.ModeratorRequestBean;

import java.sql.Date;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class GalleryAlbumUploadDAO {

	public Integer getOwnerId(int albumId) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement statement = con.prepareStatement(
					"select uplodr_Id from album where a_Id=?");
			statement.setInt(1, albumId);
			ResultSet result = statement.executeQuery();
			return result.next() ? result.getInt(1) : null;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public int uploadAlbum(GalleryAlbumUploadBEAN bean) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement st = con.prepareStatement(
					"insert into album(uplodr_Id,perm_Id,date_time,caption,upload_pic,"
					+ "albm_name,creator_Id,albm_pic,details,creation_dttime,taken_dttime,delete_flag)"
					+ " values(?,?,?,?,?,?,?,?,?,now(),now(),?)");
			st.setInt(1, bean.getM_id());
			st.setInt(2, bean.getPermission());
			st.setDate(3, new java.sql.Date(bean.getDate_time().getTime()));
			st.setString(4, bean.getCaption());
			st.setString(5, bean.getUpload_pic());
			st.setString(6, bean.getAlbum_name());
			st.setInt(7, bean.getM_id());
			st.setString(8, bean.getUpload_pic());
			st.setString(9, bean.getDetails());
			st.setString(10, "0");
			return st.executeUpdate();
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public List<GalleryAlbumUploadBEAN> view(int p_id, int b_id)
			throws ClassNotFoundException, SQLException /*
														 * Method to display List of all available users data in
														 * database name Temp user data
														 */
	{

		Connection con = null;

		try {

			con = ConnectionDAO.getConnection();
			String s = "SELECT a.a_Id,a.uplodr_Id,a.perm_Id,a.date_time,a.caption,a.upload_pic,"
						+ "a.albm_name,a.details,a.creation_dttime,a.delete_flag,"
						+ "m.f_name,m.l_name,p.perm_Name "
						+ "FROM album a "
						+ "JOIN members m ON a.uplodr_Id=m.m_Id "
						+ "JOIN permision p ON a.perm_Id=p.perm_Id "
						+ "WHERE (a.delete_flag='0' or a.delete_flag is null) "
						+ "AND (a.perm_Id=1 or (a.perm_Id=2 and m.p_Id=? and m.b_Id=?)"
						+ " or (a.perm_Id=3 and m.p_Id=?) or (a.perm_Id=4 and m.b_Id=?))";
			PreparedStatement ps1 = con.prepareStatement(s);
			ps1.setInt(1, p_id);
			ps1.setInt(2, b_id);
			ps1.setInt(3, p_id);
			ps1.setInt(4, b_id);
			ResultSet rs = ps1.executeQuery();
			List<GalleryAlbumUploadBEAN> array = new ArrayList<GalleryAlbumUploadBEAN>();
			GalleryAlbumUploadBEAN ub;
			if (rs.next()) {
				do {
					ub = new GalleryAlbumUploadBEAN();
					int a_id = rs.getInt(1);
					int u_id = rs.getInt(2);
					int permission = rs.getInt(3);
					Date DateandTime = rs.getDate(4);
					String caption = rs.getString(5);
					String uploadpic = rs.getString(6);
					String AlbumName = rs.getString(7);
					String details = rs.getString(8);
					Date CreationDate = rs.getDate(9);
					int delflag = 0;
					String deleteFlag = rs.getString(10);
					if (deleteFlag != null) {
						try {
							delflag = Integer.parseInt(deleteFlag);
						} catch (NumberFormatException ignored) {
							delflag = 0;
						}
					}
					String f_name = rs.getString(11);
					String l_name = rs.getString(12);
					String permission_name = rs.getString(13);
					int m_id = u_id;
					ub.setA_id(a_id);
					ub.setM_id(u_id);
					ub.setPermission(permission);
					ub.setDate_time(DateandTime);
					ub.setCaption(caption);
					ub.setUpload_pic(uploadpic);
					ub.setAlbum_name(AlbumName);
					ub.setDetails(details);
					ub.setAlbumCreatedTime(CreationDate);
					ub.setDeleteFlag(delflag);
					ub.setF_name(f_name);
					ub.setL_name(l_name);
					ub.setPermissionName(permission_name);
					ub.setM_id(m_id);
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

}
