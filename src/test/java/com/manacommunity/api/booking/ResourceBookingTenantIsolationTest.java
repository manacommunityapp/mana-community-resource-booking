package com.manacommunity.api.booking;

import com.manacommunity.api.booking.entity.*;
import com.manacommunity.api.booking.repository.*;
import com.manacommunity.api.booking.service.*;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceBookingTenantIsolationTest {

    @Mock ResourceBookingRepository bookingRepo;
    @Mock ResourceRepository resourceRepo;
    @Mock ResourceCategoryRepository categoryRepo;
    @Mock ResourceImageRepository imageRepo;
    @Mock BookingEquipmentRepository equipmentRepo;
    @Mock BookingWaitlistRepository waitlistRepo;
    @Mock BusinessRuleRepository ruleRepo;
    @Mock PricingRuleRepository pricingRepo;
    @Mock ApprovalWorkflowRepository workflowRepo;
    @Mock BookingApprovalRepository approvalRepo;
    @Mock CouponRepository couponRepo;
    @Mock ResourceHolidayRepository holidayRepo;
    @Mock ResourceScheduleRepository scheduleRepo;
    @Mock ResourceMaintenanceRepository maintenanceRepo;

    private AppUser user(long id, long communityId, String role) {
        Community c = Community.builder().id(communityId).name("C" + communityId).type("APARTMENT").active(true).build();
        return AppUser.builder().id(id).role(role).community(c).build();
    }

    @Test
    void bookingResourceCategoryAndRuleVerifiersBlockCrossCommunityAndNeighborAccess() {
        AppUser residentC1 = user(10L, 1L, "MEMBER");
        AppUser neighborC1 = user(11L, 1L, "MEMBER");
        AppUser managerC1 = user(1L, 1L, "FACILITY_MANAGER");
        Community c2 = Community.builder().id(2L).name("C2").type("APARTMENT").active(true).build();
        Community c1 = residentC1.getCommunity();

        ResourceBooking bookingC2 = ResourceBooking.builder().id(100L).community(c2).bookedBy(user(20L, 2L, "MEMBER")).build();
        ResourceBooking bookingC1Owner = ResourceBooking.builder().id(101L).community(c1).bookedBy(residentC1).build();
        when(bookingRepo.findById(100L)).thenReturn(Optional.of(bookingC2));
        when(bookingRepo.findById(101L)).thenReturn(Optional.of(bookingC1Owner));

        ResourceBookingService bookingSvc = new ResourceBookingService(
                bookingRepo, resourceRepo, equipmentRepo, waitlistRepo, ruleRepo,
                pricingRepo, workflowRepo, approvalRepo, couponRepo, holidayRepo, scheduleRepo, maintenanceRepo);
        assertThatThrownBy(() -> bookingSvc.verifyBookingAccess(100L, managerC1, false))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> bookingSvc.verifyBookingAccess(101L, neighborC1, true))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatCode(() -> bookingSvc.verifyBookingAccess(101L, residentC1, true))
                .doesNotThrowAnyException();

        when(categoryRepo.findById(5L)).thenReturn(Optional.of(ResourceCategory.builder().id(5L).community(c2).build()));
        ResourceCategoryService catSvc = new ResourceCategoryService(categoryRepo, resourceRepo);
        assertThatThrownBy(() -> catSvc.verifyCategoryCommunity(5L, managerC1))
                .isInstanceOf(UnauthorizedActionException.class);

        when(resourceRepo.findById(6L)).thenReturn(Optional.of(Resource.builder().id(6L).community(c2).build()));
        ResourceService resSvc = new ResourceService(resourceRepo, categoryRepo, imageRepo);
        assertThatThrownBy(() -> resSvc.verifyResourceCommunity(6L, managerC1))
                .isInstanceOf(UnauthorizedActionException.class);

        when(ruleRepo.findById(7L)).thenReturn(Optional.of(BusinessRule.builder().id(7L).community(c2).build()));
        BookingRuleService ruleSvc = new BookingRuleService(ruleRepo, pricingRepo, workflowRepo, resourceRepo, categoryRepo);
        assertThatThrownBy(() -> ruleSvc.verifyRuleCommunity(7L, managerC1))
                .isInstanceOf(UnauthorizedActionException.class);
    }
}
