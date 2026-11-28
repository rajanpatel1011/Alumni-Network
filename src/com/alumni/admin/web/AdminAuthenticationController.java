package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.bo.AdminLoginBO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;

@Controller
public class AdminAuthenticationController {
    private static final Logger logger = LoggerFactory.getLogger(AdminAuthenticationController.class);

    private final AdminLoginBO adminLoginBO;

    public AdminAuthenticationController(AdminLoginBO adminLoginBO) {
        this.adminLoginBO = adminLoginBO;
    }

    @GetMapping({"/admin/login", "/admin", "/admin/index.jsp"})
    public String loginPage(@RequestParam(required = false) Integer validation,
                            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
                            Model model,
                            HttpServletResponse response) {
        setNoCache(response);
        if (admin != null && admin.isLoggedin()) {
            return "redirect:/admin/dashboard";
        }
        if (validation != null) {
            model.addAttribute("error",
                    validation == 2 ? "Incorrect administrator username or password."
                            : "Enter an administrator username and password.");
        }
        return "admin-login";
    }

    @PostMapping({"/admin/login", "/AdminLoginSERVLET"})
    public String login(@RequestParam(name = "uname", required = false) String username,
                        @RequestParam(name = "pwd", required = false) String password,
                        @RequestParam(name = "check", required = false) String check,
                        HttpSession session,
                        HttpServletResponse response) {
        setNoCache(response);
        if (username == null || username.isBlank()
                || password == null || password.isBlank()
                || check == null || check.isBlank()) {
            return "redirect:/admin/login?validation=1";
        }
        try {
            AdminLoginBEAN admin = adminLoginBO.login(username.trim(), password);
            if (admin == null || !admin.isLoggedin()) {
                return "redirect:/admin/login?validation=2";
            }
            session.setAttribute("adminloginBEAN", admin);
            session.setAttribute("adminLoginName", admin.getUserName());
            return "redirect:/admin/dashboard";
        } catch (SQLException exception) {
            logger.error("Administrator login could not be completed", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Administrator login is temporarily unavailable.", exception);
        }
    }

    @GetMapping({"/admin/dashboard", "/NewsDisplaySERVLET"})
    public String dashboard(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            Model model,
            HttpServletResponse response) {
        if (admin == null || !admin.isLoggedin()) {
            return "redirect:/admin/login?validation=1";
        }
        setNoCache(response);
        model.addAttribute("adminName", admin.getUserName());
        return "admin-dashboard";
    }

    @PostMapping({"/admin/logout", "/AdminLogoutSERVLET"})
    public String logout(HttpSession session, HttpServletResponse response) {
        setNoCache(response);
        session.removeAttribute("adminloginBEAN");
        session.removeAttribute("adminLoginName");
        session.invalidate();
        return "redirect:/admin/login";
    }

    @GetMapping("/AdminLogoutSERVLET")
    public String legacyLogout(HttpSession session, HttpServletResponse response) {
        return logout(session, response);
    }

    private void setNoCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }
}
