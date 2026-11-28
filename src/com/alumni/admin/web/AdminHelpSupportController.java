package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.beans.HelpandSupportBEAN;
import com.alumni.admin.bo.HelpandSupportBO;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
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
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@Controller
public class AdminHelpSupportController {
    private static final Logger logger = LoggerFactory.getLogger(AdminHelpSupportController.class);

    private final HelpandSupportBO helpAndSupportBO;

    public AdminHelpSupportController(HelpandSupportBO helpAndSupportBO) {
        this.helpAndSupportBO = helpAndSupportBO;
    }

    @RequestMapping(path = {"/admin/help-support", "/HelpandSupportDisplaySERVELT",
            "/admin/helpSupp.jsp", "/admin/HelpandSupportDisplaySERVELT.jsp"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public String requests(@SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                           Model model,
                           HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<HelpandSupportBEAN> requests = helpAndSupportBO.HelpandSupportDisplay();
            model.addAttribute("requests", requests == null ? List.of() : requests);
            return "admin-help-support";
        } catch (SQLException exception) {
            logger.error("Help/support requests could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Help/support requests are temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/admin/help-support/{requestId}/delete", "/DeteteHelpandSupportSERVELET"})
    public String deleteRequest(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable(name = "requestId", required = false) Integer pathRequestId,
            @RequestParam(name = "requestId", required = false) Integer requestId,
            @RequestParam(name = "param", required = false) Integer legacyRequestId,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        int id = resolveId(pathRequestId, requestId, legacyRequestId);
        try {
            helpAndSupportBO.deleteHelpandSupport(id);
        } catch (SQLException exception) {
            logger.error("Help/support request {} could not be deleted", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Help/support request could not be deleted.", exception);
        }
        return "redirect:/admin/help-support?notice=deleted";
    }

    @PostMapping({"/admin/help-support/{requestId}/reply", "/SendReplySERVELET"})
    public String replyToRequest(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable(name = "requestId", required = false) Integer pathRequestId,
            @RequestParam(name = "requestId", required = false) Integer requestId,
            @RequestParam(name = "E_id", required = false) Integer legacyRequestId,
            @RequestParam(required = false) String reply,
            @RequestParam(name = "message", required = false) String legacyReply,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        int id = resolveId(pathRequestId, requestId, legacyRequestId);
        String text = reply != null ? reply : legacyReply;
        if (text == null || text.isBlank() || text.trim().length() > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Reply must contain 1 to 5000 characters.");
        }
        try {
            if (!helpAndSupportBO.replyToRequest(id, text.trim())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Help/support request was not found.");
            }
        } catch (MailException exception) {
            logger.error("Reply to help/support request {} could not be sent", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Reply could not be sent; the request remains in the queue.", exception);
        } catch (SQLException exception) {
            logger.error("Reply to help/support request {} could not be completed", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Reply could not be completed.", exception);
        }
        return "redirect:/admin/help-support?notice=replied";
    }

    private int resolveId(Integer pathId, Integer requestId, Integer legacyId) {
        Integer id = pathId != null ? pathId : (requestId != null ? requestId : legacyId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Help/support request ID is required.");
        }
        return id;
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
}
