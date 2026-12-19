package org.example.axiotechxleavehub.repository;

import jakarta.persistence.LockModeType;
import org.example.axiotechxleavehub.entity.Employee;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.RegistrationStatus;
import org.example.axiotechxleavehub.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository
        extends JpaRepository<Employee, UUID> {


    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByMobileNumber(String mobileNumber);

    Optional<Employee> findByIdAndIsDeletedFalse(UUID id);

    List<Employee> findByRoleAndRegistrationStatusAndAccountStatusAndIsDeletedFalse(
            Role role,
            RegistrationStatus registrationStatus,
            AccountStatus accountStatus
    );

    @Query(value = "SELECT nextval('employee_code_seq')", nativeQuery = true)
    Long getNextEmployeeCodeSequence();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Employee e WHERE LOWER(e.email) = LOWER(:email)")
    Optional<Employee> findByEmailForPasswordReset(
            @Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e FROM Employee e
        WHERE e.id = :employeeId
        AND e.isDeleted = false
        """)
    Optional<Employee> findByIdForPasswordReset(
            @Param("employeeId") UUID employeeId
    );

    List<Employee> findByIsDeletedFalse();

    List<Employee> findByManager_IdAndIsDeletedFalse(UUID managerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Employee e WHERE e.id = :employeeId AND e.isDeleted = false")
    Optional<Employee> findByIdForApproval(@Param("employeeId") UUID employeeId);

    Optional<Employee> findByMobileNumber(String mobileNumber);

}