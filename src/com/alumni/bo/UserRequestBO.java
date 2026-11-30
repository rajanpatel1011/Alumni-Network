package com.alumni.bo;

import java.sql.SQLException;
import java.util.List;

import com.alumni.beans.UserRequestBean;
import com.alumni.dao.UsersRequestDAO;

import java.util.Random;
import java.security.SecureRandom;
import org.springframework.stereotype.Service;

@Service
public class UserRequestBO {

	/**
	 * @param k
	 * @param j
	 * @param i
	 * @param args
	 * @throws SQLException
	 * @throws ClassNotFoundException
	 */
	public List<UserRequestBean> users(int i, int j, int k) throws ClassNotFoundException, SQLException {

		UsersRequestDAO userRequestDAO = new UsersRequestDAO();
		List<UserRequestBean> userRequestBean = userRequestDAO.users(i, j, k);
		return userRequestBean;
	}

	public UserRequestBean usersInfo(int Tempid) {
		UsersRequestDAO DAO = new UsersRequestDAO();
		UserRequestBean ub = DAO.usersInfo(Tempid);
		return ub;
	}

	public UserRequestBean RandomPassword(char[] characterSet, int length, UserRequestBean bean) {
		Random random = new SecureRandom();
		char[] result = new char[length];
		for (int i = 0; i < result.length; i++) {
			// picks a random index out of character set > random character
			int randomCharIndex = random.nextInt(characterSet.length);
			result[i] = characterSet[randomCharIndex];
		}
		bean.setPassword(new String(result));
		return bean;
	}

	public void AcceptedUsers(UserRequestBean bean) {

		UsersRequestDAO user = new UsersRequestDAO();
		user.AcceptedUser(bean);

	}

	public void RejectedUsers(UserRequestBean bean) {
		UsersRequestDAO user = new UsersRequestDAO();
		user.RejectedUsers(bean);

	}

	public void DelUsers(UserRequestBean bean) {
		UsersRequestDAO user = new UsersRequestDAO();
		user.DelUsers(bean);

	}

}
