package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
import com.alumni.admin.beans.InitBEAN;
import com.alumni.admin.beans.InitModBEAN;
import com.alumni.admin.beans.UserAppBEAN;
import com.alumni.admin.bo.InitModBO;
import com.alumni.admin.bo.InitUserBO;
import com.alumni.admin.bo.UserAppBO;
import com.alumni.admin.bo.BranchBO;
import com.alumni.admin.bo.PassoutYearBO;
import com.alumni.beans.BranchDrpBEAN;
import com.alumni.beans.PassoutYrDrpBEAN;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;

@Controller
public class AdminQueueController {
    private static final Logger logger = LoggerFactory.getLogger(AdminQueueController.class);

    private final UserAppBO userAppBO;
    private final InitUserBO initUserBO;
    private final InitModBO initModBO;
    private final BranchBO branchBO;
    private final PassoutYearBO passoutYearBO;

    public AdminQueueController(UserAppBO userAppBO,
                                InitUserBO initUserBO,
                                InitModBO initModBO,
                                BranchBO branchBO,
                                PassoutYearBO passoutYearBO) {
        this.userAppBO = userAppBO;
        this.initUserBO = initUserBO;
        this.initModBO = initModBO;
        this.branchBO = branchBO;
        this.passoutYearBO = passoutYearBO;
    }

    @GetMapping({"/admin/user-applications", "/UserAppDiaplySERVLET"})
    public String userApplications(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            Model model,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<UserAppBEAN> applications = userAppBO.displayApp();
            model.addAttribute("applications", applications == null ? List.of() : applications);
            return "admin-user-applications";
        } catch (SQLException exception) {
            logger.error("User application queue could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "User application queue is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/admin/user-applications/{applicationId}/status",
            "/UpdateUserAppSERVLET"})
    public String updateUserApplicationStatus(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable(name = "applicationId", required = false) Integer pathId,
            @RequestParam(name = "applicationId", required = false) Integer applicationId,
            @RequestParam(name = "result", required = false) Integer legacyId,
            @RequestParam(name = "status", required = false) String status,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        Integer id = pathId != null ? pathId
                : (applicationId != null ? applicationId : legacyId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "User application ID is required.");
        }
        try {
            int currentStatus = userAppBO.getStatus(id);
            if (status != null) {
                if ("pending".equalsIgnoreCase(status)) {
                    currentStatus = 1;
                } else if ("ready".equalsIgnoreCase(status)) {
                    currentStatus = 0;
                } else {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Application status is invalid.");
                }
            }
            UserAppBEAN update = new UserAppBEAN();
            update.setDoc_Id(id);
            update.setStatus(currentStatus);
            userAppBO.updateAppStatus(update);
        } catch (SQLException exception) {
            logger.error("User application {} status could not be updated", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "User application status could not be updated.", exception);
        }
        return "redirect:/admin/user-applications";
    }

    @PostMapping({"/admin/user-applications/{applicationId}/delete",
            "/DeleteUserAppSERVLET"})
    public String deleteUserApplication(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable(name = "applicationId", required = false) Integer pathId,
            @RequestParam(name = "applicationId", required = false) Integer applicationId,
            @RequestParam(name = "result", required = false) Integer legacyId,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        Integer id = pathId != null ? pathId
                : (applicationId != null ? applicationId : legacyId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "User application ID is required.");
        }
        try {
            userAppBO.deleteApp(id);
        } catch (SQLException exception) {
            logger.error("User application {} could not be deleted", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "User application could not be deleted.", exception);
        }
        return "redirect:/admin/user-applications";
    }

    @GetMapping({"/admin/initial-users", "/admin/initUser.jsp"})
    public String initialUserForm(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            Model model,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<BranchDrpBEAN> branches = branchBO.listBranches();
            List<PassoutYrDrpBEAN> years = passoutYearBO.listYears();
            model.addAttribute("branches", branches == null ? List.of() : branches);
            model.addAttribute("years", years == null ? List.of() : years);
            return "admin-initial-users";
        } catch (SQLException exception) {
            logger.error("Initial-user form options could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Initial-user form is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/admin/initial-users", "/InitUserSERVLET"})
    public String addInitialUser(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @RequestParam(required = false) String uid,
            @RequestParam(required = false) String pwd,
            @RequestParam(required = false) String cpwd,
            @RequestParam(required = false) String fname,
            @RequestParam(required = false) String lname,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String dob,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Integer branch,
            @RequestParam(name = "inputPassyr", required = false) Integer passoutYear,
            @RequestParam(required = false) String enrno,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        if (uid == null || uid.isBlank() || uid.length() > 50
                || pwd == null || pwd.isBlank() || pwd.length() > 50
                || !pwd.equals(cpwd)
                || fname == null || fname.isBlank() || fname.length() > 50
                || lname == null || lname.isBlank() || lname.length() > 50
                || gender == null || gender.isBlank()
                || dob == null || dob.isBlank()
                || email == null || email.isBlank() || email.length() > 50
                || branch == null || branch <= 0
                || passoutYear == null || passoutYear <= 0
                || enrno == null || enrno.isBlank() || enrno.length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Initial user details are invalid.");
        }

        InitBEAN user = new InitBEAN();
        user.setUID(uid.trim());
        user.setPwd(pwd);
        user.setFname(fname.trim());
        user.setLname(lname.trim());
        user.setGender(gender.trim());
        user.setEmailId(email.trim());
        user.setBranch(branch);
        user.setPassyear(passoutYear);
        user.setEnrNo(enrno.trim());
        try {
            user.setDob(Date.from(LocalDate.parse(dob).atStartOfDay(ZoneId.systemDefault()).toInstant()));
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Date of birth is invalid.", exception);
        }
        try {
            InitBEAN result = initUserBO.adduser(user);
            if (result == null || result.getSuccess() == null || !result.getSuccess()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Initial user could not be created.");
            }
        } catch (SQLException exception) {
            logger.error("Initial user could not be created", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Initial user could not be created.", exception);
        }
        return "redirect:/admin/initial-users?notice=created";
    }

    @GetMapping({"/admin/initial-moderators", "/InitModDisplaySERVLET", "/admin/initMod.jsp"})
    public String initialModerators(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            Model model,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<InitModBEAN> candidates = initModBO.getIntUserList();
            model.addAttribute("candidates", candidates == null ? List.of() : candidates);
            return "admin-initial-moderators";
        } catch (SQLException exception) {
            logger.error("Initial moderator queue could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Initial moderator queue is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/admin/initial-moderators/{memberId}",
            "/BecomemInitModSERVLET"})
    public String promoteInitialModerator(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @PathVariable(name = "memberId", required = false) Integer pathMemberId,
            @RequestParam(name = "memberId", required = false) Integer memberId,
            @RequestParam(name = "flag", required = false) Integer legacyMemberId,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        Integer id = pathMemberId != null ? pathMemberId
                : (memberId != null ? memberId : legacyMemberId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Member ID is required.");
        }
        InitModBEAN candidate = new InitModBEAN();
        candidate.setM_Id(id);
        try {
            initModBO.BecomeInitMod(candidate);
        } catch (SQLException exception) {
            logger.error("Member {} could not be promoted to moderator", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Moderator promotion could not be completed.", exception);
        }
        return "redirect:/admin/initial-moderators?notice=promoted";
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
