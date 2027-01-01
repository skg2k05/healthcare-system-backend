package com.healthcare.healthcare_system;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.healthcare_system.repository.AppointmentRepository;
import com.healthcare.healthcare_system.repository.DoctorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment_tests", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class AppointmentApiTest {
    private static final String API = "/api/appointments";
    private static final String DATE = LocalDate.now().plusDays(2) + "T14:30:00";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired DoctorRepository doctors;
    @Autowired AppointmentRepository appointments;
    private String patient;
    private Long doctorId;

    @BeforeEach
    void setup() throws Exception {
        appointments.deleteAll();
        doctorId = doctors.findByEmail("dr.sharma@test.com").orElseThrow().getId();
        patient = login("kabir@test.com", "secret1234");
    }

    private String login(String email, String password) throws Exception {
        var result = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn();
        return "Bearer " + json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private ResultActions book(String date) throws Exception {
        return mvc.perform(post(API).header("Authorization", patient).contentType("application/json")
                .content(json.writeValueAsString(Map.of("doctorId", doctorId, "appointmentDate", date))));
    }

    private String create() throws Exception {
        var result = book(DATE).andExpect(status().isCreated())
                .andExpect(jsonPath("$.appointmentDate").value(DATE)).andReturn();
        return API + "/" + json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void cancellationReleasesSlotAndDoesNotExposeEntities() throws Exception {
        String url = create();
        book(DATE).andExpect(status().isConflict());
        mvc.perform(get(API + "/my").header("Authorization", patient))
                .andExpect(jsonPath("$[0].appointmentDate").value(DATE));
        mvc.perform(patch(url + "/cancel").header("Authorization", patient))
                .andExpect(status().isOk()).andExpect(jsonPath("$.patient").doesNotExist())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(patch(url + "/cancel").header("Authorization", patient))
                .andExpect(status().isBadRequest());
        create();
    }

    @Test
    void onlyAssignedDoctorCanCompleteAndCompletionIsFinal() throws Exception {
        String url = create();
        String doctor = login("dr.sharma@test.com", "doctor123");
        String other = login("dr.iyer@test.com", "doctor123");
        mvc.perform(get(API + "/doctor/my").header("Authorization", doctor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].appointmentDate").value(DATE));
        for (String actor : new String[]{patient, other, doctor}) {
            mvc.perform(patch(url + "/status").header("Authorization", actor)
                    .contentType("application/json").content("{\"status\":\"COMPLETED\"}"))
                    .andExpect(status().is(actor.equals(doctor) ? 200 : 403));
        }
        mvc.perform(patch(url + "/cancel").header("Authorization", patient))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationCannotGrantDoctorAccessOrCancelAnotherPatientsBooking() throws Exception {
        String url = create();
        String body = """
                {"name":"Test","email":"test@example.org","password":"testpass","role":"DOCTOR"}
                """;
        mvc.perform(post("/api/auth/register").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("CITIZEN"));
        mvc.perform(post("/api/auth/register").contentType("application/json").content(body))
                .andExpect(status().isConflict());
        String other = login("test@example.org", "testpass");
        mvc.perform(patch(url + "/cancel").header("Authorization", other))
                .andExpect(status().isForbidden());
        mvc.perform(get(API + "/doctor/my").header("Authorization", other))
                .andExpect(status().isForbidden());
    }

    @Test
    void localFrontendCanSendAuthenticatedRequestsFromEitherLoopbackAddress() throws Exception {
        for (String origin : new String[]{"http://127.0.0.1:5173", "http://localhost:5173"}) {
            mvc.perform(options(API).header("Origin", origin)
                    .header("Access-Control-Request-Method", "POST")
                    .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin));
        }
        mvc.perform(options(API).header("Origin", "https://untrusted.example")
                .header("Access-Control-Request-Method", "POST")).andExpect(status().isForbidden());
    }

    @Test
    void badRequestsAndInvalidCredentialsAreClientErrors() throws Exception {
        book("2000-01-01T10:00").andExpect(status().isBadRequest());
        book("not-a-date").andExpect(status().isBadRequest());
        mvc.perform(get("/api/doctors").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("{\"email\":\"missing@test.com\",\"password\":\"invalid\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/doctor/my?size=0")
                .header("Authorization", login("dr.sharma@test.com", "doctor123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publishedSlotsReflectBookingAndCancellation() throws Exception {
        String slots = "/api/doctors/" + doctorId + "/slots?date=" + DATE.substring(0, 10);
        mvc.perform(get(slots).header("Authorization", patient))
                .andExpect(jsonPath("$[11]").value(DATE));
        book(DATE.replace("14:30", "14:35")).andExpect(status().isBadRequest());
        String url = create();
        mvc.perform(get(slots).header("Authorization", patient))
                .andExpect(jsonPath("$.length()").value(15));
        mvc.perform(patch(url + "/cancel").header("Authorization", patient)).andExpect(status().isOk());
        mvc.perform(get(slots).header("Authorization", patient))
                .andExpect(jsonPath("$[11]").value(DATE));
    }

    @Test
    void onlyAdminCanProvisionDoctorsAndPauseBookings() throws Exception {
        String path = "/api/admin/doctors";
        mvc.perform(get(path).header("Authorization", patient)).andExpect(status().isForbidden());
        String admin = login("admin@test.com", "demo-admin-2026");
        String body = """
                {"name":"Dr. Test","email":"new@example.org","specialization":"ENT","password":"synthetic-pass"}
                """;
        var result = mvc.perform(post(path).header("Authorization", admin)
                .contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist()).andReturn();
        doctorId = json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        String doctor = login("new@example.org", "synthetic-pass");
        String schedule = path + "/" + doctorId + "/schedule";
        String shift = """
                {"startHour":8,"endHour":12,"accepting":false}
                """;
        mvc.perform(put(schedule).header("Authorization", doctor).contentType("application/json").content(shift))
                .andExpect(status().isForbidden());
        mvc.perform(put(schedule).header("Authorization", admin).contentType("application/json").content(shift))
                .andExpect(status().isOk());
        book(DATE.replace("14:30", "09:00")).andExpect(status().isBadRequest());
    }
}
