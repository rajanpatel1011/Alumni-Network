package com.alumni.admin.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import com.alumni.beans.BranchDrpBEAN;
import java.sql.SQLException;

import com.alumni.dao.ConnectionDAO;

public class BranchDAO {

	public List<BranchDrpBEAN> listBranches() throws SQLException {
		Connection con=null;
		try {
			con=ConnectionDAO.getConnection();
			PreparedStatement ps=con.prepareStatement(
					"select b_Id,Branch_Name from branch order by Branch_Name");
			ResultSet rs=ps.executeQuery();
			List<BranchDrpBEAN> branches=new ArrayList<>();
			while (rs.next()) {
				BranchDrpBEAN branch=new BranchDrpBEAN();
				branch.setBranchId(rs.getInt(1));
				branch.setBranch(rs.getString(2));
				branches.add(branch);
			}
			return branches;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}

	public int addBranch(String branch) throws SQLException {
		// TODO Auto-generated method stub
		Connection con=null;
		//SimpleDateFormat sdf = new SimpleDateFormat("yyyy-mm-dd hh:mm:ss");
		
		try
		{		
			con=ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement("insert into branch(Branch_Name) values(?)");
			ps.setString(1,branch);
			
			if(ps.executeUpdate()==1){
				return 1;
			}else{
				return 0;
			 }
		}finally 
		{
			ConnectionDAO.closeConnection(con);
		}

	}
	
	public int checkAddedBranch(String branch) throws SQLException {
		Connection con=null;
		try {
			con=ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement(
					"SELECT count(Branch_Name) FROM branch where Branch_Name=?");
			ps.setString(1,branch);
			ResultSet rs = ps.executeQuery();
			return rs.next() ? rs.getInt(1) : 0;
		} finally {
			ConnectionDAO.closeConnection(con);
		}
	}
	
	public void deleteBranch(int branch) throws SQLException {
		// TODO Auto-generated method stub
		Connection con=null;
		//SimpleDateFormat sdf = new SimpleDateFormat("yyyy-mm-dd hh:mm:ss");
		
		try
		{		
			con=ConnectionDAO.getConnection();
			PreparedStatement ps = con.prepareStatement("delete from branch where b_Id=?;");
			ps.setInt(1,branch); 
			ps.executeUpdate();
			
		}finally 
		{
			ConnectionDAO.closeConnection(con);
		}
	}

}
