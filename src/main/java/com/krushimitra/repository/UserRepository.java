package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByIdAndTenantId(Long id, Long tenantId);

	Optional<User> findByEmailIgnoreCase(String email);

	Optional<User> findByEmailIgnoreCaseAndTenantId(String email, Long tenantId);

	Optional<User> findByMobileNumber(String mobileNumber);

	Optional<User> findByMobileNumberAndTenantId(String mobileNumber, Long tenantId);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByMobileNumber(String mobileNumber);

	boolean existsByRoles_Name(RoleName roleName);

	List<User> findAllByTenantIdOrderByCreatedAtDesc(Long tenantId);

	@Query("""
			SELECT COUNT(DISTINCT u) FROM User u
			JOIN u.roles r
			WHERE u.tenantId = :tenantId AND r.name = :roleName
			""")
	long countByTenantIdAndRoleName(@Param("tenantId") Long tenantId, @Param("roleName") RoleName roleName);

	long countByTenantIdAndStatus(Long tenantId, UserStatus status);

	long countByTenantId(Long tenantId);

	@Query("""
			SELECT DISTINCT u FROM User u
			LEFT JOIN u.roles r
			WHERE u.tenantId = :tenantId
			  AND (:roleName IS NULL OR r.name = :roleName)
			  AND (:search IS NULL OR :search = ''
			       OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
			       OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
			       OR COALESCE(u.mobileNumber, '') LIKE CONCAT('%', :search, '%'))
			""")
	Page<User> searchTenantUsers(
			@Param("tenantId") Long tenantId,
			@Param("roleName") RoleName roleName,
			@Param("search") String search,
			Pageable pageable
	);

	@Query("""
			SELECT DISTINCT u FROM User u
			JOIN u.roles r
			WHERE (:tenantId IS NULL OR u.tenantId = :tenantId)
			  AND r.name = :roleName
			  AND u.status = :status
			""")
	List<User> findUsersByTenantAndRoleAndStatus(
			@Param("tenantId") Long tenantId,
			@Param("roleName") RoleName roleName,
			@Param("status") UserStatus status
	);
}
