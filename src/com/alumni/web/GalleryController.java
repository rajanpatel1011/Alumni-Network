package com.alumni.web;

import com.alumni.beans.GalleryAlbumUploadBEAN;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.PhotoUploadBean;
import com.alumni.bo.DeleteAlbumBO;
import com.alumni.bo.DeletePicBO;
import com.alumni.bo.GalleryAlbumUploadBO;
import com.alumni.bo.PhotoUploadBO;
import com.alumni.service.GalleryMediaStorage;
import com.alumni.service.GalleryMediaStorage.StoredGalleryMedia;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;

@Controller
public class GalleryController {
    private static final Logger logger = LoggerFactory.getLogger(GalleryController.class);

    private final GalleryAlbumUploadBO albumBO;
    private final PhotoUploadBO photoBO;
    private final DeleteAlbumBO deleteAlbumBO;
    private final DeletePicBO deletePicBO;
    private final GalleryMediaStorage mediaStorage;

    public GalleryController(GalleryAlbumUploadBO albumBO,
                             PhotoUploadBO photoBO,
                             DeleteAlbumBO deleteAlbumBO,
                             DeletePicBO deletePicBO,
                             GalleryMediaStorage mediaStorage) {
        this.albumBO = albumBO;
        this.photoBO = photoBO;
        this.deleteAlbumBO = deleteAlbumBO;
        this.deletePicBO = deletePicBO;
        this.mediaStorage = mediaStorage;
    }

    @GetMapping({"/gallery", "/Gallery.jsp", "/GalleryAlbumDisplaySERVLET"})
    public String gallery(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                          Model model,
                          HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        try {
            List<GalleryAlbumUploadBEAN> albums =
                    albumBO.view(user.getP_id(), user.getB_id());
            model.addAttribute("albums", albums == null ? List.of() : albums);
            model.addAttribute("currentMemberId", user.getM_id());
            return "gallery";
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Gallery could not be loaded for member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The gallery is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/gallery/albums", "/GalleryAlbumUploadSERVLET"})
    public String createAlbum(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @RequestParam(required = false) String albumName,
                              @RequestParam(name = "album_name", required = false) String legacyAlbumName,
                              @RequestParam(required = false) Integer permission,
                              @RequestParam(name = "select", required = false) Integer legacyPermission,
                              @RequestParam(required = false) String caption,
                              @RequestParam(required = false) String details,
                              @RequestParam(required = false) String takenDate,
                              @RequestParam(name = "date", required = false) String legacyTakenDate,
                              @RequestParam(name = "image", required = false) MultipartFile upload,
                              @RequestParam(name = "imageFile", required = false) MultipartFile legacyUpload,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        String name = first(albumName, legacyAlbumName);
        Integer perm = permission != null ? permission : legacyPermission;
        String dateText = first(takenDate, legacyTakenDate);
        MultipartFile image = upload != null ? upload : legacyUpload;
        if (name == null || name.isBlank() || name.length() > 45
                || perm == null || perm < 1 || perm > 4
                || caption == null || caption.isBlank() || caption.length() > 200
                || dateText == null || dateText.isBlank()
                || (details != null && details.length() > 45)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Album details are invalid.");
        }

        final StoredGalleryMedia stored;
        try {
            stored = mediaStorage.store(user.getM_id(), image);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IOException exception) {
            logger.error("Album image could not be stored for member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Album image could not be stored.", exception);
        }

        try {
            GalleryAlbumUploadBEAN album = new GalleryAlbumUploadBEAN();
            album.setAlbum_name(name.trim());
            album.setPermission(perm);
            album.setCaption(caption.trim());
            album.setDetails(details == null ? "" : details.trim());
            album.setUpload_pic(stored.publicPath());
            album.setDate_time(Date.from(LocalDate.parse(dateText).atStartOfDay(ZoneId.systemDefault()).toInstant()));
            if (albumBO.uploadAlbum(album, user.getM_id()) == 0) {
                mediaStorage.delete(stored);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "The album could not be created.");
            }
        } catch (DateTimeParseException exception) {
            deleteStoredMedia(stored, user.getM_id());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Album date is invalid.", exception);
        } catch (SQLException exception) {
            deleteStoredMedia(stored, user.getM_id());
            logger.error("Album could not be created for member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The album could not be created.", exception);
        } catch (IOException exception) {
            logger.error("Orphaned album image could not be removed for member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Album creation could not be completed.", exception);
        }
        return "redirect:/gallery";
    }

    @GetMapping({"/gallery/albums/{albumId}", "/PhotoDisplaySERVLET", "/ImageViewer.jsp"})
    public String album(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                        @RequestParam(name = "albumId", required = false) Integer pathAlbumId,
                        @RequestParam(name = "param", required = false) Integer legacyAlbumId,
                        @RequestParam(name = "A_id", required = false) Integer legacyImageViewerAlbumId,
                        @RequestParam(name = "a_id", required = false) Integer alternateImageViewerAlbumId,
                        @org.springframework.web.bind.annotation.PathVariable(required = false) Integer albumId,
                        Model model,
                        HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        Integer id = albumId != null ? albumId
                : (pathAlbumId != null ? pathAlbumId
                : (legacyAlbumId != null ? legacyAlbumId
                : (legacyImageViewerAlbumId != null ? legacyImageViewerAlbumId : alternateImageViewerAlbumId)));
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Album ID is required.");
        }
        setNoCache(response);
        try {
            List<PhotoUploadBean> photos =
                    photoBO.view(user.getP_id(), user.getB_id(), id);
            Integer albumOwnerId = albumBO.getOwnerId(id);
            model.addAttribute("albumId", id);
            model.addAttribute("photos", photos == null ? List.of() : photos);
            model.addAttribute("currentMemberId", user.getM_id());
            model.addAttribute("albumOwnerId", albumOwnerId);
            return "gallery-album";
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Album {} could not be loaded for member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The album is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/gallery/albums/{albumId}/photos", "/PhotosUplodSERVELET"})
    public String uploadPhoto(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @org.springframework.web.bind.annotation.PathVariable(required = false) Integer albumId,
                              @RequestParam(name = "albumId", required = false) Integer requestAlbumId,
                              @RequestParam(name = "Album_id", required = false) Integer legacyAlbumId,
                              @RequestParam(required = false) String title,
                              @RequestParam(name = "aalbum_name", required = false) String legacyTitle,
                              @RequestParam(required = false) Integer permission,
                              @RequestParam(name = "privacy", required = false) Integer legacyPermission,
                              @RequestParam(required = false) String caption,
                              @RequestParam(name = "takenDate", required = false) String takenDate,
                              @RequestParam(name = "Date", required = false) String legacyTakenDate,
                              @RequestParam(name = "image", required = false) MultipartFile upload,
                              @RequestParam(name = "images", required = false) MultipartFile legacyUpload,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        Integer id = albumId != null ? albumId : (requestAlbumId != null ? requestAlbumId : legacyAlbumId);
        String photoTitle = first(title, legacyTitle);
        Integer perm = permission != null ? permission : legacyPermission;
        String dateText = first(takenDate, legacyTakenDate);
        MultipartFile image = upload != null ? upload : legacyUpload;
        if (id == null || id <= 0 || photoTitle == null || photoTitle.isBlank()
                || photoTitle.length() > 45 || perm == null || perm < 1 || perm > 4
                || caption == null || caption.isBlank() || caption.length() > 45
                || dateText == null || dateText.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Photo details are invalid.");
        }

        final StoredGalleryMedia stored;
        try {
            stored = mediaStorage.store(user.getM_id(), image);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Photo could not be stored.", exception);
        }

        try {
            PhotoUploadBean photo = new PhotoUploadBean();
            photo.setA_id(id);
            photo.setTitle(photoTitle.trim());
            photo.setCaption(caption.trim());
            photo.setPrivacy(perm);
            photo.setM_id(user.getM_id());
            photo.setImagepath(stored.publicPath());
            photo.setTakendate(Date.from(LocalDate.parse(dateText).atStartOfDay(ZoneId.systemDefault()).toInstant()));
            if (photoBO.PhotoUpload(photo) == 0) {
                deleteStoredMedia(stored, user.getM_id());
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Album was not found or is not owned by this member.");
            }
        } catch (DateTimeParseException exception) {
            deleteStoredMedia(stored, user.getM_id());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Photo date is invalid.", exception);
        } catch (SQLException exception) {
            deleteStoredMedia(stored, user.getM_id());
            logger.error("Photo could not be uploaded to album {} by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Photo could not be uploaded.", exception);
        }
        return "redirect:/gallery/albums/" + id;
    }

    @PostMapping({"/gallery/albums/{albumId}/delete", "/DeleteAlbumSERVLET"})
    public String deleteAlbum(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @org.springframework.web.bind.annotation.PathVariable(required = false) Integer albumId,
                              @RequestParam(name = "albumId", required = false) Integer requestAlbumId,
                              @RequestParam(name = "value", required = false) Integer legacyAlbumId,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        Integer id = albumId != null ? albumId : (requestAlbumId != null ? requestAlbumId : legacyAlbumId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Album ID is required.");
        }
        try {
            List<String> mediaPaths = deleteAlbumBO.ownedAlbumMediaPaths(id, user.getM_id());
            if (deleteAlbumBO.deleteOwnedAlbum(id, user.getM_id()) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Album was not found or is not owned by this member.");
            }
            deleteGalleryMedia(mediaPaths, user.getM_id());
        } catch (SQLException exception) {
            logger.error("Album {} could not be deleted by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Album could not be deleted.", exception);
        }
        return "redirect:/gallery";
    }

    @PostMapping({"/gallery/photos/{photoId}/delete", "/DeletePicServlet"})
    public String deletePhoto(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @org.springframework.web.bind.annotation.PathVariable(required = false) Integer photoId,
                              @RequestParam(name = "photoId", required = false) Integer requestPhotoId,
                              @RequestParam(name = "value", required = false) Integer legacyPhotoId,
                              @RequestParam(name = "albumId", required = false) Integer albumId,
                              @RequestParam(name = "a_id", required = false) Integer legacyAlbumId,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        Integer id = photoId != null ? photoId : (requestPhotoId != null ? requestPhotoId : legacyPhotoId);
        Integer targetAlbumId = albumId != null ? albumId : legacyAlbumId;
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Photo ID is required.");
        }
        try {
            String mediaPath = deletePicBO.ownedPhotoPath(id, user.getM_id());
            if (deletePicBO.deleteOwnedPhoto(id, user.getM_id()) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Photo was not found or is not owned by this member.");
            }
            deleteGalleryMedia(mediaPath == null ? List.of() : List.of(mediaPath), user.getM_id());
        } catch (SQLException exception) {
            logger.error("Photo {} could not be deleted by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Photo could not be deleted.", exception);
        }
        return targetAlbumId == null ? "redirect:/gallery"
                : "redirect:/gallery/albums/" + targetAlbumId;
    }

    private void deleteGalleryMedia(List<String> mediaPaths, int memberId) {
        for (String mediaPath : mediaPaths) {
            try {
                mediaStorage.deleteIfManaged(mediaPath);
            } catch (IOException exception) {
                logger.error("Gallery media could not be removed for member {}", memberId, exception);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Gallery record was deleted, but its managed media could not be removed.", exception);
            }
        }
    }

    private String first(String first, String second) {
        return first != null ? first : second;
    }

    private void deleteStoredMedia(StoredGalleryMedia stored, int memberId) {
        try {
            mediaStorage.delete(stored);
        } catch (IOException exception) {
            logger.error("Orphaned gallery media could not be removed for member {}", memberId, exception);
        }
    }

    private void setNoCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }
}
