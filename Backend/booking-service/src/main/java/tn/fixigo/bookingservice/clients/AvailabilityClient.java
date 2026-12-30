package tn.fixigo.bookingservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.web.bind.annotation.GetMapping;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

@FeignClient(name = "availability-service")
public interface AvailabilityClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Slot(String professionalId, LocalDate date, LocalTime startTime, boolean available) {}

    @GetMapping("/api/slots/{id}")
    Slot getSlot(@PathVariable("id") String id);

    @PostMapping("/api/slots/{id}/block")
    Map<String, Object> blockSlot(@PathVariable("id") String id, @RequestParam("bookingId") UUID bookingId);

    @PostMapping("/api/slots/{id}/release")
    Map<String, Object> releaseSlot(@PathVariable("id") String id);
}
