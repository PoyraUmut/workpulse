package com.workpulse.holiday.mapper;

import com.workpulse.holiday.dto.request.CreateHolidayRequest;
import com.workpulse.holiday.dto.response.HolidayResponse;
import com.workpulse.holiday.entity.Holiday;
import com.workpulse.organization.entity.Organization;

public final class HolidayMapper {

    private HolidayMapper() {
    }

    public static Holiday toEntity(
            CreateHolidayRequest request,
            Organization organization
    ) {

        Holiday holiday = new Holiday();

        holiday.setName(request.name());
        holiday.setDate(request.date());
        holiday.setDescription(request.description());
        holiday.setRecurring(request.recurring());
        holiday.setOrganization(organization);

        return holiday;
    }

    public static HolidayResponse toResponse(Holiday holiday) {

        return new HolidayResponse(
                holiday.getId(),
                holiday.getName(),
                holiday.getDate(),
                holiday.getDescription(),
                holiday.getRecurring(),
                holiday.getCreatedAt(),
                holiday.getUpdatedAt()
        );
    }

}