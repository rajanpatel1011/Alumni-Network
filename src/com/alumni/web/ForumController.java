package com.alumni.web;

import com.alumni.beans.ForumBean;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.PermisionDrpBEAN;
import com.alumni.bo.CommentBO;
import com.alumni.bo.ForumBO;
import com.alumni.bo.PermisionDrpBO;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import java.sql.SQLException;
import java.text.ParseException;
import java.util.List;

@Controller
public class ForumController {
    private static final Logger logger = LoggerFactory.getLogger(ForumController.class);

    private final ForumBO forumBO;
    private final CommentBO commentBO;
    private final PermisionDrpBO permissionBO;

    public ForumController(ForumBO forumBO, CommentBO commentBO, PermisionDrpBO permissionBO) {
        this.forumBO = forumBO;
        this.commentBO = commentBO;
        this.permissionBO = permissionBO;
    }

    @GetMapping({"/forum", "/ForumSERVLET", "/forum.jsp"})
    public String listForums(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                             Model model,
                             HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        try {
            List<ForumBean> forums = forumBO.forum(user.getB_id(), user.getP_id(), user.getM_id());
            List<PermisionDrpBEAN> permissions = permissionBO.perm();
            model.addAttribute("forums", forums == null ? List.of() : forums);
            model.addAttribute("permissions", permissions == null ? List.of() : permissions);
            model.addAttribute("currentMemberId", user.getM_id());
            model.addAttribute("openForumId", null);
            return "forum";
        } catch (ClassNotFoundException | SQLException | ParseException exception) {
            logger.error("Forum list could not be loaded for member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The forum is temporarily unavailable.", exception);
        }
    }

    @PostMapping(value = "/PermisionDrpSERVLET", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> legacyPermissionOptions(
            @SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("");
        }
        try {
            String options = permissionBO.perm().stream()
                    .map(permission -> "<option value=\"" + permission.getPerm_Id() + "\">"
                            + HtmlUtils.htmlEscape(permission.getPerm_Name().toUpperCase()) + "</option>")
                    .reduce("", String::concat);
            return ResponseEntity.ok(options);
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Forum permission options could not be loaded for member {}", user.getM_id(), exception);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Forum permissions are temporarily unavailable.");
        }
    }

    @PostMapping({"/forum/create", "/ForumCreateSERVLET"})
    public String createForum(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @RequestParam(name = "f1", required = false) String subject,
                              @RequestParam(name = "f2", required = false) String description,
                              @RequestParam(name = "f3", required = false) Integer permissionId,
                              @RequestParam(name = "subject", required = false) String alternateSubject,
                              @RequestParam(name = "description", required = false) String alternateDescription,
                              @RequestParam(name = "permissionId", required = false) Integer alternatePermissionId,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        subject = first(subject, alternateSubject);
        description = first(description, alternateDescription);
        permissionId = permissionId != null ? permissionId : alternatePermissionId;
        if (subject == null || subject.isBlank() || subject.length() > 50
                || description == null || description.isBlank() || description.length() > 100
                || permissionId == null || permissionId < 1 || permissionId > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forum details are invalid.");
        }

        ForumBean forum = new ForumBean();
        forum.setP_sub(subject.trim());
        forum.setDesription(description.trim());
        forum.setPerm_id(permissionId);
        forum.setCreator_id(user.getM_id());
        try {
            forumBO.createForum(forum);
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Forum could not be created by member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The forum post could not be created.", exception);
        }
        return "redirect:/forum";
    }

    @PostMapping({"/forum/delete", "/ForumDeleteSERVLET"})
    public String deleteForum(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @RequestParam(name = "f_id", required = false) Integer forumId,
                              @RequestParam(name = "forumId", required = false) Integer alternateForumId,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        Integer id = forumId != null ? forumId : alternateForumId;
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forum ID is required.");
        }
        try {
            if (forumBO.forumDelete(id, user.getM_id()) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Forum post was not found for this member.");
            }
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Forum {} could not be deleted by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The forum post could not be deleted.", exception);
        }
        return "redirect:/forum";
    }

    @PostMapping({"/forum/favorite", "/FavForumSERVLET"})
    public String favoriteForum(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                @RequestParam(name = "f_id", required = false) Integer forumId,
                                @RequestParam(name = "forumId", required = false) Integer alternateForumId,
                                HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        Integer id = forumId != null ? forumId : alternateForumId;
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forum ID is required.");
        }
        try {
            forumBO.FavForum(id, user.getM_id());
        } catch (SQLException exception) {
            logger.error("Forum {} could not be favorited by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The forum post could not be favorited.", exception);
        }
        return "redirect:/forum";
    }

    @PostMapping({"/forum/favorite/remove", "/RemoveFavForumSERVLET"})
    public String removeFavorite(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                 @RequestParam(name = "f_id", required = false) Integer forumId,
                                 @RequestParam(name = "forumId", required = false) Integer alternateForumId,
                                 HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        Integer id = forumId != null ? forumId : alternateForumId;
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forum ID is required.");
        }
        try {
            forumBO.remFavForum(id, user.getM_id());
        } catch (SQLException exception) {
            logger.error("Favorite for forum {} could not be removed by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The forum favorite could not be removed.", exception);
        }
        return "redirect:/forum";
    }

    @PostMapping({"/forum/comment", "/CommentSERVLET"})
    public String addComment(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                             @RequestParam(name = "f_Id", required = false) Integer forumId,
                             @RequestParam(name = "forumId", required = false) Integer alternateForumId,
                             @RequestParam(name = "addcomment", required = false) String comment,
                             HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        Integer id = forumId != null ? forumId : alternateForumId;
        if (id == null || id <= 0 || comment == null || comment.isBlank() || comment.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment details are invalid.");
        }
        try {
            commentBO.AddComments(comment.trim(), Integer.toString(id), user.getM_id());
        } catch (SQLException exception) {
            logger.error("Comment could not be added to forum {} by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The comment could not be added.", exception);
        }
        return "redirect:/forum";
    }

    @PostMapping({"/forum/comment/like", "/LikeCommentSERVLET"})
    public String likeComment(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @RequestParam(name = "c_id", required = false) Integer commentId,
                              @RequestParam(name = "commentId", required = false) Integer alternateCommentId,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        Integer id = commentId != null ? commentId : alternateCommentId;
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment ID is required.");
        }
        try {
            commentBO.LikeComment(id, user.getM_id());
        } catch (SQLException exception) {
            logger.error("Comment {} could not be liked by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The comment could not be liked.", exception);
        }
        return "redirect:/forum";
    }

    @PostMapping({"/forum/comment/delete", "/CommentDeleteSERVLET"})
    public String deleteComment(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                @RequestParam(name = "c_id", required = false) Integer commentId,
                                @RequestParam(name = "commentId", required = false) Integer alternateCommentId,
                                HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        Integer id = commentId != null ? commentId : alternateCommentId;
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment ID is required.");
        }
        try {
            if (commentBO.deleteComment(id, user.getM_id()) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Comment was not found for this member.");
            }
        } catch (SQLException exception) {
            logger.error("Comment {} could not be deleted by member {}", id, user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The comment could not be deleted.", exception);
        }
        return "redirect:/forum";
    }

    private String first(String first, String second) {
        return first != null ? first : second;
    }

    private void setNoCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }
}
