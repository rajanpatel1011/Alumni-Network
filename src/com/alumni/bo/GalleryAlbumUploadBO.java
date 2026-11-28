package com.alumni.bo;

import java.sql.SQLException;
import java.util.List;
import com.alumni.beans.GalleryAlbumUploadBEAN;
import com.alumni.dao.GalleryAlbumUploadDAO;
import org.springframework.stereotype.Service;
import java.io.IOException;

@Service
public class GalleryAlbumUploadBO {
	public Integer getOwnerId(int albumId) throws SQLException {
		return new GalleryAlbumUploadDAO().getOwnerId(albumId);
	}

	public void uploadAlbum(GalleryAlbumUploadBEAN bean) {
		throw new UnsupportedOperationException("Use SQLException-aware uploadAlbum method.");
	}

	public int uploadAlbum(GalleryAlbumUploadBEAN bean, int memberId) throws SQLException {
		bean.setM_id(memberId);
		return new GalleryAlbumUploadDAO().uploadAlbum(bean);
	}

	public List<GalleryAlbumUploadBEAN> view(int p_id, int b_id) throws ClassNotFoundException, SQLException
	/*
	 * Method to display List of all available users data in database name
	 * Tempuserdata
	 */
	{
		GalleryAlbumUploadDAO DAO = new GalleryAlbumUploadDAO();
		List<GalleryAlbumUploadBEAN> view = DAO.view(p_id, b_id);
		return view;

	}

}
