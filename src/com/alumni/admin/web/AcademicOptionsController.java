package com.alumni.admin.web;

import com.alumni.admin.beans.AdminLoginBEAN;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@Controller
public class AcademicOptionsController {
    private static final Logger logger = LoggerFactory.getLogger(AcademicOptionsController.class);

    private final BranchBO branchBO;
    private final PassoutYearBO passoutYearBO;

    public AcademicOptionsController(BranchBO branchBO, PassoutYearBO passoutYearBO) {
        this.branchBO = branchBO;
        this.passoutYearBO = passoutYearBO;
    }

    @GetMapping({"/admin/branches", "/BranchDisplaySERVLET", "/admin/branch.jsp"})
    public String branches(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            Model model,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<BranchDrpBEAN> branches = branchBO.listBranches();
            model.addAttribute("branches", branches == null ? List.of() : branches);
            model.addAttribute("notice", null);
            return "admin-branches";
        } catch (SQLException exception) {
            logger.error("Branch list could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Branch list is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/admin/branches", "/BranchAddSERVLET"})
    public String addBranch(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @RequestParam(name = "branch", required = false) String branch,
            @RequestParam(name = "inputbranch", required = false) String legacyBranch,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        String name = branch != null ? branch : legacyBranch;
        if (name == null || name.isBlank() || name.trim().length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Branch name is invalid.");
        }
        try {
            if (branchBO.checkAddedBranch(name.trim()) > 0) {
                return "redirect:/admin/branches?notice=duplicate";
            }
            if (branchBO.addBranch(name.trim()) == 0) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Branch could not be added.");
            }
        } catch (SQLException exception) {
            logger.error("Branch could not be added", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Branch could not be added.", exception);
        }
        return "redirect:/admin/branches?notice=added";
    }

    @PostMapping({"/admin/branches/{branchId}/delete", "/DelBranchSERVLET"})
    public String deleteBranch(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @RequestParam(name = "branchId", required = false) Integer branchId,
            @RequestParam(name = "flag", required = false) Integer legacyBranchId,
            @PathVariable(name = "branchId", required = false) Integer pathBranchId,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        Integer id = pathBranchId != null ? pathBranchId
                : (branchId != null ? branchId : legacyBranchId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Branch ID is required.");
        }
        try {
            branchBO.delectBranch(id);
        } catch (SQLException exception) {
            logger.error("Branch {} could not be deleted", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Branch could not be deleted.", exception);
        }
        return "redirect:/admin/branches?notice=deleted";
    }

    @GetMapping({"/admin/passout-years", "/PassoutYearDisplaySERVLET", "/admin/passoutYear.jsp"})
    public String passoutYears(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            Model model,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        try {
            List<PassoutYrDrpBEAN> years = passoutYearBO.listYears();
            model.addAttribute("years", years == null ? List.of() : years);
            model.addAttribute("notice", null);
            return "admin-passout-years";
        } catch (SQLException exception) {
            logger.error("Pass-out year list could not be loaded", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Pass-out year list is temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/admin/passout-years", "/PassoutYearAddSERVLET"})
    public String addPassoutYear(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @RequestParam(name = "year", required = false) String year,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        if (year == null || !year.trim().matches("\\d{4}")
                || Integer.parseInt(year.trim()) < 1900
                || Integer.parseInt(year.trim()) > 2100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pass-out year must be a four-digit year.");
        }
        try {
            if (passoutYearBO.checkAddYear(year.trim()) > 0) {
                return "redirect:/admin/passout-years?notice=duplicate";
            }
            if (passoutYearBO.addYear(year.trim()) == 0) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Pass-out year could not be added.");
            }
        } catch (SQLException exception) {
            logger.error("Pass-out year could not be added", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Pass-out year could not be added.", exception);
        }
        return "redirect:/admin/passout-years?notice=added";
    }

    @PostMapping({"/admin/passout-years/{yearId}/delete", "/DelPassoutYearSERVLET"})
    public String deletePassoutYear(
            @SessionAttribute(name = "adminloginBEAN", required = false) AdminLoginBEAN admin,
            @RequestParam(name = "yearId", required = false) Integer yearId,
            @RequestParam(name = "flag", required = false) Integer legacyYearId,
            @PathVariable(name = "yearId", required = false) Integer pathYearId,
            HttpServletResponse response) {
        requireAdmin(admin);
        setNoCache(response);
        Integer id = pathYearId != null ? pathYearId
                : (yearId != null ? yearId : legacyYearId);
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pass-out year ID is required.");
        }
        try {
            passoutYearBO.deleteYear(id);
        } catch (SQLException exception) {
            logger.error("Pass-out year {} could not be deleted", id, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Pass-out year could not be deleted.", exception);
        }
        return "redirect:/admin/passout-years?notice=deleted";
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
