package com.alumni.web;

import com.alumni.admin.beans.UserAppBEAN;
import com.alumni.admin.bo.UserAppBO;
import com.alumni.beans.LoginBEAN;
import com.alumni.beans.ModeratorRequestBean;
import com.alumni.beans.ReportedUserBEAN;
import com.alumni.beans.UserRequestBean;
import com.alumni.bo.ModerratorRequestBO;
import com.alumni.bo.ReportedUserBO;
import com.alumni.bo.UserRequestBO;
import com.alumni.service.EmailDeliveryService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@Controller
public class ModerationController {
    private static final Logger logger = LoggerFactory.getLogger(ModerationController.class);

    private final UserAppBO documentRequestBO;
    private final UserRequestBO userRequestBO;
    private final ModerratorRequestBO moderatorRequestBO;
    private final ReportedUserBO reportedUserBO;
    private final EmailDeliveryService emailDeliveryService;

    public ModerationController(UserAppBO documentRequestBO,
                                UserRequestBO userRequestBO,
                                ModerratorRequestBO moderatorRequestBO,
                                ReportedUserBO reportedUserBO,
                                EmailDeliveryService emailDeliveryService) {
        this.documentRequestBO = documentRequestBO;
        this.userRequestBO = userRequestBO;
        this.moderatorRequestBO = moderatorRequestBO;
        this.reportedUserBO = reportedUserBO;
        this.emailDeliveryService = emailDeliveryService;
    }

    @GetMapping({"/moderation/document-requests", "/admin/userApp.jsp"})
    public String documentRequests(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                   Model model,
                                   HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        try {
            List<UserAppBEAN> requests = documentRequestBO.displayApp();
            model.addAttribute("documentRequests", requests == null ? List.of() : requests);
            return "document-requests";
        } catch (SQLException exception) {
            logger.error("Document request queue could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Document request queue is temporarily unavailable.", exception);
        }
    }

    @PostMapping("/moderation/document-requests/{requestId}/delete")
    public String deleteDocumentRequest(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                        @RequestParam(name = "requestId", required = false) Integer requestId,
                                        @RequestParam(name = "result", required = false) Integer legacyRequestId,
                                        @PathVariable(name = "requestId", required = false) Integer pathRequestId,
                                        HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        Integer id = pathRequestId != null ? pathRequestId
                : (requestId != null ? requestId : legacyRequestId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Document request ID is required.");
        }
        try {
            documentRequestBO.deleteApp(id);
        } catch (SQLException exception) {
            logger.error("Document request {} could not be deleted", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Document request could not be deleted.", exception);
        }
        return "redirect:/moderation/document-requests";
    }

    @PostMapping("/moderation/document-requests/{requestId}/status")
    public String updateDocumentRequestStatus(
            @SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
            @RequestParam(name = "requestId", required = false) Integer requestId,
            @RequestParam(name = "result", required = false) Integer legacyRequestId,
            @RequestParam(required = false) String status,
            @PathVariable(name = "requestId", required = false) Integer pathRequestId,
            HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        Integer id = pathRequestId != null ? pathRequestId
                : (requestId != null ? requestId : legacyRequestId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Document request ID is required.");
        }
        try {
            int current = documentRequestBO.getStatus(id);
            if (status != null) {
                if ("ready".equalsIgnoreCase(status)) {
                    current = 1;
                } else if ("pending".equalsIgnoreCase(status)) {
                    current = 0;
                } else {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Document request status is invalid.");
                }
            }
            UserAppBEAN update = new UserAppBEAN();
            update.setDoc_Id(id);
            update.setStatus(current);
            documentRequestBO.updateAppStatus(update);
        } catch (SQLException exception) {
            logger.error("Document request {} status could not be updated", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Document request status could not be updated.", exception);
        }
        return "redirect:/moderation/document-requests";
    }

    @GetMapping({"/moderation/user-requests", "/UserReqDisplaySERVLET", "/UserRequest.jsp"})
    public String userRequests(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                               Model model,
                               HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        try {
            List<UserRequestBean> requests =
                    userRequestBO.users(user.getM_id(), user.getB_id(), user.getP_id());
            model.addAttribute("userRequests", requests == null ? List.of() : requests);
            return "moderation-user-requests";
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("User request queue could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "User request queue is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/moderation/user-requests/{tempId}", "/UserRequestServlet"})
    public String decideUserRequest(
            @SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
            @RequestParam(name = "tempId", required = false) Integer tempId,
            @RequestParam(name = "tempUID", required = false) Integer legacyTempId,
            @RequestParam(required = false) String decision,
            @PathVariable(name = "tempId", required = false) Integer pathTempId,
            HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        Integer id = pathTempId != null ? pathTempId
                : (tempId != null ? tempId : legacyTempId);
        if (id == null || id <= 0
                || decision == null
                || (!decision.equalsIgnoreCase("accept") && !decision.equalsIgnoreCase("reject"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "User request decision is invalid.");
        }

        UserRequestBean request = userRequestBO.usersInfo(id);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "User request was not found.");
        }
        if (decision.equalsIgnoreCase("accept")) {
            char[] passwordCharacters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
            request = userRequestBO.RandomPassword(passwordCharacters, 5, request);
            try {
                emailDeliveryService.sendUserRequestApproval(
                        request.getEmail_id(), request.getEmail_id(), request.getPassword());
            } catch (MailException e) {
                logger.error("User-request approval email could not be sent to {}", request.getEmail_id(), e);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Approval email could not be sent; request was not accepted.");
            }
            userRequestBO.AcceptedUsers(request);
        } else {
            userRequestBO.RejectedUsers(request);
        }
        userRequestBO.DelUsers(request);
        return "redirect:/moderation/user-requests";
    }

    @GetMapping({"/moderation/moderator-requests", "/ModeratorReqDisplaySERVLET", "/ModeratorRequest.jsp"})
    public String moderatorRequests(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                    Model model,
                                    HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        try {
            List<ModeratorRequestBean> requests = moderatorRequestBO.DisplayModRequest();
            model.addAttribute("moderatorRequests", requests == null ? List.of() : requests);
            return "moderation-moderator-requests";
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Moderator request queue could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Moderator request queue is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/moderation/moderator-requests/{requestId}",
            "/ModeratorRequestSERVLET"})
    public String decideModeratorRequest(
            @SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
            @RequestParam(name = "requestId", required = false) Integer requestId,
            @RequestParam(name = "R_Id", required = false) Integer legacyRequestId,
            @RequestParam(required = false) String decision,
            @RequestParam(required = false) Integer slot,
            @PathVariable(name = "requestId", required = false) Integer pathRequestId,
            HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        Integer id = pathRequestId != null ? pathRequestId
                : (requestId != null ? requestId : legacyRequestId);
        if (id == null || id <= 0
                || decision == null
                || (!decision.equalsIgnoreCase("accept") && !decision.equalsIgnoreCase("reject"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Moderator request decision is invalid.");
        }

        ModeratorRequestBean selected = moderatorRequestBO.SelcetUser(id);
        if (selected == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Moderator request was not found.");
        }
        if (decision.equalsIgnoreCase("reject")) {
            moderatorRequestBO.RejectedModRequest(selected);
            return "redirect:/moderation/moderator-requests";
        }
        if (slot == null || (slot != 1 && slot != 2)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Select moderator slot 1 or 2.");
        }

        ModeratorRequestBean voter = moderatorRequestBO.selectedAsMod(user.getM_id());
        if (voter == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The authenticated member is not registered as a moderator.");
        }
        ModeratorRequestBean check = slot == 1
                ? moderatorRequestBO.checkvote2(voter, selected)
                : moderatorRequestBO.checkvote(voter, selected);
        if (check != null && check.getCheckSelction() == 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This moderator may only vote once for the request.");
        }
        if (slot == 1) {
            moderatorRequestBO.mod1vote(voter, selected);
        } else {
            moderatorRequestBO.mod2vote(voter, selected);
        }
        if (moderatorRequestBO.AcceptByTwo(selected) == 1) {
            moderatorRequestBO.UserGrantedAsMod(selected);
            moderatorRequestBO.RejectedModRequest(selected);
        }
        return "redirect:/moderation/moderator-requests";
    }

    @GetMapping({"/moderation/reported-users", "/ReportedUserViewSERVLET", "/ReportedUser.jsp"})
    public String reportedUsers(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                Model model,
                                HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        try {
            List<ReportedUserBEAN> reports =
                    reportedUserBO.reportedUserViewBO(user.getB_id(), user.getP_id());
            model.addAttribute("reportedUsers", reports == null ? List.of() : reports);
            return "moderation-reported-users";
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Reported-user queue could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Reported-user queue is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/moderation/reported-users/{memberId}/warning",
            "/ReportedUserWarnSERVLET"})
    public String warnReportedUser(
            @SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
            @RequestParam(name = "memberId", required = false) Integer memberId,
            @RequestParam(name = "user", required = false) Integer legacyMemberId,
            @RequestParam(name = "warning", required = false) String warning,
            @RequestParam(name = "warning_msg", required = false) String legacyWarning,
            @RequestParam(name = "warn", required = false) String oldWarning,
            @PathVariable(name = "memberId", required = false) Integer pathMemberId,
            HttpServletResponse response) {
        requireModerator(user);
        setNoCache(response);
        Integer id = pathMemberId != null ? pathMemberId
                : (memberId != null ? memberId : legacyMemberId);
        String text = first(warning, legacyWarning, oldWarning);
        if (id == null || id <= 0 || text == null || text.isBlank() || text.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Warning details are invalid.");
        }
        try {
            reportedUserBO.reportedUserWarnBO(id, text.trim());
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Reported member {} warning could not be saved", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Warning could not be saved.", exception);
        }
        return "redirect:/moderation/reported-users";
    }

    private void requireModerator(LoginBEAN user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authentication is required.");
        }
        if (user.getRole() != 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Moderator access is required.");
        }
    }

    private String first(String first, String second, String third) {
        if (first != null) {
            return first;
        }
        if (second != null) {
            return second;
        }
        return third;
    }

    private void setNoCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }
}
