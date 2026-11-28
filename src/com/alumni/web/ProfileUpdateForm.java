package com.alumni.web;

import com.alumni.beans.ProfileBEAN;
import java.util.List;

public record ProfileUpdateForm(String firstName, String middleName, String lastName, String gender, String emailId,
		String mobileNumber, String addressLineOne, String addressLineSecond, String totalExprianceYear,
		String totalExprianceMonth, String keySkills, String otherHobbies,
		Integer degreeId, String collegeName, String otherCourse, String otherPassoutYear,
		String otherCollegeName, List<Integer> hobbyIds) {

	public static ProfileUpdateForm from(ProfileBEAN profile) {
		return new ProfileUpdateForm(profile.getFirstName(), profile.getMiddleName(), profile.getLastName(),
				profile.getGender(), profile.getEmailId(), profile.getMobileNumber(), profile.getAddressLineOne(),
				profile.getAddressLineSecond(), profile.getTotalExprianceYear(), profile.getTotalExprianceMonth(),
				profile.getKeySkills(), profile.getOtherHobbies(),
				profile.getEducation() == null ? null : profile.getEducation().getDegreeId(),
				profile.getEducation() == null ? null : profile.getEducation().getCollegeName(),
				profile.getOthereducation() == null ? null : profile.getOthereducation().getCourse(),
				profile.getOthereducation() == null ? null : profile.getOthereducation().getPassoutYear(),
				profile.getOthereducation() == null ? null : profile.getOthereducation().getCollegeName(),
				profile.getMemhobbieshobbies() == null ? List.of()
						: profile.getMemhobbieshobbies().stream().map(hobby -> hobby.getHid()).toList());
	}

	public boolean isValid() {
		return requiredWithin(firstName, 50) && optionalWithin(middleName, 50) && requiredWithin(lastName, 50)
				&& gender != null && (gender.equals("m") || gender.equals("f"))
				&& requiredWithin(emailId, 50) && emailId.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
				&& requiredWithin(mobileNumber, 15) && requiredWithin(addressLineOne, 45)
				&& requiredWithin(addressLineSecond, 45)
				&& inRange(totalExprianceYear, 0, 99) && inRange(totalExprianceMonth, 0, 11)
				&& requiredWithin(keySkills, 100) && optionalWithin(otherHobbies, 100)
				&& degreeId != null && degreeId > 0
				&& requiredWithin(collegeName, 50)
				&& optionalWithin(otherCourse, 50)
				&& optionalWithin(otherPassoutYear, 50)
				&& optionalWithin(otherCollegeName, 50)
				&& hobbyIds != null && hobbyIds.size() <= 20;
	}

	private boolean present(String value) {
		return value != null && !value.isBlank();
	}

	private boolean requiredWithin(String value, int maximumLength) {
		return present(value) && value.trim().length() <= maximumLength;
	}

	private boolean optionalWithin(String value, int maximumLength) {
		return value == null || value.trim().length() <= maximumLength;
	}

	private boolean inRange(String value, int minimum, int maximum) {
		if (!present(value) || !value.matches("\\d{1,2}")) {
			return false;
		}
		int number = Integer.parseInt(value);
		return number >= minimum && number <= maximum;
	}
}
