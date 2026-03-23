package com.hr.analytics.employee.infrastructure.rest;

import com.hr.analytics.employee.application.service.EmployeeApplicationService;
import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;
import com.hr.analytics.employee.domain.model.Position;
import com.hr.analytics.employee.infrastructure.rest.dto.ChangeSalaryRequest;
import com.hr.analytics.employee.infrastructure.rest.dto.CreateEmployeeRequest;
import com.hr.analytics.employee.infrastructure.rest.dto.EmployeeResponse;
import com.hr.analytics.employee.infrastructure.rest.dto.ErrorResponse;
import com.hr.analytics.employee.infrastructure.rest.dto.PromoteEmployeeRequest;
import com.hr.analytics.employee.infrastructure.rest.dto.TerminateEmployeeRequest;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Path("/employees")
@Produces("application/json")
@Consumes("application/json")
public class EmployeeResource {

    private static final Logger LOGGER = Logger.getLogger(EmployeeResource.class.getName());

    @Inject
    private EmployeeApplicationService applicationService;

    @Context
    private UriInfo uriInfo;

    @POST
    public Response createEmployee(@Valid CreateEmployeeRequest request) {
        try {
            DepartmentId departmentId = DepartmentId.of(request.getDepartmentId());
            Money salary = Money.of(request.getSalary(), request.getCurrency());

            EmployeeId employeeId = applicationService.createEmployee(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPositionTitle(),
                request.getLevel(),
                departmentId,
                salary
            );

            URI location = uriInfo.getAbsolutePathBuilder()
                .path(employeeId.asString())
                .build();

            return Response.created(location).entity(employeeId.asString()).build();
        } catch (Exception e) {
            LOGGER.severe("Error creating employee: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                e.getMessage()
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
    }

    @GET
    @Path("/{id}")
    public Response getEmployee(@PathParam("id") String id) {
        try {
            Employee employee = applicationService.getEmployee(id).orElseThrow();
            
            EmployeeResponse response = EmployeeResponse.from(employee);
            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting employee: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Not Found",
                "Employee not found: " + id
            );
            return Response.status(Response.Status.NOT_FOUND).entity(error).build();
        }
    }

    @GET
    public Response listEmployees(@QueryParam("departmentId") String departmentId) {
        try {
            List<Employee> employees;
            if (departmentId != null && !departmentId.isBlank()) {
                DepartmentId deptId = DepartmentId.of(departmentId);
                employees = applicationService.listEmployeesByDepartment(deptId);
            } else {
                employees = applicationService.listAllEmployees();
            }

            List<EmployeeResponse> responses = employees.stream()
                .map(EmployeeResponse::from)
                .collect(Collectors.toList());

            return Response.ok(responses).build();
        } catch (Exception e) {
            LOGGER.severe("Error listing employees: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Internal Server Error",
                e.getMessage()
            );
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(error).build();
        }
    }

    @PATCH
    @Path("/{id}/salary")
    public Response changeSalary(@PathParam("id") String id, @Valid ChangeSalaryRequest request) {
        try {
            EmployeeId employeeId = EmployeeId.of(id);
            Money newSalary = Money.of(request.getSalary(), request.getCurrency());

            applicationService.changeSalary(employeeId, newSalary);
            Employee employee = applicationService.getEmployee(id).orElseThrow();
            EmployeeResponse response = EmployeeResponse.from(employee);
            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error changing salary: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                e.getMessage()
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
    }

    @PATCH
    @Path("/{id}/promote")
    public Response promoteEmployee(@PathParam("id") String id, @Valid PromoteEmployeeRequest request) {
        try {
            EmployeeId employeeId = EmployeeId.of(id);
            
            if (request.getTitle() != null && !request.getTitle().isBlank()) {
                applicationService.promote(employeeId, request.getLevel(), request.getTitle());
            } else {
                applicationService.promote(employeeId, request.getLevel());
            }
            
            Employee employee = applicationService.getEmployee(id).orElseThrow();
            EmployeeResponse response = EmployeeResponse.from(employee);
            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error promoting employee: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                e.getMessage()
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
    }

    @PATCH
    @Path("/{id}/terminate")
    public Response terminateEmployee(@PathParam("id") String id, @Valid TerminateEmployeeRequest request) {
        try {
            EmployeeId employeeId = EmployeeId.of(id);
            applicationService.terminate(employeeId, request.getReason(), request.isEligibleForRehire());
            
            Employee employee = applicationService.getEmployee(id).orElseThrow();
            EmployeeResponse response = EmployeeResponse.from(employee);
            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error terminating employee: " + e.getMessage());
            ErrorResponse error = ErrorResponse.of(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Bad Request",
                e.getMessage()
            );
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
    }
}
