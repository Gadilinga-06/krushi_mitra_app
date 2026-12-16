package com.krushimitra.mapper;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.entity.User;

@Component
public class UserMapper {

	public UserSummaryDto toSummaryDto(User user) {
		Set<String> roleNames = user.getRoles().stream()
				.map(role -> role.getName().name())
				.collect(Collectors.toUnmodifiableSet());

		return new UserSummaryDto(
				user.getId(),
				user.getTenantId(),
				user.getFullName(),
				user.getEmail(),
				user.getMobileNumber(),
				user.getPreferredLanguage(),
				user.getStatus().name(),
				user.isEmailVerified(),
				user.isMobileVerified(),
				roleNames
		);
	}
}
