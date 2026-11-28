package com.alumni.web;

import com.alumni.beans.LoginBEAN;
import com.alumni.beans.JobBean;
import com.alumni.beans.ProfileBEAN;
import com.alumni.bo.ProfileBO;
import com.alumni.service.ProfilePhotoStorage;
import com.alumni.service.ProfilePhotoStorage.StoredProfilePhoto;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.SQLException;

@Controller
public class ProfileController {
    private static final Logger logger = LoggerFactory.getLogger(ProfileController.class);

    private final ProfileBO profileBO;
	private final ProfilePhotoStorage profilePhotoStorage;

    public ProfileController(ProfileBO profileBO, ProfilePhotoStorage profilePhotoStorage) {
        this.profileBO = profileBO;
		this.profilePhotoStorage = profilePhotoStorage;
    }

    @GetMapping({"/profile", "/profileSERVLET", "/Profile.jsp"})
    public String ownProfile(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                             @RequestParam(required = false) String flag, Model model, HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");

        ProfileBEAN profile = fetchProfile(user.getM_id());
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile was not found.");
        }
        model.addAttribute("profile", profile);
        model.addAttribute("isOwner", true);
        model.addAttribute("notice", profileNotice(flag));
        return "profile";
    }

    @GetMapping({"/StudentSERVLET", "/student", "/student.jsp"})
    public String memberProfile(@RequestParam int id,
                                @SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                                Model model, HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        if (id == user.getM_id()) {
            return "redirect:/profileSERVLET";
        }
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");

        ProfileBEAN profile = fetchProfile(id);
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile was not found.");
        }
        model.addAttribute("profile", profile);
        model.addAttribute("isOwner", false);
        return "profile";
    }

    @GetMapping({"/profile/edit", "/EditProfileSERVLET", "/EditProfile.jsp"})
	public String editProfile(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam(required = false) String photo,
			@RequestParam(required = false) String password,
			Model model, HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
		ProfileBEAN profile = fetchProfile(user.getM_id());
		if (profile == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile was not found.");
		}
		model.addAttribute("form", ProfileUpdateForm.from(profile));
		model.addAttribute("jobs", profile.getJob());
		model.addAttribute("profilePhoto", profile.getPic());
		model.addAttribute("profileActionNotice", profileActionNotice(photo, password));
		try {
			model.addAttribute("degrees", profileBO.getAllDegrees());
			model.addAttribute("hobbies", profileBO.getAllListOfHobbies());
		} catch (SQLException exception) {
			logger.error("Profile edit options could not be loaded for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Profile options are temporarily unavailable.", exception);
		}
		return "edit-profile";
	}

	@PostMapping("/profile/photo")
	public String updateProfilePhoto(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam("profilePhoto") MultipartFile upload,
			HttpSession session,
			HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
		StoredProfilePhoto stored;
		try {
			stored = profilePhotoStorage.store(user.getM_id(), upload);
		} catch (IllegalArgumentException exception) {
			return "redirect:/profile/edit?photo=invalid";
		} catch (IOException exception) {
			logger.error("Profile photo could not be stored for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"Profile photo could not be stored.", exception);
		}

		try {
			if (profileBO.updateProfilePhoto(user.getM_id(), stored.publicPath()) == 0) {
				profilePhotoStorage.delete(stored);
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile was not found.");
			}
		} catch (SQLException exception) {
			deleteStoredPhoto(stored, user.getM_id());
			logger.error("Profile photo path could not be saved for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Profile photo could not be saved.", exception);
		} catch (IOException exception) {
			logger.error("Orphaned profile photo could not be removed for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"Profile photo update could not be completed.", exception);
		}

		user.setPic(stored.publicPath());
		session.setAttribute("loginBEAN", user);
		return "redirect:/profile/edit?photo=updated";
	}

	@PostMapping("/profile/password")
	public String updatePassword(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam(required = false) String newPassword,
			@RequestParam(required = false) String confirmPassword,
			HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
		if (newPassword == null || newPassword.isBlank()
				|| confirmPassword == null || !newPassword.equals(confirmPassword)
				|| newPassword.length() > 50) {
			return "redirect:/profile/edit?password=invalid";
		}
		try {
			if (profileBO.updateMemberPassword(user.getM_id(), newPassword) == 0) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile was not found.");
			}
		} catch (SQLException exception) {
			logger.error("Password could not be updated for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Password could not be updated.", exception);
		}
		return "redirect:/profile/edit?password=changed";
	}

    @PostMapping({"/profile/edit", "/UpdateProfileSERVLET"})
	public String updateProfile(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@ModelAttribute("form") ProfileUpdateForm form, Model model, HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
        if (!form.isValid()) {
        	model.addAttribute("error", "Check the required fields and enter valid profile details.");
        	return "edit-profile";
        }

        ProfileBEAN update = new ProfileBEAN();
        update.setMemberId(user.getM_id());
        update.setFirstName(form.firstName().trim());
        update.setMiddleName(blankToNull(form.middleName()));
        update.setLastName(form.lastName().trim());
        update.setGender(form.gender());
        update.setEmailId(form.emailId().trim());
        update.setMobileNumber(form.mobileNumber().trim());
        update.setAddressLineOne(form.addressLineOne().trim());
        update.setAddressLineSecond(form.addressLineSecond().trim());
        update.setTotalExprianceYear(form.totalExprianceYear().trim());
        update.setTotalExprianceMonth(form.totalExprianceMonth().trim());
        update.setKeySkills(form.keySkills().trim());
        update.setOtherHobbies(blankToNull(form.otherHobbies()));
        update.setEducation(new com.alumni.beans.EducationBEAN());
        update.getEducation().setDegreeId(form.degreeId());
        update.getEducation().setCollegeName(form.collegeName().trim());
        update.getEducation().setTempm_id(user.getM_id());
        update.setOthereducation(new com.alumni.beans.OtherEducationBean());
        update.getOthereducation().setCourse(blankToNull(form.otherCourse()));
        update.getOthereducation().setPassoutYear(blankToNull(form.otherPassoutYear()));
        update.getOthereducation().setCollegeName(blankToNull(form.otherCollegeName()));

        try {
        	if (profileBO.updateBasicProfile(update) == 0) {
        		throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member profile was not found.");
        	}
        	if (profileBO.updateEducationAndHobbies(update, form.hobbyIds()) == 0) {
        		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile education or hobbies are invalid.");
        	}
        } catch (SQLException exception) {
        	logger.error("Member profile could not be updated for member {}", user.getM_id(), exception);
        	throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
        			"Member profile is temporarily unavailable.", exception);
        }
        return "redirect:/profileSERVLET?flag=21";
    }

	@PostMapping({"/profile/jobs/add", "/AddJobInProfile"})
	public String addJob(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
		JobBean job = new JobBean();
		job.setM_Id(user.getM_id());
		try {
			int jobId = profileBO.addJob(job);
			if (jobId == 0) {
				throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
						"Job block could not be added.");
			}
		} catch (SQLException exception) {
			logger.error("Job block could not be added for member {}", user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Job block could not be added.", exception);
		}
		return "redirect:/profile/edit?job=added";
	}

	@PostMapping({"/profile/jobs/update", "/profile/job/update"})
	public String updateJob(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam int proId,
			@RequestParam String jobType,
			@RequestParam String industryName,
			@RequestParam String functionalArea,
			@RequestParam String startedMonth,
			@RequestParam String startedYear,
			@RequestParam(required = false) String endedMonth,
			@RequestParam(required = false) String endedYear,
			HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
		if (!validJob(jobType, industryName, functionalArea, startedMonth, startedYear, endedMonth, endedYear)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job details are invalid.");
		}

		JobBean job = new JobBean();
		job.setM_Id(user.getM_id());
		job.setProId(proId);
		job.setJobType(jobType.trim());
		job.setIndustryName(industryName.trim());
		job.setFuncationArea(functionalArea.trim());
		job.setStartedMonth(startedMonth.trim());
		job.setStartedYear(startedYear.trim());
		job.setEndedMonth(blankToNull(endedMonth));
		job.setEndedYear(blankToNull(endedYear));
		try {
			if (profileBO.updateJob(job) == 0) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Job block was not found for this member.");
			}
		} catch (SQLException exception) {
			logger.error("Job block {} could not be updated for member {}", proId, user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Job block could not be updated.", exception);
		}
		return "redirect:/profile/edit?job=updated";
	}

	@PostMapping({"/profile/jobs/delete", "/DeleteJobBlockSERVLET"})
	public String deleteJob(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
			@RequestParam(name = "proId", required = false) Integer proId,
			@RequestParam(name = "del", required = false) Integer legacyProId,
			HttpServletResponse response) {
		if (user == null) {
			return "redirect:/login?validation=2";
		}
		setNoCache(response);
		Integer id = proId != null ? proId : legacyProId;
		if (id == null || id <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job block ID is required.");
		}
		JobBean job = new JobBean();
		job.setM_Id(user.getM_id());
		job.setProId(id);
		try {
			if (profileBO.delJob(job) == 0) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Job block was not found for this member.");
			}
		} catch (SQLException exception) {
			logger.error("Job block {} could not be deleted for member {}", id, user.getM_id(), exception);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Job block could not be deleted.", exception);
		}
		return "redirect:/profile/edit?job=deleted";
	}

    private ProfileBEAN fetchProfile(int memberId) {
        try {
            return profileBO.fetch(memberId);
        } catch (SQLException exception) {
            logger.error("Member profile could not be loaded for member {}", memberId, exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Member profile is temporarily unavailable.", exception);
        }
    }

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private void deleteStoredPhoto(StoredProfilePhoto photo, int memberId) {
		try {
			profilePhotoStorage.delete(photo);
		} catch (IOException cleanupException) {
			logger.error("Orphaned profile photo could not be removed for member {}", memberId, cleanupException);
		}
	}

	private String profileActionNotice(String photo, String password) {
		if ("updated".equals(photo)) {
			return "Profile photo updated.";
		}
		if ("invalid".equals(photo)) {
			return "Choose a valid JPEG or PNG image no larger than 5 MB.";
		}
		if ("changed".equals(password)) {
			return "Password changed.";
		}
		if ("invalid".equals(password)) {
			return "Enter matching passwords no longer than 50 characters.";
		}
		return null;
	}

	private boolean validJob(String jobType, String industryName, String functionalArea,
			String startedMonth, String startedYear, String endedMonth, String endedYear) {
		boolean required = jobType != null && jobType.trim().length() <= 50
				&& !jobType.trim().isEmpty()
				&& industryName != null && industryName.trim().length() <= 45
				&& !industryName.trim().isEmpty()
				&& functionalArea != null && functionalArea.trim().length() <= 50
				&& !functionalArea.trim().isEmpty()
				&& startedMonth != null && startedMonth.trim().length() <= 45
				&& !startedMonth.trim().isEmpty()
				&& startedYear != null && startedYear.matches("\\d{4}");
		if (!required) {
			return false;
		}
		boolean endedMonthMissing = endedMonth == null || endedMonth.trim().isEmpty();
		boolean endedYearMissing = endedYear == null || endedYear.trim().isEmpty();
		if (endedMonthMissing || endedYearMissing) {
			return endedMonthMissing && endedYearMissing;
		}
		return endedMonth.trim().length() <= 45 && endedYear.matches("\\d{4}");
	}

	private void setNoCache(HttpServletResponse response) {
		response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setHeader("Expires", "0");
	}

    private String profileNotice(String flag) {
        if ("21".equals(flag)) {
            return "Profile updated.";
        }
        if ("2".equals(flag)) {
            return "Moderator request sent.";
        }
        if ("1".equals(flag)) {
            return "You have already sent a moderator request.";
        }
        return null;
    }
}
