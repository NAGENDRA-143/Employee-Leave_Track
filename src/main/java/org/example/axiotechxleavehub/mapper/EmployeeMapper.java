package org.example.axiotechxleavehub.mapper;

import org.example.axiotechxleavehub.dto.request.EmployeeRegistrationRequest;
import org.example.axiotechxleavehub.dto.response.EmployeeApprovalResponse;
import org.example.axiotechxleavehub.dto.response.EmployeeRegistrationResponse;
import org.example.axiotechxleavehub.dto.response.EmployeeResponse;
import org.example.axiotechxleavehub.dto.response.ReportingManagerResponse;
import org.example.axiotechxleavehub.entity.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EmployeeMapper {

    @Mapping(target = "password", ignore = true)
    Employee toEntity(EmployeeRegistrationRequest request);

    @Mapping(target = "managerId", source = "manager.id")
    @Mapping(target = "profileImageUrl", ignore = true)
    EmployeeRegistrationResponse toRegistrationResponse(Employee employee);


    @Mapping(target = "profileImageUrl", source = "profileImage")
    @Mapping(target = "managerId", source = "manager.id")
    @Mapping(target = "approvedBy", source = "approvedBy.id")
    EmployeeResponse toEmployeeResponse(Employee employee);

    @Mapping(target = "email", source = "email")
    ReportingManagerResponse toReportingManagerResponse(Employee employee);

    @Mapping(target = "approvedBy", source = "approvedBy.id")
    EmployeeApprovalResponse toApprovalResponse(Employee employee);
}