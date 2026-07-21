package com.workpulse.shift.mapper;

import com.workpulse.organization.entity.Organization;
import com.workpulse.shift.dto.request.CreateShiftRequest;
import com.workpulse.shift.dto.request.UpdateShiftRequest;
import com.workpulse.shift.dto.response.ShiftResponse;
import com.workpulse.shift.entity.Shift;

public class ShiftMapper {

    private ShiftMapper() {
    }

    public static Shift toEntity(
            CreateShiftRequest request,
            Organization organization
    ) {

        Shift shift = new Shift();

        shift.setName(request.name());
        shift.setDescription(request.description());
        shift.setStartTime(request.startTime());
        shift.setEndTime(request.endTime());
        shift.setBreakMinutes(request.breakMinutes());

        shift.setActive(true);

        shift.setOrganization(organization);

        return shift;
    }

    public static void updateEntity(
            Shift shift,
            UpdateShiftRequest request
    ) {

        shift.setName(request.name());
        shift.setDescription(request.description());
        shift.setStartTime(request.startTime());
        shift.setEndTime(request.endTime());
        shift.setBreakMinutes(request.breakMinutes());

    }

    public static ShiftResponse toResponse(Shift shift) {

        return new ShiftResponse(
                shift.getId(),
                shift.getName(),
                shift.getDescription(),
                shift.getStartTime(),
                shift.getEndTime(),
                shift.getBreakMinutes(),
                shift.getActive(),
                shift.getCreatedAt(),
                shift.getUpdatedAt()
        );
    }

}