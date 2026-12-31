package com.manacommunity.api;

import com.intuit.karate.junit5.Karate;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.model.RolePermission;
import com.manacommunity.common.security.JwtTokenProvider;
import com.manacommunity.common.user.model.AppUser;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ResourceBookingKarateTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private EntityManager em;

    @Autowired
    private TransactionTemplate tx;

    @Karate.Test
    Karate bookingApi() {
        long ts = System.nanoTime() % 1_000_000_000L;
        AppUser[] usersOut = new AppUser[2];
        tx.executeWithoutResult(status -> {
            Community own = Community.builder().type("APARTMENT").active(true).name("Booking Society " + ts).build();
            em.persist(own);
            em.persist(RolePermission.builder().role("ADMIN").permissionKey("View Resource Booking").build());
            em.persist(RolePermission.builder().role("ADMIN").permissionKey("Manage Resource Categories").build());
            AppUser resident = AppUser.builder()
                    .email("res_" + ts + "@booking.test").fullName("Booking Resident").role("MEMBER")
                    .phone("94" + ts).passwordHash("x").dateOfBirth(LocalDate.of(1992, 1, 1))
                    .gender("OTHER").isActive(true).community(own).build();
            AppUser admin = AppUser.builder()
                    .email("adm_" + ts + "@booking.test").fullName("Booking Admin").role("ADMIN")
                    .phone("84" + ts).passwordHash("x").dateOfBirth(LocalDate.of(1990, 1, 1))
                    .gender("OTHER").isActive(true).community(own).build();
            em.persist(resident);
            em.persist(admin);
            em.flush();
            usersOut[0] = resident;
            usersOut[1] = admin;
        });

        System.setProperty("karate.baseUrl", "http://localhost:" + port);
        System.setProperty("karate.residentToken", jwtTokenProvider.generateToken(usersOut[0]));
        System.setProperty("karate.adminToken", jwtTokenProvider.generateToken(usersOut[1]));
        return Karate.run("classpath:karate/booking.feature");
    }
}
