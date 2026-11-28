package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.beans.EventCreateBEAN;
import com.alumni.admin.beans.EventDisplayBEAN;
import com.alumni.admin.beans.NewsBEAN;
import com.alumni.admin.bo.EventBO;
import com.alumni.admin.bo.NewsBO;
import com.alumni.service.EventMediaStorage;
import com.alumni.service.EventMediaStorage.StoredEventMedia;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
public class AdminNewsEventController {
    private static final Logger logger = LoggerFactory.getLogger(AdminNewsEventController.class);

    private final NewsBO newsBO;
    private final EventBO eventBO;
    private final EventMediaStorage eventMediaStorage;

    public AdminNewsEventController(NewsBO newsBO, EventBO eventBO, EventMediaStorage eventMediaStorage) {
        this.newsBO = newsBO;
        this.eventBO = eventBO;
        this.eventMediaStorage = eventMediaStorage;
    }

    @RequestMapping(path = {"/admin/news", "/NewsDisplaySERVLET"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public String news(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                       Model model,
                       HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            model.addAttribute("news", newsBO.news());
            return "admin-news";
        } catch (SQLException exception) {
            logger.error("News archive could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "News archive is temporarily unavailable.", exception);
        }
    }

    @GetMapping({"/admin/news/new", "/NewsCreateSERVLET"})
    public String newsForm(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                           HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        return "admin-news-form";
    }

    @PostMapping({"/admin/news", "/NewsCreateSERVLET"})
    public String createNews(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                             @RequestParam(required = false) String title,
                             @RequestParam(required = false) String description,
                             @RequestParam(name = "discription", required = false) String legacyDescription,
                             @RequestParam(required = false) Integer status,
                             HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        String newsDescription = description != null ? description : legacyDescription;
        if (title == null || title.isBlank() || title.trim().length() > 50
                || newsDescription == null || newsDescription.isBlank() || newsDescription.trim().length() > 200
                || status == null || (status != 0 && status != 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "News details are invalid.");
        }
        NewsBEAN news = new NewsBEAN();
        news.setTitle(title.trim());
        news.setDescription(newsDescription.trim());
        news.setHideStatus(status);
        try {
            NewsBEAN created = newsBO.createNews(news);
            if (created == null || !Boolean.TRUE.equals(created.getSuccess())) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "News could not be created.");
            }
        } catch (SQLException exception) {
            logger.error("News could not be created", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "News could not be created.", exception);
        }
        return "redirect:/admin/news?notice=created";
    }

    @PostMapping({"/admin/news/{newsId}/delete"})
    public String deleteNews(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                             @PathVariable int newsId,
                             HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        requireId(newsId, "News ID");
        try {
            newsBO.deleteNews(newsId);
        } catch (SQLException exception) {
            logger.error("News item {} could not be deleted", newsId, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "News could not be deleted.", exception);
        }
        return "redirect:/admin/news?notice=deleted";
    }

    @PostMapping("/admin/news/{newsId}/visibility")
    public String updateNewsVisibility(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable int newsId,
            @RequestParam(required = false) Integer status,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        requireId(newsId, "News ID");
        if (status == null || (status != 0 && status != 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "News visibility is invalid.");
        }
        try {
            newsBO.setNewsVisibility(newsId, status);
        } catch (SQLException exception) {
            logger.error("News item {} visibility could not be updated", newsId, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "News visibility could not be updated.", exception);
        }
        return "redirect:/admin/news?notice=updated";
    }

    @RequestMapping(path = {"/admin/events", "/EventDisplaySERVLET"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public String events(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                         Model model,
                         HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<EventDisplayBEAN> events = eventBO.EventDisplay();
            model.addAttribute("events", events == null ? List.of() : events);
            return "admin-events";
        } catch (SQLException exception) {
            logger.error("Event archive could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Event archive is temporarily unavailable.", exception);
        }
    }

    @GetMapping({"/admin/events/new", "/EventCreateSERVLET"})
    public String eventForm(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        return "admin-event-form";
    }

    @PostMapping({"/admin/events", "/EventCreateSERVLET"})
    public String createEvent(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                              @RequestParam(required = false) String title,
                              @RequestParam(name = "organizedDate", required = false) String organizedDate,
                              @RequestParam(name = "OrgDate", required = false) String legacyOrganizedDate,
                              @RequestParam(required = false) String description,
                              @RequestParam(name = "image", required = false) MultipartFile image,
                              @RequestParam(name = "imagefile", required = false) MultipartFile legacyImage,
                              HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        String dateText = organizedDate != null ? organizedDate : legacyOrganizedDate;
        MultipartFile poster = image != null ? image : legacyImage;
        if (title == null || title.isBlank() || title.trim().length() > 50
                || description == null || description.isBlank() || description.trim().length() > 500
                || dateText == null || dateText.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event details are invalid.");
        }
        final Date eventDate;
        try {
            eventDate = Date.from(LocalDate.parse(dateText).atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event date is invalid.", exception);
        }
        final StoredEventMedia stored;
        try {
            stored = eventMediaStorage.store(poster);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IOException exception) {
            logger.error("Event poster could not be stored", exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Event poster could not be stored.", exception);
        }

        EventCreateBEAN event = new EventCreateBEAN();
        event.setTitle(title.trim());
        event.setDescription(description.trim());
        event.setOrgdate(eventDate);
        event.setEvent_pic(stored.publicPath());
        try {
            eventBO.CreateEvent(event);
        } catch (SQLException exception) {
            deleteStoredMedia(stored);
            logger.error("Event could not be created", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Event could not be created.", exception);
        }
        return "redirect:/admin/events?notice=created";
    }

    @PostMapping({"/admin/events/{eventId}/delete", "/EventDeleteSERVLET"})
    public String deleteEvent(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                              @PathVariable(name = "eventId", required = false) Integer pathEventId,
                              @RequestParam(name = "eventId", required = false) Integer eventId,
                              @RequestParam(name = "param", required = false) Integer legacyEventId,
                              HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        int id = pathEventId != null ? pathEventId : (eventId != null ? eventId : value(legacyEventId));
        requireId(id, "Event ID");
        EventCreateBEAN event = new EventCreateBEAN();
        event.setE_id(id);
        try {
            String picture = eventBO.eventPicture(id);
            eventBO.DeleteEvent(event);
            try {
                eventMediaStorage.deleteByPublicPath(picture);
            } catch (IOException exception) {
                logger.error("Poster for deleted event {} could not be removed", id, exception);
            }
        } catch (SQLException exception) {
            logger.error("Event {} could not be deleted", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Event could not be deleted.", exception);
        }
        return "redirect:/admin/events?notice=deleted";
    }

    @PostMapping({"/admin/events/{eventId}/visibility", "/EventVisibilitySERVLET"})
    public String updateEventVisibility(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable(name = "eventId", required = false) Integer pathEventId,
            @RequestParam(name = "eventId", required = false) Integer eventId,
            @RequestParam(name = "hidden", required = false) Integer legacyEventId,
            @RequestParam(name = "visible", required = false) Integer visible,
            @RequestParam(name = "option", required = false) Integer legacyVisibility,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        int id = pathEventId != null ? pathEventId : (eventId != null ? eventId : value(legacyEventId));
        Integer setting = visible;
        if (setting == null && legacyVisibility != null) {
            setting = switch (legacyVisibility) {
                case 1 -> 1;
                case 2 -> 0;
                default -> null;
            };
        }
        requireId(id, "Event ID");
        if (setting == null || (setting != 0 && setting != 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event visibility is invalid.");
        }
        try {
            if (setting == 1) {
                eventBO.eventvisibilltyON(id);
            } else {
                eventBO.eventvisibilltyOFF(id);
            }
        } catch (SQLException exception) {
            logger.error("Event {} visibility could not be updated", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Event visibility could not be updated.", exception);
        }
        return "redirect:/admin/events?notice=updated";
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    private void requireId(int id, String label) {
        if (id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " is required.");
        }
    }

    private void requireAdmin(AdminLoginBEAN admin) {
        if (admin == null || !admin.isLoggedin()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Administrator authentication is required.");
        }
    }

    private void setNoCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }

    private void deleteStoredMedia(StoredEventMedia media) {
        try {
            eventMediaStorage.delete(media);
        } catch (IOException exception) {
            logger.error("Unreferenced event poster could not be removed: {}", media.file(), exception);
        }
    }
}
