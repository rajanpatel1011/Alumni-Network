package com.alumni.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import com.alumni.beans.PhotoUploadBean;

public class PhotoUploadDAO {

	public int uploadAlbum(PhotoUploadBean bean) throws SQLException {
		Connection con = null;
		try {
			con = ConnectionDAO.getConnection();
			PreparedStatement owner = con.prepareStatement(
					"select 1 from album where a_Id=? and uplodr_Id=?");
			owner.setInt(1, bean.getA_id());
			owner.setInt(2, bean.getM_id());
			if (!owner.executeQuery().next()) {
				return 0;
			}
			PreparedStatement st = con.prepareStatement(
					"insert into photos(a_Id,ph_title,picture_loc,creator_Id,catption,"
					+ "perm_Id,creation_dttime,taken_dttime)"
					+ " values(?,?,?,?,?,?,now(),?)");
			st.setInt(1, bean.getA_id());
			st.setString(2, bean.getTitle());
			st.setString(3, bean.getImagepath());
			st.setInt(4, bean.getM_id());
			st.setString(5, bean.getCaption());
			st.setInt(6, bean.getPrivacy());
			st.setDate(7, new java.sql.Date(bean.getTakendate().getTime()));
			return st.executeUpdate();
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public List<PhotoUploadBean> view(int p_id, int b_id, int a_id)
			throws ClassNotFoundException, SQLException /*
														 * Method to display List of all available users data in
														 * database name Temp user data
														 */
	{

		Connection con = null;

		try {

			con = ConnectionDAO.getConnection();
			String s = "select p.ph_Id,p.a_Id,p.ph_title,p.picture_loc,p.creator_Id,p.catption,"
					+ "p.perm_Id,p.creation_dttime,p.taken_dttime,m.f_name,m.l_name,perm.perm_Name "
					+ "from photos p "
					+ "join members m on p.creator_Id=m.m_Id "
					+ "join permision perm on p.perm_Id=perm.perm_Id "
					+ "join album a on p.a_Id=a.a_Id "
					+ "where p.a_Id=? "
					+ "and (p.perm_Id=1 or (p.perm_Id=2 and m.p_Id=? and m.b_Id=?) "
					+ "or (p.perm_Id=3 and m.p_Id=?) or (p.perm_Id=4 and m.b_Id=?))";
			PreparedStatement ps1 = con.prepareStatement(s);
			ps1.setInt(1, a_id);
			ps1.setInt(2, p_id);
			ps1.setInt(3, b_id);
			ps1.setInt(4, p_id);
			ps1.setInt(5, b_id);
			ResultSet rs = ps1.executeQuery();
			List<PhotoUploadBean> array = new ArrayList<PhotoUploadBean>();
			PhotoUploadBean ub;
			if (rs.next()) {
				do {
					ub = new PhotoUploadBean();
					int ph_id = rs.getInt(1);
					int a_id1 = rs.getInt(2);
					String pic_title = rs.getString(3);
					String pic_loc = rs.getString(4);
					int m_id = rs.getInt(5);
					String caption = rs.getString(6);
					int P_id = rs.getInt(7);
					Date date = rs.getDate(9);
					String f_name = rs.getString(10);
					String l_name = rs.getString(11);
					String pername = rs.getString(12);

					ub.setA_id(a_id1);
					ub.setM_id(m_id);
					ub.setPrivacy(P_id);
					ub.setTakendate(date);
					ub.setCaption(caption);
					ub.setImagepath(pic_loc);

					ub.setF_name(f_name);
					ub.setL_name(l_name);
					ub.setPerm_name(pername);
					ub.setPhoto_id(ph_id);
					ub.setTitle(pic_title);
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
